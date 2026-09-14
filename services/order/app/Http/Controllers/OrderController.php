<?php

namespace App\Http\Controllers;

use App\Models\Cart;
use App\Models\Order;
use App\Services\OrderEventPublisher;
use App\Services\ProductClient;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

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

    public function show(Request $request, Order $order): JsonResponse
    {
        abort_unless($order->user_id === $this->userId($request), 404);

        return response()->json($order->load('items'));
    }

    public function store(
        Request $request,
        ProductClient $products,
        OrderEventPublisher $publisher,
    ): JsonResponse {
        $cart = Cart::query()
            ->with('items')
            ->where('user_id', $this->userId($request))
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

        $user = $request->attributes->get('auth_user');

        $order = Order::query()->create([
            'user_id' => $this->userId($request),
            'status' => 'pending',
            'total' => round($total, 2),
            'customer_email' => $user['email'] ?? null,
            'customer_name' => $user['name'] ?? null,
        ]);
        $order->items()->createMany($lines);
        $cart->items()->delete();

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

        return response()->json($order->fresh('items'), 201);
    }

    private function userId(Request $request): int
    {
        return (int) $request->attributes->get('auth_user')['id'];
    }
}
