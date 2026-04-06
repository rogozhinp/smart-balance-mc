package com.smartbalance.scenario.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ScenariosCalculatedPublisher {

  private static final Logger log = LoggerFactory.getLogger(ScenariosCalculatedPublisher.class);
  public static final String TOPIC = "scenarios.calculated";

  private final KafkaTemplate<String, ScenariosCalculatedEvent> kafkaTemplate;

  public ScenariosCalculatedPublisher(
      KafkaTemplate<String, ScenariosCalculatedEvent> kafkaTemplate) {
    this.kafkaTemplate = kafkaTemplate;
  }

  public void publish(ScenariosCalculatedEvent event) {
    kafkaTemplate
        .send(TOPIC, event.clientId().toString(), event)
        .whenComplete(
            (result, ex) -> {
              if (ex != null) {
                log.error(
                    "Failed to publish scenarios.calculated for client {}: {}",
                    event.clientId(),
                    ex.getMessage());
              } else {
                log.info(
                    "Published scenarios.calculated for client {} ({} scenarios, calcId={})",
                    event.clientId(),
                    event.scenarioCount(),
                    event.calculationId());
              }
            });
  }
}
