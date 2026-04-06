package rest_test

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/smart-balance/ai-agent-service/internal/model"
	mongoclient "github.com/smart-balance/ai-agent-service/internal/mongodb"
	"github.com/smart-balance/ai-agent-service/internal/rest"
	mongomodule "github.com/testcontainers/testcontainers-go/modules/mongodb"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

func setupTest(t *testing.T) (*http.ServeMux, *mongoclient.Client, string) {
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
	handler := rest.NewOfferHandler(mc)
	handler.RegisterRoutes(mux)

	return mux, mc, mongoURI
}

func seedOffers(t *testing.T, uri string) string {
	t.Helper()
	ctx := context.Background()
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		t.Fatalf("Failed to connect for seeding: %v", err)
	}
	defer func() { _ = client.Disconnect(ctx) }()

	oid := bson.NewObjectID()
	coll := client.Database("smart_balance").Collection("offers")
	_, err = coll.InsertMany(ctx, []any{
		bson.M{
			"_id": oid, "clientId": int64(100), "scenarioType": "DEPOSIT_OPT",
			"score": 320.6, "message": "Client 100, Test deposit",
			"status": "CREATED", "createdAt": time.Now(),
			"scenario": bson.M{
				"type": "DEPOSIT_OPT", "description": "Test deposit",
				"projectedGain": 800.0, "riskLevel": "LOW", "timeframe": "12_MONTHS",
				"steps": bson.A{},
			},
		},
		bson.M{
			"clientId": int64(100), "scenarioType": "CASHBACK",
			"score": 60.33, "message": "Client 100, Test cashback",
			"status": "CREATED", "createdAt": time.Now().Add(-time.Hour),
			"scenario": bson.M{
				"type": "CASHBACK", "description": "Test cashback",
				"projectedGain": 150.0, "riskLevel": "MEDIUM", "timeframe": "3_MONTHS",
				"steps": bson.A{},
			},
		},
	})
	if err != nil {
		t.Fatalf("Failed to seed offers: %v", err)
	}

	return oid.Hex()
}

func TestGetLatestOffer(t *testing.T) {
	mux, _, mongoURI := setupTest(t)
	seedOffers(t, mongoURI)

	req := httptest.NewRequest("GET", "/offers/100", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d: %s", w.Code, w.Body.String())
	}

	var offer model.Offer
	json.NewDecoder(w.Body).Decode(&offer)

	if offer.ClientID != 100 {
		t.Errorf("Expected clientId 100, got %d", offer.ClientID)
	}
	if offer.ScenarioType != "DEPOSIT_OPT" {
		t.Errorf("Expected DEPOSIT_OPT (latest), got %s", offer.ScenarioType)
	}
}

func TestGetLatestOffer_NotFound(t *testing.T) {
	mux, _, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/offers/999", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusNotFound {
		t.Errorf("Expected 404, got %d", w.Code)
	}
}

func TestGetOfferHistory(t *testing.T) {
	mux, _, mongoURI := setupTest(t)
	seedOffers(t, mongoURI)

	req := httptest.NewRequest("GET", "/offers/100/history", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d: %s", w.Code, w.Body.String())
	}

	var offers []model.Offer
	json.NewDecoder(w.Body).Decode(&offers)

	if len(offers) != 2 {
		t.Fatalf("Expected 2 offers, got %d", len(offers))
	}
	if offers[0].ScenarioType != "DEPOSIT_OPT" {
		t.Errorf("Expected first offer DEPOSIT_OPT (newest), got %s", offers[0].ScenarioType)
	}
}

func TestGetOfferHistory_Empty(t *testing.T) {
	mux, _, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/offers/999/history", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d", w.Code)
	}

	var offers []model.Offer
	json.NewDecoder(w.Body).Decode(&offers)

	if len(offers) != 0 {
		t.Errorf("Expected empty list, got %d", len(offers))
	}
}

func TestAcceptOffer(t *testing.T) {
	mux, _, mongoURI := setupTest(t)
	offerID := seedOffers(t, mongoURI)

	req := httptest.NewRequest("PUT", "/offers/"+offerID+"/accept", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d: %s", w.Code, w.Body.String())
	}

	var resp map[string]string
	json.NewDecoder(w.Body).Decode(&resp)

	if resp["status"] != "ACCEPTED" {
		t.Errorf("Expected ACCEPTED, got %s", resp["status"])
	}
}

func TestRejectOffer(t *testing.T) {
	mux, _, mongoURI := setupTest(t)
	offerID := seedOffers(t, mongoURI)

	req := httptest.NewRequest("PUT", "/offers/"+offerID+"/reject", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("Expected 200, got %d: %s", w.Code, w.Body.String())
	}

	var resp map[string]string
	json.NewDecoder(w.Body).Decode(&resp)

	if resp["status"] != "REJECTED" {
		t.Errorf("Expected REJECTED, got %s", resp["status"])
	}
}

func TestAcceptOffer_NotFound(t *testing.T) {
	mux, _, _ := setupTest(t)

	req := httptest.NewRequest("PUT", "/offers/aaaaaaaaaaaaaaaaaaaaaaaa/accept", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusNotFound {
		t.Errorf("Expected 404, got %d", w.Code)
	}
}

func TestGetLatestOffer_InvalidClientId(t *testing.T) {
	mux, _, _ := setupTest(t)

	req := httptest.NewRequest("GET", "/offers/abc", nil)
	w := httptest.NewRecorder()
	mux.ServeHTTP(w, req)

	if w.Code != http.StatusBadRequest {
		t.Errorf("Expected 400, got %d", w.Code)
	}
}
