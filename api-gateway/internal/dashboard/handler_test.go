package dashboard_test

import (
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/smart-balance/api-gateway/internal/dashboard"
)

func newRouter(h *dashboard.Handler) *chi.Mux {
	r := chi.NewRouter()
	r.Get("/api/dashboard/{clientId}", h.GetDashboard)
	return r
}

func TestDashboardAllServicesUp(t *testing.T) {
	clientSvc := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch {
		case r.URL.Path == "/clients/1":
			w.Write([]byte(`{"id":1,"username":"test"}`))
		case r.URL.Path == "/clients/1/accounts":
			w.Write([]byte(`[{"id":10,"balance":1000}]`))
		case r.URL.Path == "/clients/1/transactions":
			w.Write([]byte(`{"content":[{"id":100}]}`))
		}
	}))
	defer clientSvc.Close()

	scenarioSvc := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte(`{"id":"s1","clientId":1}`))
	}))
	defer scenarioSvc.Close()

	offerSvc := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte(`{"id":"o1","clientId":1}`))
	}))
	defer offerSvc.Close()

	h := dashboard.NewHandler(clientSvc.URL, scenarioSvc.URL, offerSvc.URL)
	r := newRouter(h)

	req := httptest.NewRequest(http.MethodGet, "/api/dashboard/1", nil)
	req.Header.Set("Authorization", "Bearer token123")
	rr := httptest.NewRecorder()
	r.ServeHTTP(rr, req)

	if rr.Code != http.StatusOK {
		t.Fatalf("expected 200, got %d", rr.Code)
	}

	var resp dashboard.DashboardResponse
	json.NewDecoder(rr.Body).Decode(&resp)

	if string(resp.Profile) == "null" {
		t.Error("expected profile, got null")
	}
	if string(resp.Accounts) == "null" {
		t.Error("expected accounts, got null")
	}
	if string(resp.RecentTransactions) == "null" {
		t.Error("expected recentTransactions, got null")
	}
	if string(resp.LatestScenarios) == "null" {
		t.Error("expected latestScenarios, got null")
	}
	if string(resp.LatestOffer) == "null" {
		t.Error("expected latestOffer, got null")
	}
}

func TestDashboardGracefulDegradation(t *testing.T) {
	clientSvc := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch {
		case r.URL.Path == "/clients/1":
			w.Write([]byte(`{"id":1,"username":"test"}`))
		case r.URL.Path == "/clients/1/accounts":
			w.Write([]byte(`[{"id":10}]`))
		case r.URL.Path == "/clients/1/transactions":
			w.Write([]byte(`{"content":[]}`))
		}
	}))
	defer clientSvc.Close()

	// scenario-engine and ai-agent-service are down
	h := dashboard.NewHandler(clientSvc.URL, "http://localhost:1", "http://localhost:1")
	r := newRouter(h)

	req := httptest.NewRequest(http.MethodGet, "/api/dashboard/1", nil)
	rr := httptest.NewRecorder()
	r.ServeHTTP(rr, req)

	if rr.Code != http.StatusOK {
		t.Fatalf("expected 200 even with degradation, got %d", rr.Code)
	}

	var resp dashboard.DashboardResponse
	json.NewDecoder(rr.Body).Decode(&resp)

	if string(resp.Profile) == "null" {
		t.Error("profile should still be available")
	}
	if string(resp.LatestScenarios) != "null" {
		t.Error("latestScenarios should be null when service is down")
	}
	if string(resp.LatestOffer) != "null" {
		t.Error("latestOffer should be null when service is down")
	}
}

func TestDashboardForwardsAuthHeader(t *testing.T) {
	var receivedAuth string
	backend := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		receivedAuth = r.Header.Get("Authorization")
		w.Write([]byte(`{}`))
	}))
	defer backend.Close()

	h := dashboard.NewHandler(backend.URL, backend.URL, backend.URL)
	r := newRouter(h)

	req := httptest.NewRequest(http.MethodGet, "/api/dashboard/1", nil)
	req.Header.Set("Authorization", "Bearer my-jwt")
	rr := httptest.NewRecorder()
	r.ServeHTTP(rr, req)

	if receivedAuth != "Bearer my-jwt" {
		t.Errorf("expected auth header forwarded, got %q", receivedAuth)
	}
}

func TestDashboardParallelExecution(t *testing.T) {
	// Each backend sleeps 200ms. If calls are sequential, total > 800ms.
	// If parallel, total should be ~200ms.
	backend := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		time.Sleep(200 * time.Millisecond)
		w.Write([]byte(`{}`))
	}))
	defer backend.Close()

	h := dashboard.NewHandler(backend.URL, backend.URL, backend.URL)
	r := newRouter(h)

	req := httptest.NewRequest(http.MethodGet, "/api/dashboard/1", nil)
	rr := httptest.NewRecorder()

	start := time.Now()
	r.ServeHTTP(rr, req)
	elapsed := time.Since(start)

	if elapsed > 600*time.Millisecond {
		t.Errorf("calls appear sequential: took %v (expected <600ms for parallel)", elapsed)
	}
}
