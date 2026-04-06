package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.TopClient;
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
public class TopClientReportTest extends AbstractTestNGSpringContextTests {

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
  public void topClientsReturnsRankedClients() {
    var response =
        restTemplate.exchange(
            "/reports/top-clients?limit=3",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<TopClient>>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertFalse(body.data().isEmpty());
    assertTrue(body.data().get(0).rank() >= 1);
    assertTrue(body.data().get(0).totalTurnover().doubleValue() >= 0);
  }

  @Test
  public void topClientsFilterByBranch() {
    var response =
        restTemplate.exchange(
            "/reports/top-clients?branch_id=1&limit=10",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<TopClient>>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    assertEquals(response.getBody().data().size(), 2);
  }

  @Test
  public void topClientsResponseIncludesSqlAndAlternatives() {
    var response =
        restTemplate.exchange(
            "/reports/top-clients",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<ReportResponse<TopClient>>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("ROW_NUMBER"));
    assertNotNull(body.explain());
    assertFalse(body.alternatives().isEmpty());
    assertTrue(body.alternatives().get(0).query().contains("LATERAL"));
  }
}
