package rest

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"strconv"
	"strings"

	mongoclient "github.com/smart-balance/ai-agent-service/internal/mongodb"
	"github.com/smart-balance/ai-agent-service/internal/model"
)

type OfferHandler struct {
	mongo *mongoclient.Client
}

func NewOfferHandler(mongo *mongoclient.Client) *OfferHandler {
	return &OfferHandler{mongo: mongo}
}

func (h *OfferHandler) RegisterRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /offers/{clientId}", h.GetLatestOffer)
	mux.HandleFunc("GET /offers/{clientId}/history", h.GetOfferHistory)
	mux.HandleFunc("PUT /offers/{offerId}/accept", h.AcceptOffer)
	mux.HandleFunc("PUT /offers/{offerId}/reject", h.RejectOffer)
}

func (h *OfferHandler) GetLatestOffer(w http.ResponseWriter, r *http.Request) {
	clientID, err := strconv.ParseInt(r.PathValue("clientId"), 10, 64)
	if err != nil {
		writeError(w, http.StatusBadRequest, "invalid clientId")
		return
	}

	offer, err := h.mongo.FindLatestOffer(r.Context(), clientID)
	if err != nil {
		if strings.Contains(err.Error(), "no documents") {
			writeError(w, http.StatusNotFound, "no offers found")
			return
		}
		slog.Error("Failed to find latest offer", "clientId", clientID, "error", err)
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}

	writeJSON(w, http.StatusOK, offer)
}

func (h *OfferHandler) GetOfferHistory(w http.ResponseWriter, r *http.Request) {
	clientID, err := strconv.ParseInt(r.PathValue("clientId"), 10, 64)
	if err != nil {
		writeError(w, http.StatusBadRequest, "invalid clientId")
		return
	}

	offers, err := h.mongo.FindOfferHistory(r.Context(), clientID)
	if err != nil {
		slog.Error("Failed to find offer history", "clientId", clientID, "error", err)
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}

	if offers == nil {
		offers = []model.Offer{}
	}

	writeJSON(w, http.StatusOK, offers)
}

func (h *OfferHandler) AcceptOffer(w http.ResponseWriter, r *http.Request) {
	h.updateStatus(w, r, model.OfferStatusAccepted)
}

func (h *OfferHandler) RejectOffer(w http.ResponseWriter, r *http.Request) {
	h.updateStatus(w, r, model.OfferStatusRejected)
}

func (h *OfferHandler) updateStatus(w http.ResponseWriter, r *http.Request, status model.OfferStatus) {
	offerID := r.PathValue("offerId")
	if offerID == "" {
		writeError(w, http.StatusBadRequest, "missing offerId")
		return
	}

	err := h.mongo.UpdateOfferStatus(r.Context(), offerID, status)
	if err != nil {
		if strings.Contains(err.Error(), "not found") || strings.Contains(err.Error(), "invalid offer id") {
			writeError(w, http.StatusNotFound, err.Error())
			return
		}
		slog.Error("Failed to update offer status", "offerId", offerID, "error", err)
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}

	writeJSON(w, http.StatusOK, map[string]string{"status": string(status)})
}

func writeJSON(w http.ResponseWriter, code int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(code)
	json.NewEncoder(w).Encode(v)
}

func writeError(w http.ResponseWriter, code int, msg string) {
	writeJSON(w, code, map[string]string{"error": msg})
}
