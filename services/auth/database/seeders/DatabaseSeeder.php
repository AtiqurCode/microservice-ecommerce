<?php

namespace Database\Seeders;

use App\Models\User;
use Illuminate\Database\Console\Seeds\WithoutModelEvents;
use Illuminate\Database\Seeder;

class DatabaseSeeder extends Seeder
{
    use WithoutModelEvents;

    public function run(): void
    {
        User::query()->firstOrCreate(
            ['email' => 'demo@shop.test'],
            [
                'name' => 'Demo Shopper',
                'password' => 'password',
                'role' => 'customer',
            ],
        );

        User::query()->firstOrCreate(
            ['email' => 'admin@northline.test'],
            [
                'name' => 'Northline Admin',
                'password' => 'password',
                'role' => 'admin',
            ],
        );

        User::query()->updateOrCreate(
            ['email' => 'admin@northline.test'],
            ['role' => 'admin', 'name' => 'Northline Admin'],
        );

        User::query()->firstOrCreate(
            ['email' => 'maya@shop.test'],
            [
                'name' => 'Maya Reyes',
                'password' => 'password',
                'role' => 'customer',
            ],
        );

        User::query()->firstOrCreate(
            ['email' => 'james@shop.test'],
            [
                'name' => 'James Kole',
                'password' => 'password',
                'role' => 'customer',
            ],
        );
    }
}
