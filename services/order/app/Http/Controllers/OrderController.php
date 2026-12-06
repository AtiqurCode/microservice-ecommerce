<?php

namespace App\Http\Controllers;

use App\Models\Cart;
use App\Models\Order;
use App\Services\InventoryClient;
use App\Services\OrderEventPublisher;
use App\Services\PaymentClient;
use App\Services\ProductClient;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Throwable;

class OrderController extends Controller
{
    public function index(Request $request): JsonResponse
    {
        $orders = Order::query()
            ->with('items')
            ->where('user_id', $this->userId($request))
            ->latest()
            ->get();

        return response()->json($orders);
    }

    public function show(Request $request, Order $order, PaymentClient $payments): JsonResponse
    {
        abort_unless($order->user_id === $this->userId($request), 404);

        $payload = $order->load('items')->toArray();
        $payment = $payments->findByOrder((int) $order->id);
        if ($payment) {
            $payload['payment'] = [
                'status' => $payment['status'] ?? null,
                'checkoutUrl' => $payment['checkoutUrl'] ?? null,
            ];
        }

        return response()->json($payload);
    }

    public function store(
        Request $request,
        ProductClient $products,
        PaymentClient $payments,
        OrderEventPublisher $publisher,
    ): JsonResponse {
        $userId = $this->userId($request);
        $user = $request->attributes->get('auth_user');

        // Reuse an open checkout only if Stripe still has a live session URL.
        $open = Order::query()
            ->with('items')
            ->where('user_id', $userId)
            ->whereIn('status', ['awaiting_payment', 'stock_reserved'])
            ->latest()
            ->first();

        if ($open && $open->items->isNotEmpty()) {
            try {
                $payment = $payments->createCheckoutSession(
                    (int) $open->id,
                    (float) $open->total,
                    $open->customer_email,
                    $open->customer_name,
                    $open->items->map(fn ($item): array => [
                        'name' => (string) $item->name,
                        'quantity' => (int) $item->quantity,
                        'unit_amount_cents' => (int) round(((float) $item->price) * 100),
                    ])->all(),
                );

                // Payment already captured (missed webhook) — sync order, then continue
                // so the current cart can start a brand-new checkout.
                if (($payment['status'] ?? null) === 'paid') {
                    $this->markConfirmed($open, $publisher);
                } elseif (! empty($payment['checkoutUrl'])) {
                    return response()->json([
                        ...$open->fresh('items')->toArray(),
                        'checkout_url' => $payment['checkoutUrl'],
                        'payment' => [
                            'status' => $payment['status'] ?? 'pending',
                            'checkoutUrl' => $payment['checkoutUrl'],
                        ],
                    ]);
                }
            } catch (Throwable) {
                // Fall through and create a fresh order if the old session is dead.
            }
        }

        $cart = Cart::query()
            ->with('items')
            ->where('user_id', $userId)
            ->first();

        if (! $cart || $cart->items->isEmpty()) {
            return response()->json(['message' => 'Cart is empty'], 422);
        }

        $lines = [];
        $total = 0.0;

        foreach ($cart->items as $item) {
            $product = $products->find((int) $item->product_id);
            $price = (float) $product['price'];
            $lines[] = [
                'product_id' => (int) $product['id'],
                'name' => $product['name'],
                'price' => $price,
                'quantity' => $item->quantity,
                'image_url' => $product['imageUrl'] ?? null,
            ];
            $total += $price * $item->quantity;
        }

        $order = Order::query()->create([
            'user_id' => $userId,
            'status' => 'awaiting_payment',
            'total' => round($total, 2),
            'customer_email' => $user['email'] ?? null,
            'customer_name' => $user['name'] ?? null,
        ]);
        $order->items()->createMany($lines);

        // Keep cart items until PaymentCompleted — cancel/fail must not leave an empty bag.
        try {
            $payment = $payments->createCheckoutSession(
                (int) $order->id,
                (float) $order->total,
                $order->customer_email,
                $order->customer_name,
                $order->items()->get()->map(fn ($item): array => [
                    'name' => (string) $item->name,
                    'quantity' => (int) $item->quantity,
                    'unit_amount_cents' => (int) round(((float) $item->price) * 100),
                ])->all(),
            );
        } catch (Throwable $exception) {
            $order->update(['status' => 'payment_failed']);

            return response()->json([
                'message' => $exception->getMessage() ?: 'Could not start payment',
                'order' => $order->fresh('items'),
            ], 502);
        }

        if (($payment['status'] ?? null) === 'paid') {
            $this->markConfirmed($order, $publisher);

            return response()->json($order->fresh('items'));
        }

        if (empty($payment['checkoutUrl'])) {
            $order->update(['status' => 'payment_failed']);

            return response()->json([
                'message' => 'Payment service did not return a checkout URL',
                'order' => $order->fresh('items'),
            ], 502);
        }

        // Hold stock while the shopper pays on Stripe.
        $publisher->created([
            'order_id' => $order->id,
            'user_id' => $user['id'],
            'email' => $user['email'],
            'name' => $user['name'],
            'total' => $order->total,
            'items' => $order->items()->get()->map(fn ($item): array => [
                'product_id' => (int) $item->product_id,
                'name' => $item->name,
                'quantity' => $item->quantity,
                'price' => $item->price,
            ])->all(),
        ]);

        $fresh = $order->fresh('items');

        return response()->json([
            ...$fresh->toArray(),
            'checkout_url' => $payment['checkoutUrl'],
            'payment' => [
                'status' => $payment['status'] ?? 'pending',
                'checkoutUrl' => $payment['checkoutUrl'],
            ],
        ], 201);
    }

    /**
     * Shopper abandoned Stripe Checkout (cancel_url). No webhook fires immediately,
     * so the frontend calls this to fail the order and release held stock.
     */
    public function cancelPayment(
        Request $request,
        Order $order,
        InventoryClient $inventory,
        PaymentClient $payments,
    ): JsonResponse {
        abort_unless($order->user_id === $this->userId($request), 404);

        if (! in_array($order->status, ['awaiting_payment', 'stock_reserved', 'pending'], true)) {
            return response()->json($order->load('items'));
        }

        $order->update(['status' => 'payment_failed']);

        $items = $order->items()->get()->map(fn ($item): array => [
            'product_id' => (int) $item->product_id,
            'quantity' => (int) $item->quantity,
        ])->all();

        try {
            $inventory->release((int) $order->id, $items);
        } catch (Throwable $exception) {
            report($exception);
        }

        try {
            $payments->markFailed((int) $order->id, 'checkout_cancelled');
        } catch (Throwable $exception) {
            report($exception);
        }

        return response()->json($order->fresh('items'));
    }

    private function markConfirmed(Order $order, OrderEventPublisher $publisher): void
    {
        if ($order->status === 'confirmed') {
            return;
        }

        $order->update(['status' => 'confirmed']);
        Cart::query()->where('user_id', $order->user_id)->each(function (Cart $cart): void {
            $cart->items()->delete();
        });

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

    private function userId(Request $request): int
    {
        return (int) $request->attributes->get('auth_user')['id'];
    }
}
