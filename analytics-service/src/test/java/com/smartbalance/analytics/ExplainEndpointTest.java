package com.smartbalance.analytics;

import static org.testng.Assert.*;

import com.smartbalance.analytics.model.CompareRequest;
import com.smartbalance.analytics.model.CompareResult;
import com.smartbalance.analytics.model.ExplainRequest;
import com.smartbalance.analytics.model.ExplainResult;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testng.annotations.Test;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ExplainEndpointTest extends AbstractTestNGSpringContextTests {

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
  public void explainReturnsYamlPlan() {
    var request = new ExplainRequest("SELECT * FROM clients");
    var response = restTemplate.postForEntity("/reports/explain", request, ExplainResult.class);

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertNotNull(body.plan());
    assertTrue(body.plan().contains("Seq Scan") || body.plan().contains("Node Type"));
    assertTrue(body.executionTimeMs() >= 0);
  }

  @Test
  public void compareReturnsTwoPlans() {
    var request =
        new CompareRequest(
            List.of("SELECT * FROM clients", "SELECT * FROM clients WHERE branch_id = 1"));
    var response = restTemplate.postForEntity("/reports/compare", request, CompareResult.class);

    assertEquals(response.getStatusCode(), HttpStatus.OK);
    var body = response.getBody();
    assertNotNull(body);
    assertEquals(body.results().size(), 2);
    assertNotNull(body.results().get(0).plan());
    assertNotNull(body.results().get(1).plan());
  }
}
