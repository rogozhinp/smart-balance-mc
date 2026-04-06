package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.BalancePoint;
import com.smartbalance.analytics.model.ReportResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testng.annotations.Test;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class BalanceHistoryReportTest extends AbstractTestNGSpringContextTests {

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
  public void balanceHistoryReturns12Months() {
    var response =
        restTemplate.exchange(
            "/reports/balance-history?account_id=1&year=2026",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<BalancePoint>>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertEquals(body.data().size(), 12);
    assertNotNull(body.data().get(0).month());
  }

  @Test
  public void balanceHistoryIncludesSqlAndExplain() {
    var response =
        restTemplate.exchange(
            "/reports/balance-history?account_id=1&year=2026",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<BalancePoint>>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("generate_series"));
    assertNotNull(body.explain());
    assertFalse(body.alternatives().isEmpty());
  }
}
