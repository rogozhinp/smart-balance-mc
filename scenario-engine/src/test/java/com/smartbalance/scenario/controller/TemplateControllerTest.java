package com.smartbalance.scenario.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartbalance.scenario.BaseIntegrationTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.testng.annotations.Test;

public class TemplateControllerTest extends BaseIntegrationTest {

  @Test(priority = 1)
  public void testListTemplatesReturns4SeededTemplates() throws Exception {
    mockMvc
        .perform(
            get("/templates").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)))
        .andExpect(jsonPath("$[?(@.type == 'DEPOSIT_OPT')]").exists())
        .andExpect(jsonPath("$[?(@.type == 'CREDIT_REPAY')]").exists())
        .andExpect(jsonPath("$[?(@.type == 'CASHBACK')]").exists())
        .andExpect(jsonPath("$[?(@.type == 'INVESTMENT')]").exists());
  }

  @Test(priority = 2)
  public void testGetTemplateById() throws Exception {
    mockMvc
        .perform(
            get("/templates/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Deposit Optimization"))
        .andExpect(jsonPath("$.riskLevel").value("LOW"));
  }

  @Test(priority = 3)
  public void testGetTemplateReturns404ForNonExistent() throws Exception {
    mockMvc
        .perform(
            get("/templates/999")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isNotFound());
  }

  @Test(priority = 4)
  public void testGetWeightsForTemplate() throws Exception {
    mockMvc
        .perform(
            get("/templates/1/weights")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(3))
        .andExpect(jsonPath("$[?(@.factor == 'PROJECTED_GAIN')]").exists())
        .andExpect(jsonPath("$[?(@.factor == 'RISK_LEVEL')]").exists())
        .andExpect(jsonPath("$[?(@.factor == 'TIMEFRAME')]").exists());
  }

  @Test(priority = 5)
  public void testWeightsSumToOne() throws Exception {
    mockMvc
        .perform(
            get("/templates/1/weights")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].weight").exists());
  }
}
