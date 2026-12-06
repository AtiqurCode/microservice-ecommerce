<?php

namespace App\Services;

use Illuminate\Support\Facades\Http;
use RuntimeException;

class PaymentClient
{
    /**
     * Ask Payment service to open a Stripe Checkout Session for this order.
     *
     * @param  list<array{name: string, quantity: int, unit_amount_cents: int}>  $items
     * @return array{checkoutUrl: string, status: string, id: int|null}
     */
    public function createCheckoutSession(
        int $orderId,
        float $totalDollars,
        ?string $email,
        ?string $name,
        array $items,
    ): array {
        $amountCents = (int) round($totalDollars * 100);

        $response = Http::acceptJson()
            ->timeout(15)
            ->post(rtrim((string) config('services.payment.url'), '/').'/api/payments/sessions', [
                'orderId' => $orderId,
                'amountCents' => $amountCents,
                'currency' => config('services.payment.currency', 'usd'),
                'customerEmail' => $email,
                'customerName' => $name,
                'items' => array_map(fn (array $item): array => [
                    'name' => $item['name'],
                    'quantity' => $item['quantity'],
                    'unitAmountCents' => $item['unit_amount_cents'],
                ], $items),
            ]);

        if (! $response->successful()) {
            throw new RuntimeException(
                $response->json('message') ?: 'Payment service could not start checkout',
            );
        }

        /** @var array{checkoutUrl?: string|null, status?: string, id?: int} $json */
        $json = $response->json();

        // Paid / already-synced sessions intentionally omit checkoutUrl so we
        // never redirect to Stripe's "You're all done here" page.
        if (empty($json['checkoutUrl']) && ($json['status'] ?? null) !== 'paid') {
            throw new RuntimeException('Payment service did not return a checkout URL');
        }

        return $json;
    }

    /**
     * @return array<string, mixed>|null
     */
    public function findByOrder(int $orderId): ?array
    {
        $response = Http::acceptJson()
            ->timeout(8)
            ->get(rtrim((string) config('services.payment.url'), '/').'/api/payments/orders/'.$orderId);

        if ($response->status() === 404) {
            return null;
        }

        $response->throw();

        return $response->json();
    }

    public function markFailed(int $orderId, string $reason = 'cancelled'): void
    {
        $response = Http::acceptJson()
            ->timeout(8)
            ->post(rtrim((string) config('services.payment.url'), '/').'/api/payments/orders/'.$orderId.'/fail', [
                'reason' => $reason,
            ]);

        if ($response->status() === 404) {
            return;
        }

        $response->throw();
    }
}
