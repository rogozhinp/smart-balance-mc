package model

import (
	"time"

	"go.mongodb.org/mongo-driver/v2/bson"
)

type NotificationStatus string

const (
	NotificationStatusSent   NotificationStatus = "SENT"
	NotificationStatusFailed NotificationStatus = "FAILED"
)

type Notification struct {
	ID       bson.ObjectID      `json:"id" bson:"_id,omitempty"`
	ClientID int64              `json:"clientId" bson:"clientId"`
	Channel  string             `json:"channel" bson:"channel"`
	Message  string             `json:"message" bson:"message"`
	Status   NotificationStatus `json:"status" bson:"status"`
	SentAt   time.Time          `json:"sentAt" bson:"sentAt"`
}
