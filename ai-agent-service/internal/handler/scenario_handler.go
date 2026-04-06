package handler

import (
	"context"
	"encoding/json"
	"fmt"
	"log/slog"
	"time"

	"github.com/smart-balance/ai-agent-service/internal/model"
	mongoclient "github.com/smart-balance/ai-agent-service/internal/mongodb"
	"github.com/smart-balance/ai-agent-service/internal/producer"
	"github.com/smart-balance/ai-agent-service/internal/scoring"
	"github.com/smart-balance/ai-agent-service/internal/telemetry"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"
)

var tracer = telemetry.Tracer("scenario-handler")

type ScenarioHandler struct {
	mongo    *mongoclient.Client
	producer *producer.KafkaProducer
}

func NewScenarioHandler(mongo *mongoclient.Client, producer *producer.KafkaProducer) *ScenarioHandler {
	return &ScenarioHandler{mongo: mongo, producer: producer}
}

func (h *ScenarioHandler) Handle(ctx context.Context, message []byte) error {
	var event model.ScenariosCalculatedEvent
	if err := json.Unmarshal(message, &event); err != nil {
		slog.Error("Failed to unmarshal event", "error", err)
		return nil
	}

	slog.Info("Processing scenarios.calculated",
		"clientId", event.ClientID,
		"scenarioCount", event.ScenarioCount,
		"calculationId", event.CalculationID,
	)

	var doc *model.ScenarioDocument
	{
		_, span := tracer.Start(ctx, "mongodb.findLatestScenarios",
			trace.WithAttributes(attribute.Int64("db.clientId", event.ClientID)),
		)
		var findErr error
		doc, findErr = h.mongo.FindLatestScenarios(ctx, event.ClientID)
		if findErr != nil {
			span.RecordError(findErr)
			span.End()
			slog.Error("Failed to load scenarios from MongoDB",
				"clientId", event.ClientID,
				"error", findErr,
			)
			return nil
		}
		span.End()
	}

	slog.Info("Loaded scenarios from MongoDB",
		"clientId", doc.ClientID,
		"scenarioCount", len(doc.Scenarios),
		"calculatedAt", doc.CalculatedAt,
	)

	if len(doc.Scenarios) == 0 {
		slog.Warn("No scenarios to score", "clientId", doc.ClientID)
		return nil
	}

	var best model.ScenarioResult
	var score float64
	{
		_, span := tracer.Start(ctx, "scoring.selectBest",
			trace.WithAttributes(
				attribute.Int64("scoring.clientId", doc.ClientID),
				attribute.Int("scoring.scenarioCount", len(doc.Scenarios)),
			),
		)
		best, score = scoring.SelectBest(doc.Scenarios)
		span.SetAttributes(
			attribute.String("scoring.bestType", best.Type),
			attribute.Float64("scoring.bestScore", score),
		)
		span.End()
	}

	slog.Info("Selected best scenario",
		"clientId", doc.ClientID,
		"type", best.Type,
		"score", score,
		"projectedGain", best.ProjectedGain,
		"riskLevel", best.RiskLevel,
	)

	offer := &model.Offer{
		ClientID:     doc.ClientID,
		ScenarioType: best.Type,
		Score:        score,
		Message:      fmt.Sprintf("Client %d, %s", doc.ClientID, best.Description),
		Status:       model.OfferStatusCreated,
		Scenario:     best,
		CreatedAt:    time.Now(),
	}

	var offerID string
	{
		_, span := tracer.Start(ctx, "mongodb.saveOffer",
			trace.WithAttributes(attribute.Int64("db.clientId", doc.ClientID)),
		)
		var saveErr error
		offerID, saveErr = h.mongo.SaveOffer(ctx, offer)
		if saveErr != nil {
			span.RecordError(saveErr)
			span.End()
			slog.Error("Failed to save offer", "clientId", doc.ClientID, "error", saveErr)
			return nil
		}
		span.End()
	}

	slog.Info("Offer saved to MongoDB",
		"clientId", doc.ClientID,
		"offerId", offerID,
		"scenarioType", best.Type,
	)

	offerEvent := model.OfferCreatedEvent{
		ClientID:     doc.ClientID,
		OfferID:      offerID,
		ScenarioType: best.Type,
		Channel:      "PUSH",
		Timestamp:    time.Now(),
	}

	key := fmt.Sprintf("%d", doc.ClientID)
	if err := h.producer.Publish(ctx, key, offerEvent); err != nil {
		slog.Error("Failed to publish offer.created", "clientId", doc.ClientID, "error", err)
		return nil
	}

	return nil
}
