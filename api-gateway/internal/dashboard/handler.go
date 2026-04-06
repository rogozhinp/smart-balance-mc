package dashboard

import (
	"context"
	"encoding/json"
	"fmt"
	"io"
	"log/slog"
	"net/http"
	"sync"
	"time"

	"github.com/go-chi/chi/v5"
)

const downstreamTimeout = 5 * time.Second

type Handler struct {
	clientDataURL  string
	scenarioURL    string
	aiAgentURL     string
	httpClient     *http.Client
}

type DashboardResponse struct {
	Profile             json.RawMessage `json:"profile"`
	Accounts            json.RawMessage `json:"accounts"`
	RecentTransactions  json.RawMessage `json:"recentTransactions"`
	LatestScenarios     json.RawMessage `json:"latestScenarios"`
	LatestOffer         json.RawMessage `json:"latestOffer"`
}

func NewHandler(clientDataURL, scenarioURL, aiAgentURL string) *Handler {
	return &Handler{
		clientDataURL: clientDataURL,
		scenarioURL:   scenarioURL,
		aiAgentURL:    aiAgentURL,
		httpClient:    &http.Client{Timeout: downstreamTimeout},
	}
}

func (h *Handler) GetDashboard(w http.ResponseWriter, r *http.Request) {
	clientID := chi.URLParam(r, "clientId")
	if clientID == "" {
		writeError(w, http.StatusBadRequest, "missing clientId")
		return
	}

	authHeader := r.Header.Get("Authorization")

	type result struct {
		key  string
		data json.RawMessage
	}

	calls := []struct {
		key string
		url string
	}{
		{"profile", fmt.Sprintf("%s/clients/%s", h.clientDataURL, clientID)},
		{"accounts", fmt.Sprintf("%s/clients/%s/accounts", h.clientDataURL, clientID)},
		{"transactions", fmt.Sprintf("%s/clients/%s/transactions?size=10", h.clientDataURL, clientID)},
		{"scenarios", fmt.Sprintf("%s/scenarios/%s", h.scenarioURL, clientID)},
		{"offer", fmt.Sprintf("%s/offers/%s", h.aiAgentURL, clientID)},
	}

	results := make(map[string]json.RawMessage)
	var mu sync.Mutex
	var wg sync.WaitGroup

	for _, c := range calls {
		wg.Add(1)
		go func(key, url string) {
			defer wg.Done()
			data, err := h.fetchJSON(r.Context(), url, authHeader)
			if err != nil {
				slog.Warn("Dashboard: downstream call failed", "key", key, "url", url, "error", err)
				return
			}
			mu.Lock()
			results[key] = data
			mu.Unlock()
		}(c.key, c.url)
	}
	wg.Wait()

	resp := DashboardResponse{
		Profile:            nullIfMissing(results["profile"]),
		Accounts:           nullIfMissing(results["accounts"]),
		RecentTransactions: nullIfMissing(results["transactions"]),
		LatestScenarios:    nullIfMissing(results["scenarios"]),
		LatestOffer:        nullIfMissing(results["offer"]),
	}

	w.Header().Set("Content-Type", "application/json")
	json.NewEncoder(w).Encode(resp)
}

func (h *Handler) fetchJSON(ctx context.Context, url, authHeader string) (json.RawMessage, error) {
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, url, nil)
	if err != nil {
		return nil, err
	}
	if authHeader != "" {
		req.Header.Set("Authorization", authHeader)
	}

	resp, err := h.httpClient.Do(req)
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()

	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return nil, fmt.Errorf("status %d from %s", resp.StatusCode, url)
	}

	body, err := io.ReadAll(resp.Body)
	if err != nil {
		return nil, err
	}

	return json.RawMessage(body), nil
}

func nullIfMissing(data json.RawMessage) json.RawMessage {
	if data == nil {
		return json.RawMessage("null")
	}
	return data
}

func writeError(w http.ResponseWriter, code int, msg string) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(code)
	json.NewEncoder(w).Encode(map[string]any{"code": code, "message": msg})
}
