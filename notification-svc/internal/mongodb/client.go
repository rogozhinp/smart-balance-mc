package mongodb

import (
	"context"
	"fmt"
	"log/slog"
	"time"

	"github.com/smart-balance/notification-svc/internal/model"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

type Client struct {
	db            *mongo.Database
	mongoConn     *mongo.Client
	notifications *mongo.Collection
}

func Connect(ctx context.Context, uri, database string) (*Client, error) {
	client, err := mongo.Connect(options.Client().ApplyURI(uri))
	if err != nil {
		return nil, fmt.Errorf("mongo connect: %w", err)
	}

	if err := client.Ping(ctx, nil); err != nil {
		return nil, fmt.Errorf("mongo ping: %w", err)
	}

	slog.Info("Connected to MongoDB", "database", database)
	db := client.Database(database)

	return &Client{
		db:            db,
		mongoConn:     client,
		notifications: db.Collection("notifications"),
	}, nil
}

func (c *Client) Disconnect(ctx context.Context) {
	if err := c.mongoConn.Disconnect(ctx); err != nil {
		slog.Error("Failed to disconnect from MongoDB", "error", err)
	}
}

func (c *Client) SaveNotification(ctx context.Context, n *model.Notification) error {
	_, err := c.notifications.InsertOne(ctx, n)
	if err != nil {
		return fmt.Errorf("insert notification: %w", err)
	}
	return nil
}

func (c *Client) FindNotifications(ctx context.Context, clientID int64, channel string, from, to time.Time) ([]model.Notification, error) {
	filter := bson.D{{Key: "clientId", Value: clientID}}

	if channel != "" {
		filter = append(filter, bson.E{Key: "channel", Value: channel})
	}

	if !from.IsZero() || !to.IsZero() {
		dateFilter := bson.D{}
		if !from.IsZero() {
			dateFilter = append(dateFilter, bson.E{Key: "$gte", Value: from})
		}
		if !to.IsZero() {
			dateFilter = append(dateFilter, bson.E{Key: "$lte", Value: to})
		}
		filter = append(filter, bson.E{Key: "sentAt", Value: dateFilter})
	}

	opts := options.Find().SetSort(bson.D{{Key: "sentAt", Value: -1}})
	cursor, err := c.notifications.Find(ctx, filter, opts)
	if err != nil {
		return nil, fmt.Errorf("find notifications for client %d: %w", clientID, err)
	}
	defer cursor.Close(ctx)

	var notifications []model.Notification
	if err := cursor.All(ctx, &notifications); err != nil {
		return nil, fmt.Errorf("decode notifications: %w", err)
	}
	return notifications, nil
}
