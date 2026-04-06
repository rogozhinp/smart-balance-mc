package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.CohortRow;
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
public class CohortReportTest extends AbstractTestNGSpringContextTests {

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
  public void monthlyCohortReturnsCohortData() {
    var response =
        restTemplate.exchange(
            "/reports/monthly-cohorts?from=2020-01&to=2099-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<CohortRow>>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertFalse(body.data().isEmpty());

    var firstRow = body.data().get(0);
    assertNotNull(firstRow.cohortMonth());
    assertTrue(firstRow.totalClients() > 0);
    assertTrue(firstRow.retentionRate().doubleValue() >= 0);
  }

  @Test
  public void monthlyCohortResponseIncludesSqlAndAlternatives() {
    var response =
        restTemplate.exchange(
            "/reports/monthly-cohorts?from=2020-01&to=2099-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<CohortRow>>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("cohorts"));
    assertTrue(body.query().contains("retention"));
    assertNotNull(body.explain());
    assertFalse(body.alternatives().isEmpty());
    assertTrue(body.alternatives().get(0).query().contains("LAG"));
  }

  @Test
  public void monthlyCohortEmptyDateRange() {
    var response =
        restTemplate.exchange(
            "/reports/monthly-cohorts?from=1990-01&to=1990-12",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<CohortRow>>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    assertTrue(response.getBody().data().isEmpty());
  }
}
