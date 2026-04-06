package com.smartbalance.scenario.service;

import com.smartbalance.scenario.model.template.CalculationConfig;
import com.smartbalance.scenario.model.template.ConfigRequest;
import com.smartbalance.scenario.model.template.ScenarioTemplate;
import com.smartbalance.scenario.model.template.ScoringWeight;
import com.smartbalance.scenario.model.template.TemplateRequest;
import com.smartbalance.scenario.model.template.WeightRequest;
import com.smartbalance.scenario.repository.TemplateRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class TemplateServiceImpl implements TemplateService {

  private final TemplateRepository templateRepository;

  public TemplateServiceImpl(TemplateRepository templateRepository) {
    this.templateRepository = templateRepository;
  }

  @Override
  public List<ScenarioTemplate> listEnabled() {
    return templateRepository.findAllEnabled();
  }

  @Override
  public Optional<ScenarioTemplate> getById(Long id) {
    return templateRepository.findById(id);
  }

  @Override
  public List<ScoringWeight> getWeights(Long templateId) {
    return templateRepository.findWeightsByTemplateId(templateId);
  }

  @Override
  public List<CalculationConfig> getConfigs(Long templateId) {
    return templateRepository.findConfigsByTemplateId(templateId);
  }

  @Override
  public ScenarioTemplate create(TemplateRequest request) {
    return templateRepository.create(
        request.type(),
        request.name(),
        request.description(),
        request.minBalance(),
        request.riskLevel());
  }

  @Override
  public Optional<ScenarioTemplate> update(Long id, TemplateRequest request) {
    return templateRepository.update(
        id,
        request.type(),
        request.name(),
        request.description(),
        request.minBalance(),
        request.riskLevel());
  }

  @Override
  public boolean disable(Long id) {
    return templateRepository.disable(id);
  }

  @Override
  public List<ScoringWeight> replaceWeights(Long templateId, List<WeightRequest> weights) {
    var scoringWeights =
        weights.stream()
            .map(w -> new ScoringWeight(null, templateId, w.factor(), w.weight(), null))
            .toList();
    templateRepository.replaceWeights(templateId, scoringWeights);
    return templateRepository.findWeightsByTemplateId(templateId);
  }

  @Override
  public List<CalculationConfig> replaceConfigs(Long templateId, List<ConfigRequest> configs) {
    var calcConfigs =
        configs.stream()
            .map(c -> new CalculationConfig(null, templateId, c.paramName(), c.paramValue(), null))
            .toList();
    templateRepository.replaceConfigs(templateId, calcConfigs);
    return templateRepository.findConfigsByTemplateId(templateId);
  }
}
