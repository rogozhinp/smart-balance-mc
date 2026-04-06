package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.InactiveClient;
import com.smartbalance.analytics.model.ReportResponse;
import java.util.Set;
import java.util.stream.Collectors;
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
public class InactiveClientsReportTest extends AbstractTestNGSpringContextTests {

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
  public void inactiveClients90DaysReturnsBobAndDave() {
    ResponseEntity<ReportResponse<InactiveClient>> response =
        restTemplate.exchange(
            "/reports/inactive-clients?days=90",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);

    var body = response.getBody();
    assertNotNull(body);

    Set<String> usernames =
        body.data().stream().map(InactiveClient::username).collect(Collectors.toSet());

    assertTrue(usernames.contains("bob"));
    assertTrue(usernames.contains("dave"));
    assertFalse(usernames.contains("alice"));
    assertFalse(usernames.contains("carol"));
  }

  @Test
  public void inactiveClients365DaysReturnsEmptyForRecentUsers() {
    ResponseEntity<ReportResponse<InactiveClient>> response =
        restTemplate.exchange(
            "/reports/inactive-clients?days=365",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);

    var body = response.getBody();
    assertNotNull(body);

    Set<String> usernames =
        body.data().stream().map(InactiveClient::username).collect(Collectors.toSet());

    assertFalse(usernames.contains("alice"));
    assertFalse(usernames.contains("carol"));
    assertFalse(usernames.contains("bob"));
  }

  @Test
  public void inactiveClientsResponseIncludesSqlAndAlternatives() {
    ResponseEntity<ReportResponse<InactiveClient>> response =
        restTemplate.exchange(
            "/reports/inactive-clients?days=90",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("NOT EXISTS"));
    assertNotNull(body.explain());
    assertEquals(body.alternatives().size(), 2);
    assertTrue(body.alternatives().get(0).name().contains("LEFT JOIN"));
    assertTrue(body.alternatives().get(1).name().contains("NOT IN"));
  }
}
