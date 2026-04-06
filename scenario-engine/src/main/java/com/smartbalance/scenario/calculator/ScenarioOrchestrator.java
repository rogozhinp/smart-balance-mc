package com.smartbalance.scenario.calculator;

import com.smartbalance.scenario.model.ClientFinancialData;
import com.smartbalance.scenario.model.scenario.ClientScenarios;
import com.smartbalance.scenario.model.scenario.ScenarioResult;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ScenarioOrchestrator {

  private static final Logger log = LoggerFactory.getLogger(ScenarioOrchestrator.class);
  private static final long TIMEOUT_SECONDS = 5;

  private final List<ScenarioCalculator> calculators;
  private final ExecutorService scenarioExecutor;

  public ScenarioOrchestrator(
      List<ScenarioCalculator> calculators, ExecutorService scenarioExecutor) {
    this.calculators = calculators;
    this.scenarioExecutor = scenarioExecutor;
  }

  public ClientScenarios calculateAll(Long clientId, ClientFinancialData data) {
    long start = System.currentTimeMillis();
    log.info(
        "Starting parallel calculation of {} scenarios for client {}",
        calculators.size(),
        clientId);

    List<CompletableFuture<ScenarioResult>> futures =
        calculators.stream()
            .map(
                calc ->
                    CompletableFuture.supplyAsync(() -> calc.calculate(data), scenarioExecutor)
                        .orTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .exceptionally(
                            ex -> {
                              log.warn(
                                  "Calculator {} failed for client {}: {}",
                                  calc.getType(),
                                  clientId,
                                  ex.getMessage());
                              return null;
                            }))
            .toList();

    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

    List<ScenarioResult> results =
        futures.stream().map(CompletableFuture::join).filter(Objects::nonNull).toList();

    long elapsed = System.currentTimeMillis() - start;
    log.info("Completed {} scenarios for client {} in {}ms", results.size(), clientId, elapsed);

    return new ClientScenarios(clientId, Instant.now(), results);
  }
}
