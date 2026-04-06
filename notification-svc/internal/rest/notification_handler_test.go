package rest_test

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/smart-balance/notification-svc/internal/model"
	mongoclient "github.com/smart-balance/notification-svc/internal/mongodb"
	"github.com/smart-balance/notification-svc/internal/rest"
	mongomodule "github.com/testcontainers/testcontainers-go/modules/mongodb"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

func setupTest(t *testing.T) (*http.ServeMux, string) {
	t.Helper()
	ctx := context.Background()

	mongoC, err := mongomodule.Run(ctx, "mongo:7.0")
	if err != nil {
		t.Fatalf("Failed to start MongoDB: %v", err)
	}
	t.Cleanup(func() { _ = mongoC.Terminate(ctx) })

	mongoURI, err := mongoC.ConnectionString(ctx)
	if err != nil {
		t.Fatalf("Failed to get MongoDB URI: %v", err)
	}

	mc, err := mongoclient.Connect(ctx, mongoURI, "smart_balance")
	if err != nil {
		t.Fatalf("Failed to connect MongoDB: %v", err)
	}
	t.Cleanup(func() { mc.Disconnect(ctx) })

	mux := http.NewServeMux()
	handler := rest.NewNotificationHandler(mc)
	handler.RegisterRoutes(mux)

	return mux, mongoURI
}

func seedNotifications(t *testing.T, uri string) {
	t.Helper()
	ctx := context.Background()
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		t.Fatalf("Failed to connect for seeding: %v", err)
	}
	defer func() { _ = client.Disconnect(ctx) }()

	now := time.Now()
	coll := client.Database("smart_balance").Collection("notifications")
	_, err = coll.InsertMany(ctx, []any{
		bson.M{
			"clientId": int64(100), "channel": "EMAIL",
			"message": "Offer for client 100", "status": "SENT",
			"sentAt": now,
		},
		bson.M{
			"clientId": int64(100), "channel": "PUSH",
			"message": "Offer for client 100", "status": "SENT",
			"sentAt": now.Add(-time.Hour),
		},
		bson.M{
			"clientId": int64(100), "channel": "SMS",
			"message": "Offer for client 100", "status": "SENT",
			"sentAt": now.Add(-24 * time.Hour),
		},
		bson.M{
			"clientId": int64(200), "channel": "EMAIL",
			"message": "Offer for client 200", "status": "SENT",
			"sentAt": now,
		},
	})
	if err != nil {
		t.Fatalf("Failed to seed notifications: %v", err)
	}
}

func TestGetNotifications(t *testing.T) {
	mux, mongoURI := setupTest(t)
	seedNotifications(t, mongoURI)

	req := httptest.NewRequest("GET", "/notifications/100", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d: %s", w.Code, w.Body.String())
	}

	var notifications []model.Notification
	json.NewDecoder(w.Body).Decode(&notifications)

	if len(notifications) != 3 {
		t.Fatalf("Expected 3 notifications for client 100, got %d", len(notifications))
	}
}

func TestGetNotifications_FilterByChannel(t *testing.T) {
	mux, mongoURI := setupTest(t)
	seedNotifications(t, mongoURI)

	req := httptest.NewRequest("GET", "/notifications/100?channel=EMAIL", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d", w.Code)
	}

	var notifications []model.Notification
	json.NewDecoder(w.Body).Decode(&notifications)

	if len(notifications) != 1 {
		t.Fatalf("Expected 1 EMAIL notification, got %d", len(notifications))
	}
	if notifications[0].Channel != "EMAIL" {
		t.Errorf("Expected EMAIL, got %s", notifications[0].Channel)
	}
}

func TestGetNotifications_FilterByDate(t *testing.T) {
	mux, mongoURI := setupTest(t)
	seedNotifications(t, mongoURI)

	from := time.Now().Add(-2 * time.Hour).UTC().Format(time.RFC3339)
	to := time.Now().Add(time.Hour).UTC().Format(time.RFC3339)

	req := httptest.NewRequest("GET", "/notifications/100?from="+from+"&to="+to, nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d", w.Code)
	}

	var notifications []model.Notification
	json.NewDecoder(w.Body).Decode(&notifications)

	// Should get EMAIL (now) and PUSH (now - 1h), but not SMS (now - 24h)
	if len(notifications) != 2 {
		t.Fatalf("Expected 2 notifications in date range, got %d", len(notifications))
	}
}

func TestGetNotifications_Empty(t *testing.T) {
	mux, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/notifications/999", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d", w.Code)
	}

	var notifications []model.Notification
	json.NewDecoder(w.Body).Decode(&notifications)

	if len(notifications) != 0 {
		t.Errorf("Expected empty list, got %d", len(notifications))
	}
}

func TestGetNotifications_InvalidClientId(t *testing.T) {
	mux, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/notifications/abc", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusBadRequest {
		t.Errorf("Expected 400, got %d", w.Code)
	}
}

func TestGetNotifications_InvalidDateFormat(t *testing.T) {
	mux, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/notifications/100?from=bad-date", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusBadRequest {
		t.Errorf("Expected 400, got %d", w.Code)
	}
}
