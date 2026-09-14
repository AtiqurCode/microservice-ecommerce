<?php

namespace App\Console\Commands;

use App\Models\Order;
use App\Services\OrderEventPublisher;
use Illuminate\Console\Command;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use Throwable;

class ConsumeStockEvents extends Command
{
    protected $signature = 'orders:consume-stock-events';

    protected $description = 'Apply StockReserved / StockReservationFailed to orders';

    public function handle(OrderEventPublisher $publisher): int
    {
        while (true) {
            try {
                $this->listen($publisher);
            } catch (Throwable $exception) {
                $this->error($exception->getMessage());
                sleep(3);
            }
        }
    }

    private function listen(OrderEventPublisher $publisher): void
    {
        $connection = new AMQPStreamConnection(
            (string) config('services.rabbitmq.host'),
            (int) config('services.rabbitmq.port'),
            (string) config('services.rabbitmq.user'),
            (string) config('services.rabbitmq.password'),
        );
        $channel = $connection->channel();
        $channel->exchange_declare('inventory.events', 'topic', false, true, false);
        $channel->queue_declare('order.stock-reserved', false, true, false, false);
        $channel->queue_declare('order.stock-failed', false, true, false, false);
        $channel->queue_bind('order.stock-reserved', 'inventory.events', 'stock.reserved');
        $channel->queue_bind('order.stock-failed', 'inventory.events', 'stock.reservation.failed');

        $channel->basic_qos(null, 1, null);
        $channel->basic_consume('order.stock-reserved', '', false, false, false, false, function (AMQPMessage $message) use ($publisher): void {
            $this->onReserved($message, $publisher);
        });
        $channel->basic_consume('order.stock-failed', '', false, false, false, false, function (AMQPMessage $message): void {
            $this->onFailed($message);
        });

        while ($channel->is_consuming()) {
            $channel->wait();
        }
    }

    private function onReserved(AMQPMessage $message, OrderEventPublisher $publisher): void
    {
        try {
            $order = $this->orderFrom($message);
            if ($order && in_array($order->status, ['pending', 'stock_reserved'], true)) {
                $order->update(['status' => 'stock_reserved']);
                $order->update(['status' => 'confirmed']);
                $fresh = $order->fresh('items');
                $publisher->confirmed([
                    'order_id' => $fresh->id,
                    'user_id' => $fresh->user_id,
                    'email' => $fresh->customer_email,
                    'name' => $fresh->customer_name,
                    'total' => $fresh->total,
                    'items' => $fresh->items->map(fn ($item): array => [
                        'name' => $item->name,
                        'quantity' => $item->quantity,
                        'price' => $item->price,
                    ])->all(),
                ]);
            }
            $message->ack();
        } catch (Throwable $exception) {
            $this->error($exception->getMessage());
            $message->nack(false, false);
        }
    }

    private function onFailed(AMQPMessage $message): void
    {
        try {
            $order = $this->orderFrom($message);
            if ($order && $order->status === 'pending') {
                $order->update(['status' => 'stock_failed']);
            }
            $message->ack();
        } catch (Throwable $exception) {
            $this->error($exception->getMessage());
            $message->nack(false, false);
        }
    }

    private function orderFrom(AMQPMessage $message): ?Order
    {
        $event = json_decode($message->getBody(), true, 512, JSON_THROW_ON_ERROR);
        $orderId = (int) data_get($event, 'data.order_id');

        return $orderId > 0 ? Order::query()->find($orderId) : null;
    }
}
