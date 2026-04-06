package main

import (
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"

	"github.com/go-chi/chi/v5"
	"github.com/go-chi/chi/v5/middleware"
	"github.com/smart-balance/api-gateway/internal/config"
	"github.com/smart-balance/api-gateway/internal/dashboard"
	"github.com/smart-balance/api-gateway/internal/health"
	"github.com/smart-balance/api-gateway/internal/proxy"
	"github.com/smart-balance/api-gateway/internal/ratelimit"
	"github.com/smart-balance/api-gateway/internal/swagger"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil)).With("service", "api-gateway")
	slog.SetDefault(logger)

	cfg := config.Load()

	r := chi.NewRouter()
	r.Use(middleware.Logger)
	r.Use(middleware.Recoverer)
	r.Use(middleware.RequestID)
	r.Use(ratelimit.New(100).Middleware)

	r.Get("/health", health.NewHandler(cfg.Routes))

	r.Mount("/swagger", swagger.NewRouter(cfg.OpenAPISpecsDir))

	dashHandler := dashboard.NewHandler(cfg.ClientDataService, cfg.ScenarioEngine, cfg.AIAgentService)
	r.Get("/api/dashboard/{clientId}", dashHandler.GetDashboard)

	for _, route := range cfg.Routes {
		slog.Info("Registering proxy route", "prefix", route.PathPrefix, "target", route.TargetURL)
		r.Handle(route.PathPrefix+"/*", proxy.NewHandler(route.PathPrefix, route.TargetURL))
	}

	go func() {
		addr := ":" + cfg.Port
		slog.Info("Starting api-gateway", "port", cfg.Port)
		if err := http.ListenAndServe(addr, r); err != nil {
			slog.Error("HTTP server error", "error", err)
			os.Exit(1)
		}
	}()

	sigCh := make(chan os.Signal, 1)
	signal.Notify(sigCh, syscall.SIGINT, syscall.SIGTERM)
	<-sigCh

	slog.Info("Shutting down api-gateway")
}
