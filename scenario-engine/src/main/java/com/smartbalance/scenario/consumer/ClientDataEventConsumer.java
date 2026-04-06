package com.smartbalance.scenario.consumer;

import com.smartbalance.scenario.calculator.ScenarioOrchestrator;
import com.smartbalance.scenario.client.ClientDataServiceClient;
import com.smartbalance.scenario.event.ScenariosCalculatedEvent;
import com.smartbalance.scenario.event.ScenariosCalculatedPublisher;
import com.smartbalance.scenario.model.ClientDataEvent;
import com.smartbalance.scenario.repository.ScenarioDocument;
import com.smartbalance.scenario.repository.ScenarioMongoRepository;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ClientDataEventConsumer {

  private static final Logger log = LoggerFactory.getLogger(ClientDataEventConsumer.class);

  private final ClientDataServiceClient clientDataServiceClient;
  private final ScenarioOrchestrator orchestrator;
  private final ScenarioMongoRepository scenarioRepository;
  private final ScenariosCalculatedPublisher publisher;
  private final AtomicReference<String> lastSavedDocId = new AtomicReference<>();

  public ClientDataEventConsumer(
      ClientDataServiceClient clientDataServiceClient,
      ScenarioOrchestrator orchestrator,
      ScenarioMongoRepository scenarioRepository,
      ScenariosCalculatedPublisher publisher) {
    this.clientDataServiceClient = clientDataServiceClient;
    this.orchestrator = orchestrator;
    this.scenarioRepository = scenarioRepository;
    this.publisher = publisher;
  }

  @KafkaListener(topics = "client.data.updated", groupId = "scenario-engine")
  public void onClientDataUpdated(ClientDataEvent event) {
    log.info("Received event: {} for client {}", event.eventType(), event.clientId());

    try {
      var financialData = clientDataServiceClient.fetchClientData(event.clientId());
      var scenarios = orchestrator.calculateAll(event.clientId(), financialData);

      var doc =
          scenarioRepository.save(
              new ScenarioDocument(
                  null, scenarios.clientId(), scenarios.calculatedAt(), scenarios.scenarios()));

      lastSavedDocId.set(doc.id());
      log.info(
          "Saved {} scenarios for client {} (docId={})",
          scenarios.scenarios().size(),
          event.clientId(),
          doc.id());

      publisher.publish(
          new ScenariosCalculatedEvent(
              event.clientId(), scenarios.scenarios().size(), doc.id(), Instant.now()));

    } catch (Exception e) {
      log.error("Failed to process client {}: {}", event.clientId(), e.getMessage());
    }
  }

  public String getLastSavedDocId() {
    return lastSavedDocId.get();
  }
}
