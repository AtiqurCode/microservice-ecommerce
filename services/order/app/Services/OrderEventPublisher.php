<?php

namespace App\Services;

use Illuminate\Support\Facades\Log;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use Throwable;

class OrderEventPublisher
{
    /**
     * @param  array<string, mixed>  $data
     */
    public function created(array $data): void
    {
        $this->publish('order.events', 'order.created', 'OrderCreated', $data, [
            ['queue' => 'inventory.order-created', 'key' => 'order.created'],
        ]);
    }

    /**
     * @param  array<string, mixed>  $data
     */
    public function confirmed(array $data): void
    {
        $this->publish('order.events', 'order.confirmed', 'OrderConfirmed', $data, [
            ['queue' => 'notification.order-confirmed', 'key' => 'order.confirmed'],
        ]);
    }

    /**
     * @param  array<string, mixed>  $data
     * @param  list<array{queue: string, key: string}>  $bindings
     */
    private function publish(string $exchange, string $routingKey, string $eventType, array $data, array $bindings): void
    {
        try {
            $connection = new AMQPStreamConnection(
                (string) config('services.rabbitmq.host'),
                (int) config('services.rabbitmq.port'),
                (string) config('services.rabbitmq.user'),
                (string) config('services.rabbitmq.password'),
            );
            $channel = $connection->channel();
            $channel->exchange_declare($exchange, 'topic', false, true, false);
            foreach ($bindings as $binding) {
                $channel->queue_declare($binding['queue'], false, true, false, false);
                $channel->queue_bind($binding['queue'], $exchange, $binding['key']);
            }

            $payload = [
                'event_id' => (string) str()->uuid(),
                'event_type' => $eventType,
                'occurred_at' => now()->toIso8601String(),
                'source' => 'order-service',
                'version' => 1,
                'data' => $data,
            ];

            $channel->basic_publish(
                new AMQPMessage(
                    json_encode($payload, JSON_THROW_ON_ERROR),
                    ['content_type' => 'application/json', 'delivery_mode' => 2],
                ),
                $exchange,
                $routingKey,
            );

            $channel->close();
            $connection->close();
        } catch (Throwable $exception) {
            Log::error('Failed to publish '.$eventType, ['message' => $exception->getMessage()]);
        }
    }
}
