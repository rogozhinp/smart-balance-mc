package health_test

import (
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/smart-balance/api-gateway/internal/config"
	"github.com/smart-balance/api-gateway/internal/health"
)

func TestHealthAllUp(t *testing.T) {
	backend := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusOK)
	}))
	defer backend.Close()

	routes := []config.ServiceRoute{
		{PathPrefix: "/api/clients", TargetURL: backend.URL},
		{PathPrefix: "/api/offers", TargetURL: backend.URL},
	}

	handler := health.NewHandler(routes)
	req := httptest.NewRequest(http.MethodGet, "/health", nil)
	rr := httptest.NewRecorder()
	handler.ServeHTTP(rr, req)

	if rr.Code != http.StatusOK {
		t.Fatalf("expected 200, got %d", rr.Code)
	}

	var resp health.Response
	json.NewDecoder(rr.Body).Decode(&resp)

	if resp.Status != "UP" {
		t.Errorf("expected UP, got %s", resp.Status)
	}
}

func TestHealthDegraded(t *testing.T) {
	backend := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusOK)
	}))
	defer backend.Close()

	routes := []config.ServiceRoute{
		{PathPrefix: "/api/clients", TargetURL: backend.URL},
		{PathPrefix: "/api/offers", TargetURL: "http://localhost:1"},
	}

	handler := health.NewHandler(routes)
	req := httptest.NewRequest(http.MethodGet, "/health", nil)
	rr := httptest.NewRecorder()
	handler.ServeHTTP(rr, req)

	var resp health.Response
	json.NewDecoder(rr.Body).Decode(&resp)

	if resp.Status != "DEGRADED" {
		t.Errorf("expected DEGRADED, got %s", resp.Status)
	}
}
