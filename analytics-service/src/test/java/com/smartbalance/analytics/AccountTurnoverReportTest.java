package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.AccountTurnover;
import com.smartbalance.analytics.model.ReportResponse;
import java.math.BigDecimal;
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
public class AccountTurnoverReportTest extends AbstractTestNGSpringContextTests {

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
  public void accountTurnoverDec2024ReturnsTwoAccounts() {
    ResponseEntity<ReportResponse<AccountTurnover>> response =
        restTemplate.exchange(
            "/reports/account-turnover?month=2024-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);

    var body = response.getBody();
    assertNotNull(body);
    assertEquals(body.data().size(), 2);
  }

  @Test
  public void accountTurnoverAliceCheckingHasCorrectAmounts() {
    ResponseEntity<ReportResponse<AccountTurnover>> response =
        restTemplate.exchange(
            "/reports/account-turnover?month=2024-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var aliceChecking =
        response.getBody().data().stream()
            .filter(a -> a.accountId() == 1)
            .findFirst()
            .orElseThrow();

    assertEquals(aliceChecking.totalIncome().compareTo(new BigDecimal("80000.00")), 0);
    assertEquals(aliceChecking.totalExpense().compareTo(new BigDecimal("15000.00")), 0);
    assertEquals(aliceChecking.netFlow().compareTo(new BigDecimal("65000.00")), 0);
    assertEquals(aliceChecking.accountType(), "CHECKING");
  }

  @Test
  public void accountTurnoverCarolCheckingHasCorrectAmounts() {
    ResponseEntity<ReportResponse<AccountTurnover>> response =
        restTemplate.exchange(
            "/reports/account-turnover?month=2024-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var carolChecking =
        response.getBody().data().stream()
            .filter(a -> a.accountId() == 4)
            .findFirst()
            .orElseThrow();

    assertEquals(carolChecking.totalIncome().compareTo(new BigDecimal("90000.00")), 0);
    assertEquals(carolChecking.totalExpense().compareTo(new BigDecimal("5000.00")), 0);
    assertEquals(carolChecking.netFlow().compareTo(new BigDecimal("85000.00")), 0);
  }

  @Test
  public void accountTurnoverEmptyMonthReturnsNoData() {
    ResponseEntity<ReportResponse<AccountTurnover>> response =
        restTemplate.exchange(
            "/reports/account-turnover?month=2020-01",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    assertEquals(response.getBody().data().size(), 0);
  }

  @Test
  public void accountTurnoverResponseIncludesSqlAndAlternatives() {
    ResponseEntity<ReportResponse<AccountTurnover>> response =
        restTemplate.exchange(
            "/reports/account-turnover?month=2024-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("FILTER"));
    assertNotNull(body.explain());
    assertEquals(body.alternatives().size(), 1);
    assertTrue(body.alternatives().get(0).name().contains("CASE"));
  }
}
