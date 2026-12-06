<?php

namespace App\Console\Commands;

use App\Models\Cart;
use App\Models\Order;
use App\Services\InventoryClient;
use App\Services\OrderEventPublisher;
use Illuminate\Console\Command;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use Throwable;

class ConsumePaymentEvents extends Command
{
    protected $signature = 'orders:consume-payment-events';

    protected $description = 'Confirm or cancel orders from PaymentCompleted / PaymentFailed';

    public function handle(OrderEventPublisher $publisher, InventoryClient $inventory): int
    {
        while (true) {
            try {
                $this->listen($publisher, $inventory);
            } catch (Throwable $exception) {
                $this->error($exception->getMessage());
                sleep(3);
            }
        }
    }

    private function listen(OrderEventPublisher $publisher, InventoryClient $inventory): void
    {
        $connection = new AMQPStreamConnection(
            (string) config('services.rabbitmq.host'),
            (int) config('services.rabbitmq.port'),
            (string) config('services.rabbitmq.user'),
            (string) config('services.rabbitmq.password'),
        );
        $channel = $connection->channel();
        $channel->exchange_declare('payment.events', 'topic', false, true, false);
        $channel->queue_declare('order.payment-completed', false, true, false, false);
        $channel->queue_declare('order.payment-failed', false, true, false, false);
        $channel->queue_bind('order.payment-completed', 'payment.events', 'payment.completed');
        $channel->queue_bind('order.payment-failed', 'payment.events', 'payment.failed');

        $channel->basic_qos(null, 1, null);
        $channel->basic_consume('order.payment-completed', '', false, false, false, false, function (AMQPMessage $message) use ($publisher): void {
            $this->onPaid($message, $publisher);
        });
        $channel->basic_consume('order.payment-failed', '', false, false, false, false, function (AMQPMessage $message) use ($inventory): void {
            $this->onFailed($message, $inventory);
        });

        while ($channel->is_consuming()) {
            $channel->wait();
        }
    }

    private function onPaid(AMQPMessage $message, OrderEventPublisher $publisher): void
    {
        try {
            $order = $this->orderFrom($message);
            if ($order && in_array($order->status, ['awaiting_payment', 'stock_reserved', 'pending', 'paid'], true)) {
                $order->update(['status' => 'confirmed']);
                $this->clearCart((int) $order->user_id);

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

    private function onFailed(AMQPMessage $message, InventoryClient $inventory): void
    {
        try {
            $order = $this->orderFrom($message);
            if ($order && in_array($order->status, ['awaiting_payment', 'stock_reserved', 'pending'], true)) {
                $order->update(['status' => 'payment_failed']);
                // Cart is intentionally left alone so the shopper can try again.
                $items = $order->items()->get()->map(fn ($item): array => [
                    'product_id' => (int) $item->product_id,
                    'quantity' => (int) $item->quantity,
                ])->all();
                try {
                    $inventory->release((int) $order->id, $items);
                } catch (Throwable $releaseError) {
                    $this->error('Stock release failed: '.$releaseError->getMessage());
                }
            }
            $message->ack();
        } catch (Throwable $exception) {
            $this->error($exception->getMessage());
            $message->nack(false, false);
        }
    }

    private function clearCart(int $userId): void
    {
        $cart = Cart::query()->where('user_id', $userId)->first();
        if ($cart) {
            $cart->items()->delete();
        }
    }

    private function orderFrom(AMQPMessage $message): ?Order
    {
        $event = json_decode($message->getBody(), true, 512, JSON_THROW_ON_ERROR);
        $orderId = (int) data_get($event, 'data.order_id');

        return $orderId > 0 ? Order::query()->find($orderId) : null;
    }
}
