package model

import (
	"time"

	"go.mongodb.org/mongo-driver/v2/bson"
)

type OfferStatus string

const (
	OfferStatusCreated  OfferStatus = "CREATED"
	OfferStatusSent     OfferStatus = "SENT"
	OfferStatusAccepted OfferStatus = "ACCEPTED"
	OfferStatusRejected OfferStatus = "REJECTED"
)

type Offer struct {
	ID           bson.ObjectID  `json:"id" bson:"_id,omitempty"`
	ClientID     int64          `json:"clientId" bson:"clientId"`
	ScenarioType string         `json:"scenarioType" bson:"scenarioType"`
	Score        float64        `json:"score" bson:"score"`
	Message      string         `json:"message" bson:"message"`
	Status       OfferStatus    `json:"status" bson:"status"`
	Scenario     ScenarioResult `json:"scenario" bson:"scenario"`
	CreatedAt    time.Time      `json:"createdAt" bson:"createdAt"`
}

type OfferCreatedEvent struct {
	ClientID     int64     `json:"clientId"`
	OfferID      string    `json:"offerId"`
	ScenarioType string    `json:"scenarioType"`
	Channel      string    `json:"channel"`
	Timestamp    time.Time `json:"timestamp"`
}
