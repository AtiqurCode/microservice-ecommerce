<?php

namespace App\Http\Controllers;

use App\Http\Requests\CartItemRequest;
use App\Models\Cart;
use App\Models\CartItem;
use App\Services\ProductClient;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class CartController extends Controller
{
    public function show(Request $request, ProductClient $products): JsonResponse
    {
        $cart = $this->cartFor($request);

        return response()->json($this->present($cart, $products));
    }

    public function add(CartItemRequest $request, ProductClient $products): JsonResponse
    {
        $product = $products->find((int) $request->integer('product_id'));
        $cart = $this->cartFor($request);

        $item = $cart->items()->firstOrNew(['product_id' => $product['id']]);
        $item->quantity = $item->exists
            ? $item->quantity + $request->integer('quantity')
            : $request->integer('quantity');
        $item->save();

        $cart->load('items');

        return response()->json($this->present($cart, $products));
    }

    public function update(CartItemRequest $request, ProductClient $products): JsonResponse
    {
        $cart = $this->cartFor($request);
        $item = $cart->items()->where('product_id', $request->integer('product_id'))->firstOrFail();

        if ($request->integer('quantity') < 1) {
            $item->delete();
        } else {
            $item->update(['quantity' => $request->integer('quantity')]);
        }

        $cart->load('items');

        return response()->json($this->present($cart, $products));
    }

    public function remove(Request $request, int $productId, ProductClient $products): JsonResponse
    {
        $cart = $this->cartFor($request);
        $cart->items()->where('product_id', $productId)->delete();
        $cart->load('items');

        return response()->json($this->present($cart, $products));
    }

    private function cartFor(Request $request): Cart
    {
        $userId = (int) $request->attributes->get('auth_user')['id'];

        return Cart::query()->firstOrCreate(['user_id' => $userId]);
    }

    /**
     * @return array{items: list<array<string, mixed>>, total: string}
     */
    private function present(Cart $cart, ProductClient $products): array
    {
        $items = $cart->items->map(function (CartItem $item) use ($products): array {
            $product = $products->find((int) $item->product_id);

            return [
                'product_id' => $item->product_id,
                'quantity' => $item->quantity,
                'name' => $product['name'],
                'price' => $product['price'],
                'image_url' => $product['imageUrl'],
                'line_total' => round(((float) $product['price']) * $item->quantity, 2),
            ];
        })->values()->all();

        $total = array_sum(array_column($items, 'line_total'));

        return [
            'items' => $items,
            'total' => number_format($total, 2, '.', ''),
        ];
    }
}
