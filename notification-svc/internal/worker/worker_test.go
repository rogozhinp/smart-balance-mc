package worker_test

import (
	"context"
	"encoding/json"
	"testing"
	"time"

	amqp "github.com/rabbitmq/amqp091-go"
	"github.com/smart-balance/notification-svc/internal/model"
	mongoclient "github.com/smart-balance/notification-svc/internal/mongodb"
	"github.com/smart-balance/notification-svc/internal/rabbitmq"
	"github.com/smart-balance/notification-svc/internal/worker"
	mongomodule "github.com/testcontainers/testcontainers-go/modules/mongodb"
	rabbitmodule "github.com/testcontainers/testcontainers-go/modules/rabbitmq"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

func TestWorkersIntegration(t *testing.T) {
	ctx := context.Background()

	// Start MongoDB container
	mongoC, err := mongomodule.Run(ctx, "mongo:7.0")
	if err != nil {
		t.Fatalf("Failed to start MongoDB: %v", err)
	}
	defer func() { _ = mongoC.Terminate(ctx) }()

	mongoURI, err := mongoC.ConnectionString(ctx)
	if err != nil {
		t.Fatalf("Failed to get MongoDB URI: %v", err)
	}

	// Start RabbitMQ container
	rabbitC, err := rabbitmodule.Run(ctx, "rabbitmq:3.13-management")
	if err != nil {
		t.Fatalf("Failed to start RabbitMQ: %v", err)
	}
	defer func() { _ = rabbitC.Terminate(ctx) }()

	rabbitURI, err := rabbitC.AmqpURL(ctx)
	if err != nil {
		t.Fatalf("Failed to get RabbitMQ URI: %v", err)
	}

	// Connect MongoDB
	mc, err := mongoclient.Connect(ctx, mongoURI, "smart_balance")
	if err != nil {
		t.Fatalf("Failed to connect MongoDB: %v", err)
	}
	defer mc.Disconnect(ctx)

	// Connect RabbitMQ (declares exchange + queues)
	rc, err := rabbitmq.Connect(rabbitURI)
	if err != nil {
		t.Fatalf("Failed to connect RabbitMQ: %v", err)
	}
	defer rc.Close()

	// Start 3 workers
	workerCtx, cancel := context.WithCancel(ctx)
	defer cancel()

	workers := []*worker.Worker{
		worker.New("EMAIL", "email.queue", mc),
		worker.New("PUSH", "push.queue", mc),
		worker.New("SMS", "sms.queue", mc),
	}

	for _, w := range workers {
		go func() {
			_ = w.Start(workerCtx, rc.Conn())
		}()
	}

	time.Sleep(1 * time.Second)

	// Publish messages to each queue via the exchange
	publishToExchange(t, rabbitURI, "notification.email", model.OfferCreatedEvent{
		ClientID: 100, OfferID: "offer-1", ScenarioType: "DEPOSIT_OPT", Channel: "EMAIL", Timestamp: time.Now(),
	})
	publishToExchange(t, rabbitURI, "notification.push", model.OfferCreatedEvent{
		ClientID: 200, OfferID: "offer-2", ScenarioType: "CASHBACK", Channel: "PUSH", Timestamp: time.Now(),
	})
	publishToExchange(t, rabbitURI, "notification.sms", model.OfferCreatedEvent{
		ClientID: 300, OfferID: "offer-3", ScenarioType: "CREDIT_REPAY", Channel: "SMS", Timestamp: time.Now(),
	})

	time.Sleep(3 * time.Second)
	cancel()

	// Verify all 3 notifications saved to MongoDB
	notifications := findNotifications(t, ctx, mongoURI)
	if len(notifications) != 3 {
		t.Fatalf("Expected 3 notifications, got %d", len(notifications))
	}

	channels := map[string]bool{}
	for _, n := range notifications {
		channels[n.Channel] = true
		if n.Status != model.NotificationStatusSent {
			t.Errorf("Expected status SENT, got %s for channel %s", n.Status, n.Channel)
		}
		if n.Message == "" {
			t.Errorf("Expected non-empty message for channel %s", n.Channel)
		}
		if n.SentAt.IsZero() {
			t.Errorf("Expected non-zero sentAt for channel %s", n.Channel)
		}
	}

	for _, ch := range []string{"EMAIL", "PUSH", "SMS"} {
		if !channels[ch] {
			t.Errorf("Missing notification for channel %s", ch)
		}
	}
}

func publishToExchange(t *testing.T, uri, routingKey string, event model.OfferCreatedEvent) {
	t.Helper()
	conn, err := amqp.Dial(uri)
	if err != nil {
		t.Fatalf("Failed to dial RabbitMQ: %v", err)
	}
	defer conn.Close()

	ch, err := conn.Channel()
	if err != nil {
		t.Fatalf("Failed to open channel: %v", err)
	}
	defer ch.Close()

	data, err := json.Marshal(event)
	if err != nil {
		t.Fatalf("Failed to marshal event: %v", err)
	}

	err = ch.PublishWithContext(context.Background(), rabbitmq.ExchangeName, routingKey, false, false,
		amqp.Publishing{
			ContentType: "application/json",
			Body:        data,
		},
	)
	if err != nil {
		t.Fatalf("Failed to publish to %s: %v", routingKey, err)
	}
}

func findNotifications(t *testing.T, ctx context.Context, uri string) []model.Notification {
	t.Helper()
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		t.Fatalf("Failed to connect to read notifications: %v", err)
	}
	defer func() { _ = client.Disconnect(ctx) }()

	coll := client.Database("smart_balance").Collection("notifications")
	cursor, err := coll.Find(ctx, bson.M{})
	if err != nil {
		t.Fatalf("Failed to find notifications: %v", err)
	}
	defer cursor.Close(ctx)

	var notifications []model.Notification
	if err := cursor.All(ctx, &notifications); err != nil {
		t.Fatalf("Failed to decode notifications: %v", err)
	}
	return notifications
}
