package com.smartbalance.scenario.model;

import java.time.Instant;

public record ClientDataEvent(Long clientId, String eventType, Instant timestamp) {}
