package com.smartbalance.scenario.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ScenarioMongoRepository extends MongoRepository<ScenarioDocument, String> {

  Optional<ScenarioDocument> findFirstByClientIdOrderByCalculatedAtDesc(Long clientId);

  List<ScenarioDocument> findByClientIdOrderByCalculatedAtDesc(Long clientId);
}
