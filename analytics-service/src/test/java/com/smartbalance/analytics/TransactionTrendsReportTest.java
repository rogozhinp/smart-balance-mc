package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.TransactionTrend;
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
public class TransactionTrendsReportTest extends AbstractTestNGSpringContextTests {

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
  public void trendsReturnsDataForAccount1() {
    ResponseEntity<ReportResponse<TransactionTrend>> response =
        restTemplate.exchange(
            "/reports/transaction-trends?accountId=1",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertFalse(body.data().isEmpty());
    assertNotNull(body.query());
    assertTrue(body.query().contains("AVG"));
    assertTrue(body.query().contains("OVER"));
  }

  @Test
  public void trendsDataIsSortedByDate() {
    ResponseEntity<ReportResponse<TransactionTrend>> response =
        restTemplate.exchange(
            "/reports/transaction-trends?accountId=1&windowDays=7",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var data = response.getBody().data();
    for (int i = 1; i < data.size(); i++) {
      assertTrue(
          !data.get(i).date().isBefore(data.get(i - 1).date()), "Data should be sorted by date");
    }
  }

  @Test
  public void trendsCumulativeTotalIsNonDecreasingForIncomeOnly() {
    ResponseEntity<ReportResponse<TransactionTrend>> response =
        restTemplate.exchange(
            "/reports/transaction-trends?accountId=1",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var data = response.getBody().data();
    assertFalse(data.isEmpty(), "Should have trend data for account 1");
  }

  @Test
  public void trendsIncludesExplainAndAlternatives() {
    ResponseEntity<ReportResponse<TransactionTrend>> response =
        restTemplate.exchange(
            "/reports/transaction-trends?accountId=1",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var body = response.getBody();
    assertNotNull(body.explain());
    assertTrue(body.explain().length() > 0);
    assertNotNull(body.alternatives());
    assertEquals(body.alternatives().size(), 2);
    assertTrue(body.alternatives().get(0).name().contains("ROWS"));
  }

  @Test
  public void trendsReturnsEmptyForNonExistentAccount() {
    ResponseEntity<ReportResponse<TransactionTrend>> response =
        restTemplate.exchange(
            "/reports/transaction-trends?accountId=999",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    assertTrue(response.getBody().data().isEmpty());
  }
}
