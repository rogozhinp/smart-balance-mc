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
public class CreditRepayCalculator implements ScenarioCalculator {

  private final TemplateRepository templateRepository;

  public CreditRepayCalculator(TemplateRepository templateRepository) {
    this.templateRepository = templateRepository;
  }

  @Override
  public String getType() {
    return "CREDIT_REPAY";
  }

  @Override
  public ScenarioResult calculate(ClientFinancialData data) {
    var template = templateRepository.findById(2L).orElseThrow();

    BigDecimal creditBalance =
        data.accounts().stream()
            .filter(a -> "CREDIT".equals(a.type()))
            .map(Account::balance)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .abs();

    BigDecimal interestRate = new BigDecimal("0.15");
    BigDecimal savingsOn6Months =
        creditBalance
            .multiply(interestRate)
            .multiply(new BigDecimal("0.5"))
            .setScale(2, RoundingMode.HALF_UP);

    return new ScenarioResult(
        getType(),
        String.format(
            "Early repayment of %.2f RUB credit saves %.2f RUB in interest",
            creditBalance, savingsOn6Months),
        savingsOn6Months.doubleValue(),
        template.riskLevel(),
        "6_MONTHS",
        List.of(new ScenarioStep("REPAY", "CHECKING", "CREDIT", creditBalance.doubleValue())));
  }
}
