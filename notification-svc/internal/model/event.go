package model

import "time"

type OfferCreatedEvent struct {
	ClientID     int64     `json:"clientId"`
	OfferID      string    `json:"offerId"`
	ScenarioType string    `json:"scenarioType"`
	Channel      string    `json:"channel"`
	Timestamp    time.Time `json:"timestamp"`
}
