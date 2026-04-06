package rabbitmq

import (
	"context"
	"fmt"
	"log/slog"

	amqp "github.com/rabbitmq/amqp091-go"
)

const (
	ExchangeName = "notification.fanout"
	ExchangeType = "topic"
)

var queues = []struct {
	Name       string
	RoutingKey string
}{
	{"email.queue", "notification.email"},
	{"push.queue", "notification.push"},
	{"sms.queue", "notification.sms"},
}

type Client struct {
	conn    *amqp.Connection
	channel *amqp.Channel
}

func Connect(uri string) (*Client, error) {
	conn, err := amqp.Dial(uri)
	if err != nil {
		return nil, fmt.Errorf("rabbitmq dial: %w", err)
	}

	ch, err := conn.Channel()
	if err != nil {
		conn.Close()
		return nil, fmt.Errorf("rabbitmq channel: %w", err)
	}

	err = ch.ExchangeDeclare(ExchangeName, ExchangeType, true, false, false, false, nil)
	if err != nil {
		ch.Close()
		conn.Close()
		return nil, fmt.Errorf("declare exchange: %w", err)
	}

	for _, q := range queues {
		_, err := ch.QueueDeclare(q.Name, true, false, false, false, nil)
		if err != nil {
			ch.Close()
			conn.Close()
			return nil, fmt.Errorf("declare queue %s: %w", q.Name, err)
		}

		err = ch.QueueBind(q.Name, q.RoutingKey, ExchangeName, false, nil)
		if err != nil {
			ch.Close()
			conn.Close()
			return nil, fmt.Errorf("bind queue %s: %w", q.Name, err)
		}
	}

	slog.Info("Connected to RabbitMQ", "exchange", ExchangeName)
	return &Client{conn: conn, channel: ch}, nil
}

func (c *Client) Publish(ctx context.Context, routingKey string, body []byte) error {
	return c.channel.PublishWithContext(ctx, ExchangeName, routingKey, false, false,
		amqp.Publishing{
			ContentType: "application/json",
			Body:        body,
		},
	)
}

func (c *Client) Conn() *amqp.Connection {
	return c.conn
}

func (c *Client) Close() {
	if c.channel != nil {
		c.channel.Close()
	}
	if c.conn != nil {
		c.conn.Close()
	}
}

func RoutingKeyForChannel(channel string) string {
	switch channel {
	case "EMAIL":
		return "notification.email"
	case "SMS":
		return "notification.sms"
	default:
		return "notification.push"
	}
}
