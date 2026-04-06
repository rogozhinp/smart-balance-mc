package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.BranchSummary;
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
public class BranchSummaryReportTest extends AbstractTestNGSpringContextTests {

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
  public void branchSummaryReturnsBothBranches() {
    ResponseEntity<ReportResponse<BranchSummary>> response =
        restTemplate.exchange(
            "/reports/branch-summary", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);

    var body = response.getBody();
    assertNotNull(body);
    assertEquals(body.data().size(), 2);

    assertNotNull(body.query());
    assertTrue(body.query().contains("client_stats"));
    assertNotNull(body.explain());
    assertTrue(body.executionTimeMs() >= 0);
    assertNotNull(body.alternatives());
    assertFalse(body.alternatives().isEmpty());
  }

  @Test
  public void branchSummaryBranch1HasCorrectCounts() {
    ResponseEntity<ReportResponse<BranchSummary>> response =
        restTemplate.exchange(
            "/reports/branch-summary", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    var branch1 =
        response.getBody().data().stream().filter(b -> b.branchId() == 1).findFirst().orElseThrow();

    assertEquals(branch1.clientCount(), 2);
    assertEquals(branch1.totalBalance().compareTo(new BigDecimal("180000.00")), 0);
    assertEquals(branch1.transactionCount(), 13);
  }

  @Test
  public void branchSummaryBranch2HasCorrectCounts() {
    ResponseEntity<ReportResponse<BranchSummary>> response =
        restTemplate.exchange(
            "/reports/branch-summary", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    var branch2 =
        response.getBody().data().stream().filter(b -> b.branchId() == 2).findFirst().orElseThrow();

    assertEquals(branch2.clientCount(), 2);
    assertEquals(branch2.totalBalance().compareTo(new BigDecimal("285000.00")), 0);
    assertEquals(branch2.transactionCount(), 6);
  }

  @Test
  public void branchSummaryMinClientsFilters() {
    ResponseEntity<ReportResponse<BranchSummary>> response =
        restTemplate.exchange(
            "/reports/branch-summary?minClients=3",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    assertEquals(response.getBody().data().size(), 0);
  }

  @Test
  public void branchSummaryResponseIncludesSqlAndExplain() {
    ResponseEntity<ReportResponse<BranchSummary>> response =
        restTemplate.exchange(
            "/reports/branch-summary", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    var body = response.getBody();
    assertNotNull(body.query());
    assertTrue(body.query().contains("WITH client_stats"));
    assertTrue(body.query().contains("account_stats"));
    assertTrue(body.query().contains("tx_stats"));
    assertNotNull(body.explain());
    assertTrue(body.explain().length() > 0);
  }
}
