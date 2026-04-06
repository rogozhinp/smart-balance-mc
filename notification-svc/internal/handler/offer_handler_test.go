package handler_test

import (
	"context"
	"encoding/json"
	"fmt"
	"log"
	"testing"
	"time"

	"github.com/segmentio/kafka-go"
	"github.com/smart-balance/notification-svc/internal/consumer"
	"github.com/smart-balance/notification-svc/internal/handler"
	"github.com/smart-balance/notification-svc/internal/model"
	"github.com/smart-balance/notification-svc/internal/rabbitmq"
	kafkamodule "github.com/testcontainers/testcontainers-go/modules/kafka"
	rabbitmodule "github.com/testcontainers/testcontainers-go/modules/rabbitmq"

	amqp "github.com/rabbitmq/amqp091-go"
)

func TestOfferHandlerIntegration(t *testing.T) {
	ctx := context.Background()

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

	// Connect RabbitMQ client (declares exchange + queues)
	rabbitClient, err := rabbitmq.Connect(rabbitURI)
	if err != nil {
		t.Fatalf("Failed to connect RabbitMQ: %v", err)
	}
	defer rabbitClient.Close()

	// Create Kafka topic
	createTopic(t, kafkaBrokers[0], "offer.created")

	// Set up consumers on RabbitMQ queues to verify messages
	pushMsgs := consumeQueue(t, rabbitURI, "push.queue")
	emailMsgs := consumeQueue(t, rabbitURI, "email.queue")
	smsMsgs := consumeQueue(t, rabbitURI, "sms.queue")

	// Create handler and Kafka consumer
	h := handler.NewOfferHandler(rabbitClient)
	kc := consumer.NewKafkaConsumer(kafkaBrokers[0], "offer.created", "notification-test", h)

	consumerCtx, cancel := context.WithCancel(ctx)
	defer cancel()

	done := make(chan struct{})
	go func() {
		_ = kc.Start(consumerCtx)
		close(done)
	}()

	time.Sleep(2 * time.Second)

	// Publish 3 events with different channels
	publishOfferEvent(t, kafkaBrokers[0], model.OfferCreatedEvent{
		ClientID: 100, OfferID: "offer-1", ScenarioType: "DEPOSIT_OPT",
		Channel: "PUSH", Timestamp: time.Now(),
	})
	publishOfferEvent(t, kafkaBrokers[0], model.OfferCreatedEvent{
		ClientID: 200, OfferID: "offer-2", ScenarioType: "CASHBACK",
		Channel: "EMAIL", Timestamp: time.Now(),
	})
	publishOfferEvent(t, kafkaBrokers[0], model.OfferCreatedEvent{
		ClientID: 300, OfferID: "offer-3", ScenarioType: "CREDIT_REPAY",
		Channel: "SMS", Timestamp: time.Now(),
	})

	time.Sleep(5 * time.Second)
	cancel()
	<-done

	// Verify PUSH message
	select {
	case msg := <-pushMsgs:
		var event model.OfferCreatedEvent
		json.Unmarshal(msg.Body, &event)
		if event.ClientID != 100 {
			t.Errorf("push: expected clientId 100, got %d", event.ClientID)
		}
	default:
		t.Error("Expected message on push.queue")
	}

	// Verify EMAIL message
	select {
	case msg := <-emailMsgs:
		var event model.OfferCreatedEvent
		json.Unmarshal(msg.Body, &event)
		if event.ClientID != 200 {
			t.Errorf("email: expected clientId 200, got %d", event.ClientID)
		}
	default:
		t.Error("Expected message on email.queue")
	}

	// Verify SMS message
	select {
	case msg := <-smsMsgs:
		var event model.OfferCreatedEvent
		json.Unmarshal(msg.Body, &event)
		if event.ClientID != 300 {
			t.Errorf("sms: expected clientId 300, got %d", event.ClientID)
		}
	default:
		t.Error("Expected message on sms.queue")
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

func publishOfferEvent(t *testing.T, broker string, event model.OfferCreatedEvent) {
	t.Helper()
	data, err := json.Marshal(event)
	if err != nil {
		t.Fatalf("Failed to marshal event: %v", err)
	}

	writer := &kafka.Writer{
		Addr:  kafka.TCP(broker),
		Topic: "offer.created",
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

func consumeQueue(t *testing.T, uri, queue string) <-chan amqp.Delivery {
	t.Helper()
	conn, err := amqp.Dial(uri)
	if err != nil {
		t.Fatalf("Failed to dial RabbitMQ for consuming: %v", err)
	}
	t.Cleanup(func() { conn.Close() })

	ch, err := conn.Channel()
	if err != nil {
		t.Fatalf("Failed to open channel: %v", err)
	}
	t.Cleanup(func() { ch.Close() })

	msgs, err := ch.Consume(queue, "", true, false, false, false, nil)
	if err != nil {
		t.Fatalf("Failed to consume queue %s: %v", queue, err)
	}

	return msgs
}
