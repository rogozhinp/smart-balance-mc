package com.smartbalance.scenario;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegrationTest extends AbstractTestNGSpringContextTests {

  @SuppressWarnings("resource")
  protected static final MySQLContainer<?> mysql =
      new MySQLContainer<>("mysql:8.0")
          .withDatabaseName("scenario_engine")
          .withUsername("root")
          .withPassword("test");

  protected static final KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

  protected static final MongoDBContainer mongodb = new MongoDBContainer("mongo:7.0");

  protected static final WireMockServer wireMock = new WireMockServer(0);

  static {
    mysql.start();
    kafka.start();
    mongodb.start();
    wireMock.start();
  }

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", mysql::getJdbcUrl);
    registry.add("spring.datasource.username", mysql::getUsername);
    registry.add("spring.datasource.password", mysql::getPassword);
    registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);
    registry.add("app.client-data-service.base-url", () -> wireMock.baseUrl());
  }

  @Autowired protected MockMvc mockMvc;
}
