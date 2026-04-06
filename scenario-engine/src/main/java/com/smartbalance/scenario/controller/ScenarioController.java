package com.smartbalance.scenario.controller;

import com.smartbalance.scenario.repository.ScenarioDocument;
import com.smartbalance.scenario.repository.ScenarioMongoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/scenarios")
@Tag(name = "Scenarios", description = "Calculated scenario results (MongoDB)")
public class ScenarioController {

  private final ScenarioMongoRepository scenarioRepository;

  public ScenarioController(ScenarioMongoRepository scenarioRepository) {
    this.scenarioRepository = scenarioRepository;
  }

  @GetMapping("/{clientId}")
  @Operation(
      summary = "Get latest scenarios for client",
      description = "Returns the most recent scenario calculation result from MongoDB",
      responses = {
        @ApiResponse(responseCode = "200", description = "Scenarios found"),
        @ApiResponse(responseCode = "404", description = "No scenarios for this client")
      })
  public ResponseEntity<ScenarioDocument> getLatest(
      @Parameter(description = "Client ID") @PathVariable Long clientId) {
    return scenarioRepository
        .findFirstByClientIdOrderByCalculatedAtDesc(clientId)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @GetMapping("/{clientId}/history")
  @Operation(
      summary = "Get scenario calculation history",
      description = "Returns all scenario calculation runs for a client, most recent first")
  public ResponseEntity<List<ScenarioDocument>> getHistory(
      @Parameter(description = "Client ID") @PathVariable Long clientId) {
    return ResponseEntity.ok(scenarioRepository.findByClientIdOrderByCalculatedAtDesc(clientId));
  }
}
