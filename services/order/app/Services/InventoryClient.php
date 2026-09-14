<?php

namespace App\Services;

use Illuminate\Support\Facades\Http;
use RuntimeException;

class InventoryClient
{
    /**
     * @param  list<array{product_id: int, quantity: int}>  $items
     */
    public function reserve(int $orderId, array $items): void
    {
        $response = Http::acceptJson()
            ->timeout(8)
            ->post(rtrim((string) config('services.inventory.url'), '/').'/api/inventory/reserve', [
                'orderId' => $orderId,
                'items' => array_map(fn (array $item): array => [
                    'productId' => $item['product_id'],
                    'quantity' => $item['quantity'],
                ], $items),
            ]);

        if ($response->status() === 409) {
            throw new RuntimeException($response->json('message') ?: 'Not enough stock');
        }

        $response->throw();
    }

    /**
     * @param  list<array{product_id: int, quantity: int}>  $items
     */
    public function release(int $orderId, array $items): void
    {
        $response = Http::acceptJson()
            ->timeout(8)
            ->post(rtrim((string) config('services.inventory.url'), '/').'/api/inventory/release', [
                'orderId' => $orderId,
                'items' => array_map(fn (array $item): array => [
                    'productId' => $item['product_id'],
                    'quantity' => $item['quantity'],
                ], $items),
            ]);

        $response->throw();
    }
}
