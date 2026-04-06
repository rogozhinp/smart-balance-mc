package com.smartbalance.scenario.service;

import com.smartbalance.scenario.model.template.CalculationConfig;
import com.smartbalance.scenario.model.template.ConfigRequest;
import com.smartbalance.scenario.model.template.ScenarioTemplate;
import com.smartbalance.scenario.model.template.ScoringWeight;
import com.smartbalance.scenario.model.template.TemplateRequest;
import com.smartbalance.scenario.model.template.WeightRequest;
import java.util.List;
import java.util.Optional;

public interface TemplateService {

  List<ScenarioTemplate> listEnabled();

  Optional<ScenarioTemplate> getById(Long id);

  List<ScoringWeight> getWeights(Long templateId);

  List<CalculationConfig> getConfigs(Long templateId);

  ScenarioTemplate create(TemplateRequest request);

  Optional<ScenarioTemplate> update(Long id, TemplateRequest request);

  boolean disable(Long id);

  List<ScoringWeight> replaceWeights(Long templateId, List<WeightRequest> weights);

  List<CalculationConfig> replaceConfigs(Long templateId, List<ConfigRequest> configs);
}
