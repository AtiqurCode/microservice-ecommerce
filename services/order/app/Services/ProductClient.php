<?php

namespace App\Services;

use Illuminate\Support\Facades\Http;

class ProductClient
{
    /**
     * @return array<string, mixed>
     */
    public function find(int $productId): array
    {
        $response = Http::acceptJson()
            ->timeout(5)
            ->get(rtrim((string) config('services.product.url'), '/').'/api/products/'.$productId);

        if ($response->status() === 404) {
            abort(422, 'Product not found');
        }

        $response->throw();

        return $response->json();
    }
}
