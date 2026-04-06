package com.smartbalance.scenario.calculator;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

import com.smartbalance.scenario.BaseIntegrationTest;
import com.smartbalance.scenario.consumer.ClientDataEventConsumer;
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
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class ScenarioOrchestratorTest extends BaseIntegrationTest {

  @Autowired private ClientDataEventConsumer consumer;
  @Autowired private ScenarioMongoRepository scenarioMongoRepository;

  @BeforeClass
  public void setupWireMock() {
    wireMock.stubFor(
        get(urlPathEqualTo("/clients/100"))
            .willReturn(
                okJson(
                    """
            {"id":100,"username":"calc_user","email":"calc@test.com","phone":null,"branchId":1,"createdAt":"2026-01-01T00:00:00"}
            """)));

    wireMock.stubFor(
        get(urlPathEqualTo("/clients/100/accounts"))
            .willReturn(
                okJson(
                    """
            [
              {"id":1,"clientId":100,"type":"CHECKING","balance":100000.00,"currency":"RUB","createdAt":"2026-01-01T00:00:00"},
              {"id":2,"clientId":100,"type":"CREDIT","balance":-50000.00,"currency":"RUB","createdAt":"2026-01-01T00:00:00"},
              {"id":3,"clientId":100,"type":"SAVINGS","balance":200000.00,"currency":"RUB","createdAt":"2026-01-01T00:00:00"}
            ]
            """)));

    wireMock.stubFor(
        get(urlPathMatching("/clients/100/transactions.*"))
            .willReturn(
                okJson(
                    """
            {"content":[
              {"id":1,"clientId":100,"accountId":1,"amount":50000.00,"type":"INCOME","category":"SALARY","description":"Salary","timestamp":"2026-01-15T10:00:00"},
              {"id":2,"clientId":100,"accountId":1,"amount":15000.00,"type":"EXPENSE","category":"RENT","description":"Rent","timestamp":"2026-01-16T10:00:00"},
              {"id":3,"clientId":100,"accountId":1,"amount":5000.00,"type":"EXPENSE","category":"FOOD","description":"Groceries","timestamp":"2026-01-17T10:00:00"}
            ],"page":0,"size":100,"totalElements":3,"totalPages":1}
            """)));
  }

  @Test
  public void testParallelCalculationProduces4Scenarios() throws Exception {
    Properties props = new Properties();
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
    props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
    props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      String event =
          """
          {"clientId":100,"eventType":"TRANSACTION_ADDED","timestamp":"2026-01-15T10:00:00Z"}
          """;
      producer.send(new ProducerRecord<>("client.data.updated", "100", event)).get();
    }

    Awaitility.await()
        .atMost(Duration.ofSeconds(15))
        .pollInterval(Duration.ofMillis(500))
        .untilAsserted(
            () ->
                Assert.assertNotNull(
                    consumer.getLastSavedDocId(), "Scenarios should be saved to MongoDB"));

    ScenarioDocument result =
        scenarioMongoRepository.findFirstByClientIdOrderByCalculatedAtDesc(100L).orElse(null);
    Assert.assertNotNull(result);
    Assert.assertEquals(result.clientId(), Long.valueOf(100));
    Assert.assertEquals(result.scenarios().size(), 4, "Should have 4 scenario results");

    var types = result.scenarios().stream().map(s -> s.type()).toList();
    Assert.assertTrue(types.contains("DEPOSIT_OPT"));
    Assert.assertTrue(types.contains("CREDIT_REPAY"));
    Assert.assertTrue(types.contains("CASHBACK"));
    Assert.assertTrue(types.contains("INVESTMENT"));

    result
        .scenarios()
        .forEach(
            s -> {
              Assert.assertNotNull(
                  s.projectedGain(), "projectedGain should not be null for " + s.type());
              Assert.assertNotNull(s.riskLevel(), "riskLevel should not be null for " + s.type());
              Assert.assertNotNull(s.timeframe(), "timeframe should not be null for " + s.type());
              Assert.assertFalse(s.steps().isEmpty(), "steps should not be empty for " + s.type());
            });
  }
}
