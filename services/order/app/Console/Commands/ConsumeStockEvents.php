<?php

namespace App\Console\Commands;

use App\Models\Order;
use Illuminate\Console\Command;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use Throwable;

class ConsumeStockEvents extends Command
{
    protected $signature = 'orders:consume-stock-events';

    protected $description = 'Apply StockReserved / StockReservationFailed to orders';

    public function handle(): int
    {
        while (true) {
            try {
                $this->listen();
            } catch (Throwable $exception) {
                $this->error($exception->getMessage());
                sleep(3);
            }
        }
    }

    private function listen(): void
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
        $channel->basic_consume('order.stock-reserved', '', false, false, false, false, function (AMQPMessage $message): void {
            $this->onReserved($message);
        });
        $channel->basic_consume('order.stock-failed', '', false, false, false, false, function (AMQPMessage $message): void {
            $this->onFailed($message);
        });

        while ($channel->is_consuming()) {
            $channel->wait();
        }
    }

    private function onReserved(AMQPMessage $message): void
    {
        try {
            $order = $this->orderFrom($message);
            // Stock is held while the shopper finishes Stripe Checkout.
            // Confirmation waits for PaymentCompleted.
            if ($order && in_array($order->status, ['awaiting_payment', 'pending', 'stock_reserved'], true)) {
                if ($order->status !== 'awaiting_payment') {
                    $order->update(['status' => 'stock_reserved']);
                }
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
            if ($order && in_array($order->status, ['awaiting_payment', 'pending', 'stock_reserved'], true)) {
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
