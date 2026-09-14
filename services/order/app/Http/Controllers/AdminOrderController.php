<?php

namespace App\Http\Controllers;

use App\Models\Order;
use App\Services\InventoryClient;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class AdminOrderController extends Controller
{
    public function index(Request $request): JsonResponse
    {
        $orders = Order::query()->with('items')->latest();

        if ($status = $request->query('status')) {
            $orders->where('status', $status);
        }

        if ($q = trim((string) $request->query('q', ''))) {
            $orders->where(function ($query) use ($q): void {
                if (ctype_digit($q)) {
                    $query->orWhere('id', (int) $q);
                }
                $query->orWhere('customer_email', 'ilike', '%'.$q.'%')
                    ->orWhere('customer_name', 'ilike', '%'.$q.'%')
                    ->orWhereHas('items', fn ($items) => $items->where('name', 'ilike', '%'.$q.'%'));
            });
        }

        return response()->json($orders->get());
    }

    public function show(Order $order): JsonResponse
    {
        return response()->json($order->load('items'));
    }

    public function update(Request $request, Order $order, InventoryClient $inventory): JsonResponse
    {
        $status = $request->validate([
            'status' => ['required', 'in:pending,stock_reserved,stock_failed,confirmed,shipped,delivered,cancelled'],
        ])['status'];

        $previous = $order->status;
        $restockFrom = ['stock_reserved', 'confirmed', 'shipped', 'delivered'];

        if ($status === 'cancelled' && $previous !== 'cancelled' && in_array($previous, $restockFrom, true)) {
            $inventory->release((int) $order->id, $order->items()->get()->map(fn ($item): array => [
                'product_id' => (int) $item->product_id,
                'quantity' => (int) $item->quantity,
            ])->all());
        }

        $order->update(['status' => $status]);

        return response()->json($order->fresh('items'));
    }
}
