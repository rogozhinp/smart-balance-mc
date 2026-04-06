package ratelimit

import (
	"net/http"
	"net/http/httptest"
	"testing"
	"time"
)

func TestAllowWithinLimit(t *testing.T) {
	l := New(100)
	for i := range 100 {
		if !l.Allow("1.2.3.4") {
			t.Fatalf("request %d should be allowed", i+1)
		}
	}
}

func TestDenyOverLimit(t *testing.T) {
	l := New(100)
	for range 100 {
		l.Allow("1.2.3.4")
	}
	if l.Allow("1.2.3.4") {
		t.Error("request 101 should be denied")
	}
}

func TestTokenRefill(t *testing.T) {
	l := New(60) // 1 per second
	currentTime := time.Now()
	l.now = func() time.Time { return currentTime }

	// Exhaust all tokens
	for range 60 {
		l.Allow("1.2.3.4")
	}
	if l.Allow("1.2.3.4") {
		t.Fatal("should be denied after exhausting tokens")
	}

	// Advance time by 2 seconds -> 2 new tokens
	currentTime = currentTime.Add(2 * time.Second)

	if !l.Allow("1.2.3.4") {
		t.Error("should be allowed after refill")
	}
	if !l.Allow("1.2.3.4") {
		t.Error("second request should also be allowed after 2s refill")
	}
	if l.Allow("1.2.3.4") {
		t.Error("third request should be denied (only 2 tokens refilled)")
	}
}

func TestPerIPIsolation(t *testing.T) {
	l := New(1)
	if !l.Allow("1.1.1.1") {
		t.Error("first IP first request should be allowed")
	}
	if l.Allow("1.1.1.1") {
		t.Error("first IP second request should be denied")
	}
	if !l.Allow("2.2.2.2") {
		t.Error("second IP should have its own bucket")
	}
}

func TestMiddleware429(t *testing.T) {
	l := New(1)
	handler := l.Middleware(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusOK)
	}))

	// First request OK
	req := httptest.NewRequest(http.MethodGet, "/", nil)
	req.RemoteAddr = "10.0.0.1:1234"
	rr := httptest.NewRecorder()
	handler.ServeHTTP(rr, req)
	if rr.Code != http.StatusOK {
		t.Fatalf("expected 200, got %d", rr.Code)
	}

	// Second request should be rate limited
	rr = httptest.NewRecorder()
	handler.ServeHTTP(rr, req)
	if rr.Code != http.StatusTooManyRequests {
		t.Fatalf("expected 429, got %d", rr.Code)
	}
	if rr.Header().Get("Retry-After") != "60" {
		t.Error("expected Retry-After header")
	}
}
