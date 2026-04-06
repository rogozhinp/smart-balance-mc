package handler_test

import (
	"context"
	"encoding/json"
	"fmt"
	"log"
	"testing"
	"time"

	"github.com/segmentio/kafka-go"
	"github.com/smart-balance/ai-agent-service/internal/consumer"
	"github.com/smart-balance/ai-agent-service/internal/handler"
	"github.com/smart-balance/ai-agent-service/internal/model"
	mongoclient "github.com/smart-balance/ai-agent-service/internal/mongodb"
	"github.com/smart-balance/ai-agent-service/internal/producer"
	kafkamodule "github.com/testcontainers/testcontainers-go/modules/kafka"
	mongomodule "github.com/testcontainers/testcontainers-go/modules/mongodb"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

func TestScenarioHandlerIntegration(t *testing.T) {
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

	// Start Kafka container
	kafkaC, err := kafkamodule.Run(ctx, "confluentinc/cp-kafka:7.6.0",
		kafkamodule.WithClusterID("test-cluster"),
	)
	if err != nil {
		t.Fatalf("Failed to start Kafka: %v", err)
	}
	defer func() { _ = kafkaC.Terminate(ctx) }()

	kafkaBrokers, err := kafkaC.Brokers(ctx)
	if err != nil {
		t.Fatalf("Failed to get Kafka brokers: %v", err)
	}

	// Seed MongoDB with a scenario document
	seedMongoDB(t, ctx, mongoURI)

	// Connect our MongoDB client
	mc, err := mongoclient.Connect(ctx, mongoURI, "smart_balance")
	if err != nil {
		t.Fatalf("Failed to connect MongoDB client: %v", err)
	}
	defer mc.Disconnect(ctx)

	// Create Kafka topics
	createTopic(t, kafkaBrokers[0], "scenarios.calculated")
	createTopic(t, kafkaBrokers[0], "offer.created")

	// Create producer and handler
	kp := producer.NewKafkaProducer(kafkaBrokers[0], "offer.created")
	defer kp.Close()

	h := handler.NewScenarioHandler(mc, kp)
	kc := consumer.NewKafkaConsumer(kafkaBrokers[0], "scenarios.calculated", "ai-agent-test", h)

	consumerCtx, cancel := context.WithCancel(ctx)
	defer cancel()

	done := make(chan struct{})
	go func() {
		_ = kc.Start(consumerCtx)
		close(done)
	}()

	// Publish event
	time.Sleep(2 * time.Second)

	event := model.ScenariosCalculatedEvent{
		ClientID:      999,
		ScenarioCount: 2,
		CalculationID: "test-calc-id",
		Timestamp:     time.Now(),
	}
	publishEvent(t, kafkaBrokers[0], "scenarios.calculated", event)

	// Wait for processing
	time.Sleep(5 * time.Second)

	cancel()
	<-done

	// Verify scenarios were loaded
	doc, err := mc.FindLatestScenarios(ctx, 999)
	if err != nil {
		t.Fatalf("Expected scenario doc for client 999: %v", err)
	}
	if len(doc.Scenarios) != 2 {
		t.Errorf("Expected 2 scenarios, got %d", len(doc.Scenarios))
	}

	// Verify offer was created in MongoDB
	offer := findOffer(t, ctx, mongoURI, 999)
	if offer == nil {
		t.Fatal("Expected offer for client 999, got nil")
	}
	if offer.ScenarioType != "DEPOSIT_OPT" {
		t.Errorf("Expected best scenario DEPOSIT_OPT, got %s", offer.ScenarioType)
	}
	if offer.Status != model.OfferStatusCreated {
		t.Errorf("Expected status CREATED, got %s", offer.Status)
	}
	if offer.Score == 0 {
		t.Error("Expected non-zero score")
	}
	if offer.Message == "" {
		t.Error("Expected non-empty message")
	}

	// Verify offer.created event was published
	offerEvent := readOfferEvent(t, ctx, kafkaBrokers[0])
	if offerEvent.ClientID != 999 {
		t.Errorf("Expected clientId 999, got %d", offerEvent.ClientID)
	}
	if offerEvent.ScenarioType != "DEPOSIT_OPT" {
		t.Errorf("Expected scenarioType DEPOSIT_OPT, got %s", offerEvent.ScenarioType)
	}
	if offerEvent.OfferID == "" {
		t.Error("Expected non-empty offerId")
	}
	if offerEvent.Channel == "" {
		t.Error("Expected non-empty channel")
	}
}

func seedMongoDB(t *testing.T, ctx context.Context, uri string) {
	t.Helper()
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		t.Fatalf("Failed to connect for seeding: %v", err)
	}
	defer func() { _ = client.Disconnect(ctx) }()

	coll := client.Database("smart_balance").Collection("scenarios")
	_, err = coll.InsertOne(ctx, bson.M{
		"clientId":     int64(999),
		"calculatedAt": time.Now(),
		"scenarios": bson.A{
			bson.M{
				"type": "DEPOSIT_OPT", "description": "Test deposit",
				"projectedGain": 800.0, "riskLevel": "LOW", "timeframe": "12_MONTHS",
				"steps": bson.A{bson.M{"action": "TRANSFER", "fromAccount": "CHECKING", "toAccount": "DEPOSIT", "amount": 10000.0}},
			},
			bson.M{
				"type": "CASHBACK", "description": "Test cashback",
				"projectedGain": 150.0, "riskLevel": "MEDIUM", "timeframe": "3_MONTHS",
				"steps": bson.A{bson.M{"action": "OPTIMIZE", "fromAccount": "CHECKING", "toAccount": "CHECKING", "amount": 5000.0}},
			},
		},
	})
	if err != nil {
		t.Fatalf("Failed to seed MongoDB: %v", err)
	}
}

func createTopic(t *testing.T, broker, topic string) {
	t.Helper()
	conn, err := kafka.Dial("tcp", broker)
	if err != nil {
		t.Fatalf("Failed to dial Kafka: %v", err)
	}
	defer conn.Close()

	err = conn.CreateTopics(kafka.TopicConfig{
		Topic:             topic,
		NumPartitions:     1,
		ReplicationFactor: 1,
	})
	if err != nil {
		log.Printf("Topic creation (may already exist): %v", err)
	}
}

func publishEvent(t *testing.T, broker, topic string, event model.ScenariosCalculatedEvent) {
	t.Helper()
	data, err := json.Marshal(event)
	if err != nil {
		t.Fatalf("Failed to marshal event: %v", err)
	}

	writer := &kafka.Writer{
		Addr:  kafka.TCP(broker),
		Topic: topic,
	}
	defer writer.Close()

	err = writer.WriteMessages(context.Background(), kafka.Message{
		Key:   []byte(fmt.Sprintf("%d", event.ClientID)),
		Value: data,
	})
	if err != nil {
		t.Fatalf("Failed to publish event: %v", err)
	}
}

func findOffer(t *testing.T, ctx context.Context, uri string, clientID int64) *model.Offer {
	t.Helper()
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		t.Fatalf("Failed to connect to read offer: %v", err)
	}
	defer func() { _ = client.Disconnect(ctx) }()

	coll := client.Database("smart_balance").Collection("offers")
	var offer model.Offer
	err = coll.FindOne(ctx, bson.M{"clientId": clientID}).Decode(&offer)
	if err != nil {
		return nil
	}
	return &offer
}

func readOfferEvent(t *testing.T, ctx context.Context, broker string) model.OfferCreatedEvent {
	t.Helper()
	reader := kafka.NewReader(kafka.ReaderConfig{
		Brokers:  []string{broker},
		Topic:    "offer.created",
		GroupID:  "test-offer-reader",
		MinBytes: 1,
		MaxBytes: 10e6,
	})
	defer reader.Close()

	readCtx, cancel := context.WithTimeout(ctx, 10*time.Second)
	defer cancel()

	msg, err := reader.ReadMessage(readCtx)
	if err != nil {
		t.Fatalf("Failed to read offer.created event: %v", err)
	}

	var event model.OfferCreatedEvent
	if err := json.Unmarshal(msg.Value, &event); err != nil {
		t.Fatalf("Failed to unmarshal offer event: %v", err)
	}
	return event
}
