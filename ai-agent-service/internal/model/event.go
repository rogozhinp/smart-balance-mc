package model

import "time"

type ScenariosCalculatedEvent struct {
	ClientID      int64     `json:"clientId"`
	ScenarioCount int       `json:"scenarioCount"`
	CalculationID string    `json:"calculationId"`
	Timestamp     time.Time `json:"timestamp"`
}
