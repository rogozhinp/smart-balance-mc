package handler

import (
	"context"
	"encoding/json"
	"log/slog"

	"github.com/smart-balance/notification-svc/internal/model"
	"github.com/smart-balance/notification-svc/internal/rabbitmq"
)

type OfferHandler struct {
	rabbit *rabbitmq.Client
}

func NewOfferHandler(rabbit *rabbitmq.Client) *OfferHandler {
	return &OfferHandler{rabbit: rabbit}
}

func (h *OfferHandler) Handle(ctx context.Context, message []byte) error {
	var event model.OfferCreatedEvent
	if err := json.Unmarshal(message, &event); err != nil {
		slog.Error("Failed to unmarshal offer.created event", "error", err)
		return nil
	}

	slog.Info("Processing offer.created",
		"clientId", event.ClientID,
		"offerId", event.OfferID,
		"scenarioType", event.ScenarioType,
		"channel", event.Channel,
	)

	routingKey := rabbitmq.RoutingKeyForChannel(event.Channel)

	if err := h.rabbit.Publish(ctx, routingKey, message); err != nil {
		slog.Error("Failed to publish to RabbitMQ",
			"routingKey", routingKey,
			"clientId", event.ClientID,
			"error", err,
		)
		return nil
	}

	slog.Info("Published notification",
		"clientId", event.ClientID,
		"routingKey", routingKey,
		"offerId", event.OfferID,
	)

	return nil
}
