package com.smartbalance.clientdata

import com.smartbalance.clientdata.config.TestSecurityConfig
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.KafkaContainer
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestSecurityConfig::class)
abstract class BaseIntegrationTest : AbstractTestNGSpringContextTests() {

    companion object {
        @JvmStatic
        protected val postgres = PostgreSQLContainer("postgres:16-alpine").apply {
            withDatabaseName("smart_balance")
            withUsername("postgres")
            withPassword("postgres")
            withInitScript("init.sql")
            withReuse(true)
            start()
        }

        @JvmStatic
        protected val redis = GenericContainer("redis:7-alpine").apply {
            withExposedPorts(6379)
            withReuse(true)
            start()
        }

        @JvmStatic
        protected val kafka = KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.0")).apply {
            withReuse(true)
            start()
        }

        @JvmStatic
        @DynamicPropertySource
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgres.jdbcUrl }
            registry.add("spring.datasource.username") { postgres.username }
            registry.add("spring.datasource.password") { postgres.password }
            registry.add("spring.data.redis.host") { redis.host }
            registry.add("spring.data.redis.port") { redis.getMappedPort(6379) }
            registry.add("spring.kafka.bootstrap-servers") { kafka.bootstrapServers }
        }
    }

    @Autowired
    lateinit var restTemplate: TestRestTemplate

    fun adminHeaders(): HttpHeaders = HttpHeaders().apply {
        setBearerAuth("ADMIN-token")
    }

    fun analystHeaders(): HttpHeaders = HttpHeaders().apply {
        setBearerAuth("ANALYST-token")
    }
}
