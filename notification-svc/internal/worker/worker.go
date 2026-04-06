package worker

import (
	"context"
	"encoding/json"
	"fmt"
	"log/slog"
	"time"

	amqp "github.com/rabbitmq/amqp091-go"
	"github.com/smart-balance/notification-svc/internal/model"
	"github.com/smart-balance/notification-svc/internal/mongodb"
	"github.com/smart-balance/notification-svc/internal/telemetry"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"
)

var tracer = telemetry.Tracer("notification-worker")

type Worker struct {
	channel string
	queue   string
	mongo   *mongodb.Client
}

func New(channel, queue string, mongo *mongodb.Client) *Worker {
	return &Worker{channel: channel, queue: queue, mongo: mongo}
}

func (w *Worker) Start(ctx context.Context, rabbitConn *amqp.Connection) error {
	ch, err := rabbitConn.Channel()
	if err != nil {
		return fmt.Errorf("%s-worker: open channel: %w", w.channel, err)
	}
	defer ch.Close()

	msgs, err := ch.Consume(w.queue, w.channel+"-worker", true, false, false, false, nil)
	if err != nil {
		return fmt.Errorf("%s-worker: consume: %w", w.channel, err)
	}

	slog.Info("Worker started", "channel", w.channel, "queue", w.queue)

	for {
		select {
		case <-ctx.Done():
			slog.Info("Worker stopping", "channel", w.channel)
			return nil
		case msg, ok := <-msgs:
			if !ok {
				return nil
			}
			w.process(ctx, msg)
		}
	}
}

func (w *Worker) process(ctx context.Context, msg amqp.Delivery) {
	ctx, span := tracer.Start(ctx, "notification.process",
		trace.WithAttributes(
			attribute.String("notification.channel", w.channel),
			attribute.String("notification.queue", w.queue),
		),
	)
	defer span.End()

	var event model.OfferCreatedEvent
	if err := json.Unmarshal(msg.Body, &event); err != nil {
		slog.Error("Failed to unmarshal notification", "channel", w.channel, "error", err)
		span.RecordError(err)
		return
	}

	span.SetAttributes(
		attribute.Int64("notification.clientId", event.ClientID),
		attribute.String("notification.offerId", event.OfferID),
		attribute.String("notification.scenarioType", event.ScenarioType),
	)

	slog.Info("Sending notification (mock)",
		"channel", w.channel,
		"clientId", event.ClientID,
		"offerId", event.OfferID,
		"scenarioType", event.ScenarioType,
	)

	status := model.NotificationStatusSent
	notification := &model.Notification{
		ClientID: event.ClientID,
		Channel:  w.channel,
		Message:  fmt.Sprintf("Offer %s for client %d: %s", event.OfferID, event.ClientID, event.ScenarioType),
		Status:   status,
		SentAt:   time.Now(),
	}

	{
		_, dbSpan := tracer.Start(ctx, "mongodb.saveNotification",
			trace.WithAttributes(
				attribute.Int64("db.clientId", event.ClientID),
				attribute.String("db.channel", w.channel),
			),
		)
		if err := w.mongo.SaveNotification(ctx, notification); err != nil {
			slog.Error("Failed to save notification", "channel", w.channel, "error", err)
			dbSpan.RecordError(err)
			dbSpan.End()
			return
		}
		dbSpan.End()
	}

	slog.Info("Notification saved",
		"channel", w.channel,
		"clientId", event.ClientID,
		"status", status,
	)
}
