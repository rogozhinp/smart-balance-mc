package consumer

import (
	"context"
	"log/slog"

	"github.com/segmentio/kafka-go"
	"github.com/smart-balance/ai-agent-service/internal/telemetry"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"
)

var tracer = telemetry.Tracer("kafka-consumer")

type MessageHandler interface {
	Handle(ctx context.Context, message []byte) error
}

type KafkaConsumer struct {
	reader  *kafka.Reader
	handler MessageHandler
}

func NewKafkaConsumer(brokers, topic, groupID string, handler MessageHandler) *KafkaConsumer {
	reader := kafka.NewReader(kafka.ReaderConfig{
		Brokers:  []string{brokers},
		Topic:    topic,
		GroupID:  groupID,
		MinBytes: 1,
		MaxBytes: 10e6,
	})

	return &KafkaConsumer{
		reader:  reader,
		handler: handler,
	}
}

func (c *KafkaConsumer) Start(ctx context.Context) error {
	defer c.reader.Close()

	for {
		msg, err := c.reader.ReadMessage(ctx)
		if err != nil {
			if ctx.Err() != nil {
				return nil // context cancelled, graceful shutdown
			}
			slog.Error("Failed to read message", "error", err)
			continue
		}

		slog.Debug("Received Kafka message",
			"topic", msg.Topic,
			"partition", msg.Partition,
			"offset", msg.Offset,
			"key", string(msg.Key),
		)

		msgCtx := telemetry.ExtractTraceContext(ctx, msg.Headers)
		msgCtx, span := tracer.Start(msgCtx, msg.Topic+" receive",
			trace.WithSpanKind(trace.SpanKindConsumer),
			trace.WithAttributes(
				attribute.String("messaging.system", "kafka"),
				attribute.String("messaging.destination.name", msg.Topic),
				attribute.Int("messaging.kafka.partition", msg.Partition),
				attribute.Int64("messaging.kafka.offset", msg.Offset),
			),
		)

		if err := c.handler.Handle(msgCtx, msg.Value); err != nil {
			slog.Error("Failed to handle message", "error", err, "offset", msg.Offset)
			span.RecordError(err)
		}
		span.End()
	}
}
