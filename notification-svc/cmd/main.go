package main

import (
	"context"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"

	"github.com/smart-balance/notification-svc/internal/consumer"
	"github.com/smart-balance/notification-svc/internal/handler"
	mongoclient "github.com/smart-balance/notification-svc/internal/mongodb"
	"github.com/smart-balance/notification-svc/internal/rabbitmq"
	"github.com/smart-balance/notification-svc/internal/rest"
	"github.com/smart-balance/notification-svc/internal/telemetry"
	"github.com/smart-balance/notification-svc/internal/worker"
	"go.opentelemetry.io/contrib/instrumentation/net/http/otelhttp"
)

func main() {
	jsonHandler := slog.NewJSONHandler(os.Stdout, nil)
	logger := slog.New(telemetry.NewTraceHandler("notification-svc", jsonHandler))
	slog.SetDefault(logger)

	kafkaBrokers := getEnv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")
	rabbitURI := getEnv("RABBITMQ_URI", "amqp://guest:guest@localhost:5672/")
	mongoURI := getEnv("MONGODB_URI", "mongodb://localhost:27017")
	mongoDB := getEnv("MONGODB_DATABASE", "smart_balance")
	httpPort := getEnv("HTTP_PORT", "8086")
	jaegerEndpoint := getEnv("JAEGER_ENDPOINT", "localhost:4317")

	ctx, cancel := context.WithCancel(context.Background())
	defer cancel()

	shutdown, err := telemetry.Init(ctx, "notification-svc", jaegerEndpoint)
	if err != nil {
		slog.Error("Failed to init telemetry", "error", err)
		os.Exit(1)
	}
	defer shutdown(ctx)

	mongoClient, err := mongoclient.Connect(ctx, mongoURI, mongoDB)
	if err != nil {
		slog.Error("Failed to connect to MongoDB", "error", err)
		os.Exit(1)
	}
	defer mongoClient.Disconnect(ctx)

	rabbitClient, err := rabbitmq.Connect(rabbitURI)
	if err != nil {
		slog.Error("Failed to connect to RabbitMQ", "error", err)
		os.Exit(1)
	}
	defer rabbitClient.Close()

	offerHandler := handler.NewOfferHandler(rabbitClient)
	kafkaConsumer := consumer.NewKafkaConsumer(kafkaBrokers, "offer.created", "notification-svc", offerHandler)

	go func() {
		slog.Info("Starting Kafka consumer", "topic", "offer.created", "brokers", kafkaBrokers)
		if err := kafkaConsumer.Start(ctx); err != nil {
			slog.Error("Kafka consumer error", "error", err)
			cancel()
		}
	}()

	workers := []*worker.Worker{
		worker.New("EMAIL", "email.queue", mongoClient),
		worker.New("PUSH", "push.queue", mongoClient),
		worker.New("SMS", "sms.queue", mongoClient),
	}

	for _, w := range workers {
		go func() {
			if err := w.Start(ctx, rabbitClient.Conn()); err != nil {
				slog.Error("Worker error", "error", err)
				cancel()
			}
		}()
	}

	mux := http.NewServeMux()
	notificationHandler := rest.NewNotificationHandler(mongoClient)
	notificationHandler.RegisterRoutes(mux)

	go func() {
		addr := ":" + httpPort
		slog.Info("Starting HTTP server", "port", httpPort)
		if err := http.ListenAndServe(addr, otelhttp.NewHandler(mux, "notification-svc")); err != nil {
			slog.Error("HTTP server error", "error", err)
			cancel()
		}
	}()

	slog.Info("notification-svc started")

	sigCh := make(chan os.Signal, 1)
	signal.Notify(sigCh, syscall.SIGINT, syscall.SIGTERM)
	<-sigCh

	slog.Info("Shutting down")
	cancel()
}

func getEnv(key, defaultVal string) string {
	if val := os.Getenv(key); val != "" {
		return val
	}
	return defaultVal
}
