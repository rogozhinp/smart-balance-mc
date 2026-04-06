package scoring

import "github.com/smart-balance/ai-agent-service/internal/model"

var riskScores = map[string]float64{
	"LOW":    1.0,
	"MEDIUM": 0.6,
	"HIGH":   0.3,
}

var timeframeScores = map[string]float64{
	"12_MONTHS": 1.0,
	"6_MONTHS":  0.8,
	"3_MONTHS":  0.5,
}

func Score(s model.ScenarioResult) float64 {
	risk := riskScores[s.RiskLevel]
	timeframe := timeframeScores[s.Timeframe]
	return s.ProjectedGain*0.4 + risk*0.3 + timeframe*0.3
}

func SelectBest(scenarios []model.ScenarioResult) (model.ScenarioResult, float64) {
	var best model.ScenarioResult
	bestScore := -1.0

	for _, s := range scenarios {
		sc := Score(s)
		if sc > bestScore {
			bestScore = sc
			best = s
		}
	}

	return best, bestScore
}
