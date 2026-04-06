package rest

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"strconv"
	"time"

	"github.com/smart-balance/notification-svc/internal/model"
	mongoclient "github.com/smart-balance/notification-svc/internal/mongodb"
)

type NotificationHandler struct {
	mongo *mongoclient.Client
}

func NewNotificationHandler(mongo *mongoclient.Client) *NotificationHandler {
	return &NotificationHandler{mongo: mongo}
}

func (h *NotificationHandler) RegisterRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /notifications/{clientId}", h.GetNotifications)
}

func (h *NotificationHandler) GetNotifications(w http.ResponseWriter, r *http.Request) {
	clientID, err := strconv.ParseInt(r.PathValue("clientId"), 10, 64)
	if err != nil {
		writeError(w, http.StatusBadRequest, "invalid clientId")
		return
	}

	channel := r.URL.Query().Get("channel")
	var from, to time.Time

	if v := r.URL.Query().Get("from"); v != "" {
		from, err = time.Parse(time.RFC3339, v)
		if err != nil {
			writeError(w, http.StatusBadRequest, "invalid 'from' date, use RFC3339 format")
			return
		}
	}

	if v := r.URL.Query().Get("to"); v != "" {
		to, err = time.Parse(time.RFC3339, v)
		if err != nil {
			writeError(w, http.StatusBadRequest, "invalid 'to' date, use RFC3339 format")
			return
		}
	}

	notifications, err := h.mongo.FindNotifications(r.Context(), clientID, channel, from, to)
	if err != nil {
		slog.Error("Failed to find notifications", "clientId", clientID, "error", err)
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}

	if notifications == nil {
		notifications = []model.Notification{}
	}

	writeJSON(w, http.StatusOK, notifications)
}

func writeJSON(w http.ResponseWriter, code int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(code)
	json.NewEncoder(w).Encode(v)
}

func writeError(w http.ResponseWriter, code int, msg string) {
	writeJSON(w, code, map[string]string{"error": msg})
}
