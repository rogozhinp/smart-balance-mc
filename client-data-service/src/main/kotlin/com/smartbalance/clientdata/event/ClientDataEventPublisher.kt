package com.smartbalance.clientdata.event

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener

@Component
class ClientDataEventPublisher(
    private val kafkaTemplate: KafkaTemplate<String, ClientDataEvent>
) {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        const val TOPIC = "client.data.updated"
    }

    @TransactionalEventListener
    fun onClientDataEvent(event: ClientDataEvent) {
        val key = event.clientId.toString()
        kafkaTemplate.send(TOPIC, key, event)
            .whenComplete { result, ex ->
                if (ex != null) {
                    log.error("Failed to publish event for client {}: {}", event.clientId, ex.message)
                } else {
                    log.info("Published {} for client {} to partition {}",
                        event.eventType, event.clientId, result.recordMetadata.partition())
                }
            }
    }
}
