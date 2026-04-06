package com.smartbalance.scenario.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record ScenariosCalculatedEvent(
    Long clientId,
    int scenarioCount,
    String calculationId,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp) {}
