package com.smartbalance.scenario.model.scenario;

import java.util.List;

public record ScenarioResult(
    String type,
    String description,
    double projectedGain,
    String riskLevel,
    String timeframe,
    List<ScenarioStep> steps) {}
