package model

import (
	"time"

	"go.mongodb.org/mongo-driver/v2/bson"
)

type ScenarioDocument struct {
	ID           bson.ObjectID    `json:"id" bson:"_id,omitempty"`
	ClientID     int64            `json:"clientId" bson:"clientId"`
	CalculatedAt time.Time        `json:"calculatedAt" bson:"calculatedAt"`
	Scenarios    []ScenarioResult `json:"scenarios" bson:"scenarios"`
}

type ScenarioResult struct {
	Type          string         `json:"type" bson:"type"`
	Description   string         `json:"description" bson:"description"`
	ProjectedGain float64        `json:"projectedGain" bson:"projectedGain"`
	RiskLevel     string         `json:"riskLevel" bson:"riskLevel"`
	Timeframe     string         `json:"timeframe" bson:"timeframe"`
	Steps         []ScenarioStep `json:"steps" bson:"steps"`
}

type ScenarioStep struct {
	Action      string  `json:"action" bson:"action"`
	FromAccount string  `json:"fromAccount" bson:"fromAccount"`
	ToAccount   string  `json:"toAccount" bson:"toAccount"`
	Amount      float64 `json:"amount" bson:"amount"`
}
