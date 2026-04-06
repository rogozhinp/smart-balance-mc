package com.smartbalance.scenario.calculator;

import com.smartbalance.scenario.model.ClientFinancialData;
import com.smartbalance.scenario.model.scenario.ScenarioResult;

public interface ScenarioCalculator {

  String getType();

  ScenarioResult calculate(ClientFinancialData data);
}
