package main

import (
	"context"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"

	"github.com/smart-balance/ai-agent-service/internal/consumer"
	"github.com/smart-balance/ai-agent-service/internal/handler"
	mongoclient "github.com/smart-balance/ai-agent-service/internal/mongodb"
	"github.com/smart-balance/ai-agent-service/internal/producer"
	"github.com/smart-balance/ai-agent-service/internal/rest"
	"github.com/smart-balance/ai-agent-service/internal/telemetry"
	"go.opentelemetry.io/contrib/instrumentation/net/http/otelhttp"
)

func main() {
	jsonHandler := slog.NewJSONHandler(os.Stdout, nil)
	logger := slog.New(telemetry.NewTraceHandler("ai-agent-service", jsonHandler))
	slog.SetDefault(logger)

	kafkaBrokers := getEnv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")
	mongoURI := getEnv("MONGODB_URI", "mongodb://localhost:27017")
	mongoDB := getEnv("MONGODB_DATABASE", "smart_balance")
	httpPort := getEnv("HTTP_PORT", "8085")
	jaegerEndpoint := getEnv("JAEGER_ENDPOINT", "localhost:4317")

	ctx, cancel := context.WithCancel(context.Background())
	defer cancel()

	shutdown, err := telemetry.Init(ctx, "ai-agent-service", jaegerEndpoint)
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

	kafkaProducer := producer.NewKafkaProducer(kafkaBrokers, "offer.created")
	defer kafkaProducer.Close()

	scenarioHandler := handler.NewScenarioHandler(mongoClient, kafkaProducer)
	kafkaConsumer := consumer.NewKafkaConsumer(kafkaBrokers, "scenarios.calculated", "ai-agent", scenarioHandler)

	go func() {
		slog.Info("Starting Kafka consumer", "topic", "scenarios.calculated", "brokers", kafkaBrokers)
		if err := kafkaConsumer.Start(ctx); err != nil {
			slog.Error("Kafka consumer error", "error", err)
			cancel()
		}
	}()

	mux := http.NewServeMux()
	offerHandler := rest.NewOfferHandler(mongoClient)
	offerHandler.RegisterRoutes(mux)

	go func() {
		addr := ":" + httpPort
		slog.Info("Starting HTTP server", "port", httpPort)
		if err := http.ListenAndServe(addr, otelhttp.NewHandler(mux, "ai-agent-service")); err != nil {
			slog.Error("HTTP server error", "error", err)
			cancel()
		}
	}()

	slog.Info("ai-agent-service started")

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
