package com.smartbalance.clientdata.event

import com.smartbalance.clientdata.BaseIntegrationTest
import com.smartbalance.clientdata.model.*
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.springframework.http.*
import org.testng.Assert.*
import org.testng.annotations.Test
import java.math.BigDecimal
import java.time.Duration
import java.util.*

class KafkaProducerTest : BaseIntegrationTest() {

    @Test
    fun `transaction publishes events to client data updated topic`() {
        val client = restTemplate.exchange(
            "/clients", HttpMethod.POST,
            HttpEntity(ClientRequest(username = "kafka_user", email = "kafka@test.com"), adminHeaders()),
            Client::class.java
        )
        assertEquals(client.statusCode, HttpStatus.CREATED)
        val clientId = client.body!!.id

        val account = restTemplate.exchange(
            "/clients/$clientId/accounts", HttpMethod.POST,
            HttpEntity(AccountRequest(type = AccountType.CHECKING), adminHeaders()),
            Account::class.java
        )
        val accountId = account.body!!.id

        val consumer = KafkaConsumer<String, String>(Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, "test-group-${UUID.randomUUID()}")
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
        })
        consumer.subscribe(listOf("client.data.updated"))

        val txnRequest = TransactionRequest(
            accountId = accountId, amount = BigDecimal("1000.00"),
            type = TransactionType.INCOME, category = "SALARY"
        )
        val txnResponse = restTemplate.exchange(
            "/clients/$clientId/transactions", HttpMethod.POST,
            HttpEntity(txnRequest, adminHeaders()),
            Transaction::class.java
        )
        assertEquals(txnResponse.statusCode, HttpStatus.CREATED)

        val records = mutableListOf<String>()
        val deadline = System.currentTimeMillis() + 10_000
        while (records.size < 2 && System.currentTimeMillis() < deadline) {
            val polled = consumer.poll(Duration.ofMillis(500))
            polled.forEach { record ->
                if (record.key() == clientId.toString()) {
                    records.add(record.value())
                }
            }
        }
        consumer.close()

        assertTrue(records.size >= 2, "Expected at least 2 events, got ${records.size}")
        assertTrue(records.any { it.contains("TRANSACTION_ADDED") }, "Missing TRANSACTION_ADDED event")
        assertTrue(records.any { it.contains("BALANCE_CHANGED") }, "Missing BALANCE_CHANGED event")
    }
}
