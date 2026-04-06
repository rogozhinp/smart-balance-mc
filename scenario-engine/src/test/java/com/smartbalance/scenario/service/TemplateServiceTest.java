package com.smartbalance.scenario.service;

import com.smartbalance.scenario.BaseIntegrationTest;
import com.smartbalance.scenario.model.template.ConfigRequest;
import com.smartbalance.scenario.model.template.TemplateRequest;
import com.smartbalance.scenario.model.template.WeightRequest;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.testng.Assert;
import org.testng.annotations.Test;

public class TemplateServiceTest extends BaseIntegrationTest {

  @Autowired private TemplateService templateService;

  @Test(priority = 1)
  public void testListEnabledReturnsSeededTemplates() {
    var templates = templateService.listEnabled();
    Assert.assertTrue(templates.size() >= 4);
    var types = templates.stream().map(t -> t.type()).toList();
    Assert.assertTrue(types.contains("DEPOSIT_OPT"));
    Assert.assertTrue(types.contains("CREDIT_REPAY"));
  }

  @Test(priority = 2)
  public void testGetByIdReturnsTemplate() {
    var template = templateService.getById(1L);
    Assert.assertTrue(template.isPresent());
    Assert.assertEquals(template.get().name(), "Deposit Optimization");
  }

  @Test(priority = 3)
  public void testGetByIdReturnsEmptyForNonExistent() {
    Assert.assertTrue(templateService.getById(999999L).isEmpty());
  }

  @Test(priority = 4)
  public void testGetWeightsReturns3PerTemplate() {
    var weights = templateService.getWeights(1L);
    Assert.assertEquals(weights.size(), 3);
    var factors = weights.stream().map(w -> w.factor()).toList();
    Assert.assertTrue(factors.contains("PROJECTED_GAIN"));
    Assert.assertTrue(factors.contains("RISK_LEVEL"));
    Assert.assertTrue(factors.contains("TIMEFRAME"));
  }

  @Test(priority = 10)
  public void testCreateTemplate() {
    var request =
        new TemplateRequest(
            "SVC_TEST", "Service Test Template", "desc", new BigDecimal("500"), "LOW");
    var created = templateService.create(request);

    Assert.assertNotNull(created.id());
    Assert.assertEquals(created.type(), "SVC_TEST");
    Assert.assertTrue(created.enabled());
  }

  @Test(priority = 11, dependsOnMethods = "testCreateTemplate")
  public void testUpdateTemplate() {
    var all = templateService.listEnabled();
    var svcTest = all.stream().filter(t -> "SVC_TEST".equals(t.type())).findFirst().orElseThrow();

    var request =
        new TemplateRequest(
            "SVC_TEST", "Updated via Service", "new desc", new BigDecimal("999"), "HIGH");
    var updated = templateService.update(svcTest.id(), request);

    Assert.assertTrue(updated.isPresent());
    Assert.assertEquals(updated.get().name(), "Updated via Service");
    Assert.assertEquals(updated.get().riskLevel(), "HIGH");
  }

  @Test(priority = 12)
  public void testUpdateNonExistentReturnsEmpty() {
    var request = new TemplateRequest("X", "X", "X", BigDecimal.ZERO, "LOW");
    Assert.assertTrue(templateService.update(999999L, request).isEmpty());
  }

  @Test(priority = 13, dependsOnMethods = "testUpdateTemplate")
  public void testDisableTemplate() {
    var all = templateService.listEnabled();
    var svcTest = all.stream().filter(t -> "SVC_TEST".equals(t.type())).findFirst().orElseThrow();

    Assert.assertTrue(templateService.disable(svcTest.id()));
    var after = templateService.getById(svcTest.id());
    Assert.assertTrue(after.isPresent());
    Assert.assertFalse(after.get().enabled());
  }

  @Test(priority = 14)
  public void testDisableNonExistentReturnsFalse() {
    Assert.assertFalse(templateService.disable(999999L));
  }

  @Test(priority = 20)
  public void testReplaceWeights() {
    var weights =
        List.of(
            new WeightRequest("NEW_FACTOR_A", new BigDecimal("0.7")),
            new WeightRequest("NEW_FACTOR_B", new BigDecimal("0.3")));
    var result = templateService.replaceWeights(2L, weights);

    Assert.assertEquals(result.size(), 2);
    Assert.assertEquals(result.get(0).factor(), "NEW_FACTOR_A");
    Assert.assertEquals(result.get(1).factor(), "NEW_FACTOR_B");
  }

  @Test(priority = 21)
  public void testReplaceConfigs() {
    var configs =
        List.of(new ConfigRequest("rate", "0.05"), new ConfigRequest("period_months", "6"));
    var result = templateService.replaceConfigs(2L, configs);

    Assert.assertEquals(result.size(), 2);
    Assert.assertEquals(result.get(0).paramName(), "rate");
    Assert.assertEquals(result.get(1).paramName(), "period_months");
  }
}
