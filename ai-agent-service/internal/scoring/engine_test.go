package scoring

import (
	"math"
	"testing"

	"github.com/smart-balance/ai-agent-service/internal/model"
)

func almostEqual(a, b float64) bool {
	return math.Abs(a-b) < 0.0001
}

func TestScore_DepositLow12Months(t *testing.T) {
	s := model.ScenarioResult{
		Type: "DEPOSIT_OPT", ProjectedGain: 800.0,
		RiskLevel: "LOW", Timeframe: "12_MONTHS",
	}
	// 800*0.4 + 1.0*0.3 + 1.0*0.3 = 320 + 0.3 + 0.3 = 320.6
	got := Score(s)
	if !almostEqual(got, 320.6) {
		t.Errorf("expected 320.6, got %f", got)
	}
}

func TestScore_CashbackMedium3Months(t *testing.T) {
	s := model.ScenarioResult{
		Type: "CASHBACK", ProjectedGain: 150.0,
		RiskLevel: "MEDIUM", Timeframe: "3_MONTHS",
	}
	// 150*0.4 + 0.6*0.3 + 0.5*0.3 = 60 + 0.18 + 0.15 = 60.33
	got := Score(s)
	if !almostEqual(got, 60.33) {
		t.Errorf("expected 60.33, got %f", got)
	}
}

func TestScore_HighRisk6Months(t *testing.T) {
	s := model.ScenarioResult{
		Type: "CREDIT_REPAY", ProjectedGain: 500.0,
		RiskLevel: "HIGH", Timeframe: "6_MONTHS",
	}
	// 500*0.4 + 0.3*0.3 + 0.8*0.3 = 200 + 0.09 + 0.24 = 200.33
	got := Score(s)
	if !almostEqual(got, 200.33) {
		t.Errorf("expected 200.33, got %f", got)
	}
}

func TestScore_UnknownRiskAndTimeframe(t *testing.T) {
	s := model.ScenarioResult{
		Type: "UNKNOWN", ProjectedGain: 100.0,
		RiskLevel: "EXTREME", Timeframe: "24_MONTHS",
	}
	// 100*0.4 + 0*0.3 + 0*0.3 = 40
	got := Score(s)
	if !almostEqual(got, 40.0) {
		t.Errorf("expected 40.0, got %f", got)
	}
}

func TestSelectBest(t *testing.T) {
	scenarios := []model.ScenarioResult{
		{Type: "CASHBACK", ProjectedGain: 150.0, RiskLevel: "MEDIUM", Timeframe: "3_MONTHS"},
		{Type: "DEPOSIT_OPT", ProjectedGain: 800.0, RiskLevel: "LOW", Timeframe: "12_MONTHS"},
		{Type: "CREDIT_REPAY", ProjectedGain: 500.0, RiskLevel: "HIGH", Timeframe: "6_MONTHS"},
	}

	best, score := SelectBest(scenarios)
	if best.Type != "DEPOSIT_OPT" {
		t.Errorf("expected DEPOSIT_OPT as best, got %s", best.Type)
	}
	if !almostEqual(score, 320.6) {
		t.Errorf("expected score 320.6, got %f", score)
	}
}

func TestSelectBest_SingleScenario(t *testing.T) {
	scenarios := []model.ScenarioResult{
		{Type: "CASHBACK", ProjectedGain: 200.0, RiskLevel: "LOW", Timeframe: "6_MONTHS"},
	}

	best, score := SelectBest(scenarios)
	if best.Type != "CASHBACK" {
		t.Errorf("expected CASHBACK, got %s", best.Type)
	}
	// 200*0.4 + 1.0*0.3 + 0.8*0.3 = 80 + 0.3 + 0.24 = 80.54
	if !almostEqual(score, 80.54) {
		t.Errorf("expected 80.54, got %f", score)
	}
}
