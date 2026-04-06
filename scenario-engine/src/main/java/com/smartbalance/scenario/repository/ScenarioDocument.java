package com.smartbalance.scenario.repository;

import com.smartbalance.scenario.model.scenario.ScenarioResult;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "scenarios")
@CompoundIndex(name = "clientId_calculatedAt", def = "{'clientId': 1, 'calculatedAt': -1}")
public record ScenarioDocument(
    @Id String id, Long clientId, Instant calculatedAt, List<ScenarioResult> scenarios) {}
