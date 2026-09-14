<?php

namespace Database\Seeders;

use App\Models\Order;
use Illuminate\Database\Seeder;

class DatabaseSeeder extends Seeder
{
    public function run(): void
    {
        if (Order::query()->exists()) {
            return;
        }

        $headphones = [
            'product_id' => 1,
            'name' => 'Studio Headphones',
            'price' => 129.00,
            'quantity' => 1,
            'image_url' => 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1200&q=80',
        ];
        $mug = [
            'product_id' => 10,
            'name' => 'Ceramic Mug',
            'price' => 16.00,
            'quantity' => 2,
            'image_url' => 'https://images.unsplash.com/photo-1514228742587-6b1558fcca3d?auto=format&fit=crop&w=1200&q=80',
        ];
        $sneakers = [
            'product_id' => 6,
            'name' => 'Canvas Sneakers',
            'price' => 78.00,
            'quantity' => 1,
            'image_url' => 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=1200&q=80',
        ];
        $daypack = [
            'product_id' => 7,
            'name' => 'Daypack',
            'price' => 68.00,
            'quantity' => 1,
            'image_url' => 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=1200&q=80',
        ];
        $bottle = [
            'product_id' => 14,
            'name' => 'Steel Water Bottle',
            'price' => 28.00,
            'quantity' => 1,
            'image_url' => 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=1200&q=80',
        ];
        $lamp = [
            'product_id' => 9,
            'name' => 'Desk Lamp',
            'price' => 42.00,
            'quantity' => 1,
            'image_url' => 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=1200&q=80',
        ];

        $this->place(1, 'confirmed', [$headphones, $mug]);
        $this->place(3, 'shipped', [$sneakers, $bottle]);
        $this->place(4, 'delivered', [$daypack]);
        $this->place(1, 'cancelled', [$lamp]);
        $this->place(3, 'confirmed', [$mug]);
    }

    /**
     * @param  list<array{product_id: int, name: string, price: float, quantity: int, image_url: string}>  $lines
     */
    private function place(int $userId, string $status, array $lines): void
    {
        $total = 0.0;
        foreach ($lines as $line) {
            $total += $line['price'] * $line['quantity'];
        }

        $order = Order::query()->create([
            'user_id' => $userId,
            'status' => $status,
            'total' => round($total, 2),
        ]);
        $order->items()->createMany($lines);
    }
}
