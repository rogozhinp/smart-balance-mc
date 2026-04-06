package mongodb

import (
	"context"
	"fmt"
	"log/slog"

	"github.com/smart-balance/ai-agent-service/internal/model"
	"go.mongodb.org/mongo-driver/v2/bson"
	"go.mongodb.org/mongo-driver/v2/mongo"
	"go.mongodb.org/mongo-driver/v2/mongo/options"
)

type Client struct {
	db        *mongo.Database
	mongoConn *mongo.Client
	scenarios *mongo.Collection
	offers    *mongo.Collection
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
		db:        db,
		mongoConn: client,
		scenarios: db.Collection("scenarios"),
		offers:    db.Collection("offers"),
	}, nil
}

func (c *Client) Disconnect(ctx context.Context) {
	if err := c.mongoConn.Disconnect(ctx); err != nil {
		slog.Error("Failed to disconnect from MongoDB", "error", err)
	}
}

func (c *Client) FindLatestScenarios(ctx context.Context, clientID int64) (*model.ScenarioDocument, error) {
	opts := options.FindOne().SetSort(bson.D{{Key: "calculatedAt", Value: -1}})
	filter := bson.D{{Key: "clientId", Value: clientID}}

	var doc model.ScenarioDocument
	err := c.scenarios.FindOne(ctx, filter, opts).Decode(&doc)
	if err != nil {
		return nil, fmt.Errorf("find scenarios for client %d: %w", clientID, err)
	}

	return &doc, nil
}

func (c *Client) SaveOffer(ctx context.Context, offer *model.Offer) (string, error) {
	result, err := c.offers.InsertOne(ctx, offer)
	if err != nil {
		return "", fmt.Errorf("insert offer: %w", err)
	}

	oid := result.InsertedID.(bson.ObjectID)
	return oid.Hex(), nil
}

func (c *Client) FindLatestOffer(ctx context.Context, clientID int64) (*model.Offer, error) {
	opts := options.FindOne().SetSort(bson.D{{Key: "createdAt", Value: -1}})
	filter := bson.D{{Key: "clientId", Value: clientID}}

	var offer model.Offer
	err := c.offers.FindOne(ctx, filter, opts).Decode(&offer)
	if err != nil {
		return nil, fmt.Errorf("find latest offer for client %d: %w", clientID, err)
	}
	return &offer, nil
}

func (c *Client) FindOfferHistory(ctx context.Context, clientID int64) ([]model.Offer, error) {
	opts := options.Find().SetSort(bson.D{{Key: "createdAt", Value: -1}})
	filter := bson.D{{Key: "clientId", Value: clientID}}

	cursor, err := c.offers.Find(ctx, filter, opts)
	if err != nil {
		return nil, fmt.Errorf("find offer history for client %d: %w", clientID, err)
	}
	defer cursor.Close(ctx)

	var offers []model.Offer
	if err := cursor.All(ctx, &offers); err != nil {
		return nil, fmt.Errorf("decode offer history: %w", err)
	}
	return offers, nil
}

func (c *Client) UpdateOfferStatus(ctx context.Context, offerID string, status model.OfferStatus) error {
	oid, err := bson.ObjectIDFromHex(offerID)
	if err != nil {
		return fmt.Errorf("invalid offer id %s: %w", offerID, err)
	}

	filter := bson.D{{Key: "_id", Value: oid}}
	update := bson.D{{Key: "$set", Value: bson.D{{Key: "status", Value: status}}}}

	result, err := c.offers.UpdateOne(ctx, filter, update)
	if err != nil {
		return fmt.Errorf("update offer %s: %w", offerID, err)
	}
	if result.MatchedCount == 0 {
		return fmt.Errorf("offer %s not found", offerID)
	}
	return nil
}
