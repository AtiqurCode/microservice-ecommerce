<?php

namespace App\Services;

use Illuminate\Support\Facades\Log;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use Throwable;

class RabbitPublisher
{
    /**
     * @param  array<string, mixed>  $data
     */
    public function publish(string $exchange, string $routingKey, string $eventType, array $data): void
    {
        $host = (string) config('services.rabbitmq.host');
        if ($host === '') {
            return;
        }

        try {
            $connection = new AMQPStreamConnection(
                $host,
                (int) config('services.rabbitmq.port'),
                (string) config('services.rabbitmq.user'),
                (string) config('services.rabbitmq.password'),
            );
            $channel = $connection->channel();
            $channel->exchange_declare($exchange, 'topic', false, true, false);

            $payload = [
                'event_id' => (string) str()->uuid(),
                'event_type' => $eventType,
                'occurred_at' => now()->toIso8601String(),
                'source' => (string) config('app.name', 'service'),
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
