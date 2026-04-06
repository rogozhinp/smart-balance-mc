package com.smartbalance.scenario.model.scenario;

public record ScenarioStep(String action, String fromAccount, String toAccount, double amount) {}
