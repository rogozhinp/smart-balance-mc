package com.smartbalance.scenario.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbalance.scenario.BaseIntegrationTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MvcResult;
import org.testng.annotations.Test;

public class TemplateAdminTest extends BaseIntegrationTest {

  private Integer createdTemplateId;

  private static JwtRequestPostProcessor adminJwt() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
  }

  @Test(priority = 1)
  public void testCreateTemplate() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/templates")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                {"type":"TEST_TYPE","name":"Test Template","description":"A test","minBalance":1000,"riskLevel":"LOW"}
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.type").value("TEST_TYPE"))
            .andExpect(jsonPath("$.name").value("Test Template"))
            .andExpect(jsonPath("$.enabled").value(true))
            .andReturn();

    String body = result.getResponse().getContentAsString();
    createdTemplateId = new ObjectMapper().readTree(body).get("id").asInt();
  }

  @Test(priority = 2, dependsOnMethods = "testCreateTemplate")
  public void testUpdateTemplate() throws Exception {
    mockMvc
        .perform(
            put("/templates/" + createdTemplateId)
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                {"type":"TEST_TYPE","name":"Updated Template","description":"Updated desc","minBalance":2000,"riskLevel":"MEDIUM"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated Template"))
        .andExpect(jsonPath("$.riskLevel").value("MEDIUM"));
  }

  @Test(priority = 3, dependsOnMethods = "testCreateTemplate")
  public void testUpdateWeights() throws Exception {
    mockMvc
        .perform(
            put("/templates/" + createdTemplateId + "/weights")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                [{"factor":"FACTOR_A","weight":0.6},{"factor":"FACTOR_B","weight":0.4}]
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test(priority = 4, dependsOnMethods = "testCreateTemplate")
  public void testUpdateConfigs() throws Exception {
    mockMvc
        .perform(
            put("/templates/" + createdTemplateId + "/configs")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                [{"paramName":"threshold","paramValue":"0.75"},{"paramName":"period","paramValue":"12"}]
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].paramName").value("threshold"));
  }

  @Test(priority = 5, dependsOnMethods = "testCreateTemplate")
  public void testGetConfigs() throws Exception {
    mockMvc
        .perform(get("/templates/" + createdTemplateId + "/configs").with(adminJwt()))
        .andExpect(status().isOk());
  }

  @Test(priority = 6, dependsOnMethods = "testUpdateConfigs")
  public void testDeleteTemplateSoftDisables() throws Exception {
    mockMvc
        .perform(delete("/templates/" + createdTemplateId).with(adminJwt()))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(get("/templates/" + createdTemplateId).with(adminJwt()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.enabled").value(false));
  }

  @Test(priority = 7)
  public void testUpdateNonExistentReturns404() throws Exception {
    mockMvc
        .perform(
            put("/templates/999999")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                {"type":"X","name":"X","description":"X","minBalance":0,"riskLevel":"LOW"}
                """))
        .andExpect(status().isNotFound());
  }

  @Test(priority = 8)
  public void testDeleteNonExistentReturns404() throws Exception {
    mockMvc.perform(delete("/templates/999999").with(adminJwt())).andExpect(status().isNotFound());
  }
}
