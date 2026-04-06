package com.smartbalance.scenario.calculator;

import com.smartbalance.scenario.model.ClientFinancialData;
import com.smartbalance.scenario.model.Transaction;
import com.smartbalance.scenario.model.scenario.ScenarioResult;
import com.smartbalance.scenario.model.scenario.ScenarioStep;
import com.smartbalance.scenario.repository.TemplateRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CashbackCalculator implements ScenarioCalculator {

  private final TemplateRepository templateRepository;

  public CashbackCalculator(TemplateRepository templateRepository) {
    this.templateRepository = templateRepository;
  }

  @Override
  public String getType() {
    return "CASHBACK";
  }

  @Override
  public ScenarioResult calculate(ClientFinancialData data) {
    var template = templateRepository.findById(3L).orElseThrow();

    BigDecimal monthlyExpenses =
        data.recentTransactions().stream()
            .filter(t -> "EXPENSE".equals(t.type()))
            .map(Transaction::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal cashbackRate = new BigDecimal("0.03");
    BigDecimal projectedCashback =
        monthlyExpenses
            .multiply(cashbackRate)
            .multiply(new BigDecimal("3"))
            .setScale(2, RoundingMode.HALF_UP);

    return new ScenarioResult(
        getType(),
        String.format(
            "Optimize spending for 3%% cashback: projected %.2f RUB over 3 months",
            projectedCashback),
        projectedCashback.doubleValue(),
        template.riskLevel(),
        "3_MONTHS",
        List.of(
            new ScenarioStep("OPTIMIZE", "CHECKING", "CHECKING", monthlyExpenses.doubleValue())));
  }
}
