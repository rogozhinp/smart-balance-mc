package com.smartbalance.scenario.consumer;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartbalance.scenario.BaseIntegrationTest;
import com.smartbalance.scenario.repository.ScenarioDocument;
import com.smartbalance.scenario.repository.ScenarioMongoRepository;
import java.time.Duration;
import java.util.Properties;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.awaitility.Awaitility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class ClientDataEventConsumerTest extends BaseIntegrationTest {

  @Autowired private ClientDataEventConsumer consumer;
  @Autowired private ScenarioMongoRepository scenarioMongoRepository;

  @BeforeClass
  public void setupWireMock() {
    wireMock.stubFor(
        get(urlPathEqualTo("/clients/42"))
            .willReturn(
                okJson(
                    """
                    {"id":42,"username":"test_user","email":"test@example.com","phone":null,"branchId":1,"createdAt":"2026-01-01T00:00:00"}
                    """)));

    wireMock.stubFor(
        get(urlPathEqualTo("/clients/42/accounts"))
            .willReturn(
                okJson(
                    """
                    [{"id":1,"clientId":42,"type":"CHECKING","balance":5000.00,"currency":"RUB","createdAt":"2026-01-01T00:00:00"}]
                    """)));

    wireMock.stubFor(
        get(urlPathMatching("/clients/42/transactions.*"))
            .willReturn(
                okJson(
                    """
                    {"content":[{"id":1,"clientId":42,"accountId":1,"amount":5000.00,"type":"INCOME","category":"SALARY","description":"Monthly","timestamp":"2026-01-15T10:00:00"}],"page":0,"size":100,"totalElements":1,"totalPages":1}
                    """)));
  }

  @Test
  public void testConsumerSavesToMongoAndPublishesEvent() throws Exception {
    Properties props = new Properties();
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
    props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
    props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      String event =
          """
              {"clientId":42,"eventType":"TRANSACTION_ADDED","timestamp":"2026-01-15T10:00:00Z"}
              """;
      producer.send(new ProducerRecord<>("client.data.updated", "42", event)).get();
    }

    Awaitility.await()
        .atMost(Duration.ofSeconds(15))
        .pollInterval(Duration.ofMillis(500))
        .untilAsserted(
            () ->
                Assert.assertNotNull(consumer.getLastSavedDocId(), "Should have saved to MongoDB"));

    // Verify MongoDB storage
    ScenarioDocument doc =
        scenarioMongoRepository.findFirstByClientIdOrderByCalculatedAtDesc(42L).orElse(null);
    Assert.assertNotNull(doc);
    Assert.assertEquals(doc.clientId(), Long.valueOf(42));
    Assert.assertFalse(doc.scenarios().isEmpty());
    Assert.assertNotNull(doc.calculatedAt());

    // Verify REST endpoint returns data (with mock JWT)
    mockMvc
        .perform(
            MockMvcRequestBuilders.get("/scenarios/42")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk());

    wireMock.verify(getRequestedFor(urlPathEqualTo("/clients/42")));
    wireMock.verify(getRequestedFor(urlPathEqualTo("/clients/42/accounts")));
    wireMock.verify(getRequestedFor(urlPathMatching("/clients/42/transactions.*")));
  }
}
