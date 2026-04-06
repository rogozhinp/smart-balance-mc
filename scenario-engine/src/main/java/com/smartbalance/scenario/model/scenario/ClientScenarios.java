package com.smartbalance.scenario.model.scenario;

import java.time.Instant;
import java.util.List;

public record ClientScenarios(
    Long clientId, Instant calculatedAt, List<ScenarioResult> scenarios) {}
