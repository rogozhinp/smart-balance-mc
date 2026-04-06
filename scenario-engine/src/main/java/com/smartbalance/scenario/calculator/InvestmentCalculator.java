package com.smartbalance.scenario.calculator;

import com.smartbalance.scenario.model.Account;
import com.smartbalance.scenario.model.ClientFinancialData;
import com.smartbalance.scenario.model.scenario.ScenarioResult;
import com.smartbalance.scenario.model.scenario.ScenarioStep;
import com.smartbalance.scenario.repository.TemplateRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class InvestmentCalculator implements ScenarioCalculator {

  private final TemplateRepository templateRepository;

  public InvestmentCalculator(TemplateRepository templateRepository) {
    this.templateRepository = templateRepository;
  }

  @Override
  public String getType() {
    return "INVESTMENT";
  }

  @Override
  public ScenarioResult calculate(ClientFinancialData data) {
    var template = templateRepository.findById(4L).orElseThrow();

    BigDecimal totalBalance =
        data.accounts().stream().map(Account::balance).reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal investable = totalBalance.subtract(template.minBalance()).max(BigDecimal.ZERO);
    BigDecimal annualReturn = new BigDecimal("0.12");
    BigDecimal projectedGain = investable.multiply(annualReturn).setScale(2, RoundingMode.HALF_UP);

    return new ScenarioResult(
        getType(),
        String.format(
            "Invest %.2f RUB in diversified portfolio: projected %.2f RUB return",
            investable, projectedGain),
        projectedGain.doubleValue(),
        template.riskLevel(),
        "12_MONTHS",
        List.of(new ScenarioStep("INVEST", "SAVINGS", "INVESTMENT", investable.doubleValue())));
  }
}
