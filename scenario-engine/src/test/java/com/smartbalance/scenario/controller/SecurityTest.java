package com.smartbalance.scenario.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartbalance.scenario.BaseIntegrationTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.testng.annotations.Test;

public class SecurityTest extends BaseIntegrationTest {

  // --- No token: 401 ---

  @Test
  public void testGetScenariosWithoutToken_returns401() throws Exception {
    mockMvc.perform(get("/scenarios/1")).andExpect(status().isUnauthorized());
  }

  @Test
  public void testGetTemplatesWithoutToken_returns401() throws Exception {
    mockMvc.perform(get("/templates")).andExpect(status().isUnauthorized());
  }

  @Test
  public void testCreateTemplateWithoutToken_returns401() throws Exception {
    mockMvc
        .perform(
            post("/templates")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                {"type":"X","name":"X","description":"X","minBalance":0,"riskLevel":"LOW"}
                """))
        .andExpect(status().isUnauthorized());
  }

  // --- CLIENT role: 403 for all protected endpoints ---

  @Test
  public void testGetScenariosWithClientRole_returns403() throws Exception {
    mockMvc
        .perform(
            get("/scenarios/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
        .andExpect(status().isForbidden());
  }

  @Test
  public void testGetTemplatesWithClientRole_returns403() throws Exception {
    mockMvc
        .perform(
            get("/templates").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
        .andExpect(status().isForbidden());
  }

  // --- ANALYST role: read OK, write 403 ---

  @Test
  public void testGetScenariosWithAnalystRole_returns200or404() throws Exception {
    mockMvc
        .perform(
            get("/scenarios/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isNotFound());
  }

  @Test
  public void testGetTemplatesWithAnalystRole_returns200() throws Exception {
    mockMvc
        .perform(
            get("/templates").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isOk());
  }

  @Test
  public void testCreateTemplateWithAnalystRole_returns403() throws Exception {
    mockMvc
        .perform(
            post("/templates")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                {"type":"X","name":"X","description":"X","minBalance":0,"riskLevel":"LOW"}
                """))
        .andExpect(status().isForbidden());
  }

  @Test
  public void testDeleteTemplateWithAnalystRole_returns403() throws Exception {
    mockMvc
        .perform(
            delete("/templates/1")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
        .andExpect(status().isForbidden());
  }

  // --- ADMIN role: full access ---

  @Test
  public void testGetTemplatesWithAdminRole_returns200() throws Exception {
    mockMvc
        .perform(
            get("/templates").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isOk());
  }

  @Test
  public void testGetScenariosWithAdminRole_returns200or404() throws Exception {
    mockMvc
        .perform(
            get("/scenarios/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isNotFound());
  }
}
