package health

import (
	"context"
	"encoding/json"
	"net/http"
	"sync"
	"time"

	"github.com/smart-balance/api-gateway/internal/config"
)

type Response struct {
	Status   string            `json:"status"`
	Services map[string]string `json:"services"`
}

func NewHandler(routes []config.ServiceRoute) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		ctx, cancel := context.WithTimeout(r.Context(), 3*time.Second)
		defer cancel()

		services := make(map[string]string)
		var mu sync.Mutex
		var wg sync.WaitGroup

		for _, route := range routes {
			wg.Add(1)
			go func(prefix, target string) {
				defer wg.Done()
				status := checkService(ctx, target)
				mu.Lock()
				services[prefix] = status
				mu.Unlock()
			}(route.PathPrefix, route.TargetURL)
		}
		wg.Wait()

		overall := "UP"
		for _, s := range services {
			if s != "UP" {
				overall = "DEGRADED"
				break
			}
		}

		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(Response{
			Status:   overall,
			Services: services,
		})
	}
}

func checkService(ctx context.Context, baseURL string) string {
	for _, path := range []string{"/health", "/actuator/health", "/"} {
		req, err := http.NewRequestWithContext(ctx, http.MethodGet, baseURL+path, nil)
		if err != nil {
			continue
		}
		resp, err := http.DefaultClient.Do(req)
		if err != nil {
			continue
		}
		resp.Body.Close()
		// 401/403 means the service is running but requires auth — still UP
		if resp.StatusCode < 500 {
			return "UP"
		}
	}
	return "DOWN"
}
