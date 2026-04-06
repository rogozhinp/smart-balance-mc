package com.smartbalance.scenario.calculator;

import com.smartbalance.scenario.model.Account;
import com.smartbalance.scenario.model.ClientFinancialData;
import com.smartbalance.scenario.model.scenario.ScenarioResult;
import com.smartbalance.scenario.model.scenario.ScenarioStep;
import com.smartbalance.scenario.model.template.ScoringWeight;
import com.smartbalance.scenario.repository.TemplateRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DepositCalculator implements ScenarioCalculator {

  private final TemplateRepository templateRepository;

  public DepositCalculator(TemplateRepository templateRepository) {
    this.templateRepository = templateRepository;
  }

  @Override
  public String getType() {
    return "DEPOSIT_OPT";
  }

  @Override
  public ScenarioResult calculate(ClientFinancialData data) {
    var template = templateRepository.findById(1L).orElseThrow();
    var weights = templateRepository.findWeightsByTemplateId(1L);

    BigDecimal totalBalance =
        data.accounts().stream().map(Account::balance).reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal idleFunds = totalBalance.subtract(template.minBalance()).max(BigDecimal.ZERO);
    BigDecimal annualRate = new BigDecimal("0.08");
    BigDecimal projectedGain = idleFunds.multiply(annualRate).setScale(2, RoundingMode.HALF_UP);

    BigDecimal score = calculateWeightedScore(weights, projectedGain, template.riskLevel());

    return new ScenarioResult(
        getType(),
        String.format(
            "Transfer %.2f RUB to deposit at 8%% annual rate (score: %.3f)", idleFunds, score),
        projectedGain.doubleValue(),
        template.riskLevel(),
        "12_MONTHS",
        List.of(new ScenarioStep("TRANSFER", "CHECKING", "DEPOSIT", idleFunds.doubleValue())));
  }

  private BigDecimal calculateWeightedScore(
      List<ScoringWeight> weights, BigDecimal gain, String riskLevel) {
    BigDecimal score = BigDecimal.ZERO;
    for (var w : weights) {
      BigDecimal factor =
          switch (w.factor()) {
            case "PROJECTED_GAIN" ->
                gain.min(new BigDecimal("10000"))
                    .divide(new BigDecimal("10000"), 3, RoundingMode.HALF_UP);
            case "RISK_LEVEL" ->
                "LOW".equals(riskLevel) ? new BigDecimal("0.9") : new BigDecimal("0.5");
            case "TIMEFRAME" -> new BigDecimal("0.7");
            default -> BigDecimal.ZERO;
          };
      score = score.add(w.weight().multiply(factor));
    }
    return score.setScale(3, RoundingMode.HALF_UP);
  }
}
