package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.SuspiciousTransaction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testng.annotations.Test;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SuspiciousTransactionReportTest extends AbstractTestNGSpringContextTests {

  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>("postgres:16-alpine").withInitScript("init.sql");

  static {
    postgres.start();
  }

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add(
        "spring.datasource.hikari.connection-init-sql",
        () -> "SET default_transaction_read_only = on");
  }

  @Autowired private TestRestTemplate restTemplate;

  @Test
  public void suspiciousReturnsDataWithDefaultThreshold() {
    ResponseEntity<ReportResponse<SuspiciousTransaction>> response =
        restTemplate.exchange(
            "/reports/suspicious-transactions",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertNotNull(body.data());
    assertNotNull(body.query());
    assertTrue(body.query().contains("account_stats"));
    assertTrue(body.query().contains("STDDEV"));
  }

  @Test
  public void suspiciousDetectsAnomalousAmount() {
    ResponseEntity<ReportResponse<SuspiciousTransaction>> response =
        restTemplate.exchange(
            "/reports/suspicious-transactions?stddevThreshold=1.0",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var data = response.getBody().data();
    assertFalse(data.isEmpty(), "Should detect the 99000 anomalous transaction");

    boolean found = data.stream().anyMatch(s -> s.amount().doubleValue() > 90000);
    assertTrue(found, "Should flag the large anomalous transaction");
  }

  @Test
  public void suspiciousHighThresholdReturnsFewerResults() {
    ResponseEntity<ReportResponse<SuspiciousTransaction>> lowThreshold =
        restTemplate.exchange(
            "/reports/suspicious-transactions?stddevThreshold=1.0",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<SuspiciousTransaction>>() {});

    ResponseEntity<ReportResponse<SuspiciousTransaction>> highThreshold =
        restTemplate.exchange(
            "/reports/suspicious-transactions?stddevThreshold=100.0",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<SuspiciousTransaction>>() {});

    assertTrue(
        lowThreshold.getBody().data().size() >= highThreshold.getBody().data().size(),
        "Higher threshold should return fewer or equal results");
  }

  @Test
  public void suspiciousIncludesExplainAndAlternatives() {
    ResponseEntity<ReportResponse<SuspiciousTransaction>> response =
        restTemplate.exchange(
            "/reports/suspicious-transactions",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var body = response.getBody();
    assertNotNull(body.explain());
    assertTrue(body.explain().length() > 0);
    assertNotNull(body.alternatives());
    assertEquals(body.alternatives().size(), 2);
  }

  @Test
  public void suspiciousResponseHasCorrectFields() {
    ResponseEntity<ReportResponse<SuspiciousTransaction>> response =
        restTemplate.exchange(
            "/reports/suspicious-transactions?stddevThreshold=0.5",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var data = response.getBody().data();
    if (!data.isEmpty()) {
      var first = data.get(0);
      assertTrue(first.transactionId() > 0);
      assertTrue(first.clientId() > 0);
      assertNotNull(first.amount());
      assertNotNull(first.avgAmount());
      assertNotNull(first.stddev());
      assertNotNull(first.deviationFactor());
    }
  }
}
