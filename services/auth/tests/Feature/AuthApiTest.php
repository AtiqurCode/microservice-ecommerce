<?php

test('a user can register and fetch their profile', function () {
    $response = $this->postJson('/api/register', [
        'name' => 'Ada',
        'email' => 'ada@shop.test',
        'password' => 'password',
        'password_confirmation' => 'password',
    ]);

    $response->assertCreated()
        ->assertJsonPath('user.email', 'ada@shop.test')
        ->assertJsonStructure(['token', 'user' => ['id', 'name', 'email', 'role', 'phone', 'address']])
        ->assertJsonPath('user.role', 'customer');

    $this->withToken($response->json('token'))
        ->getJson('/api/me')
        ->assertOk()
        ->assertJsonPath('email', 'ada@shop.test')
        ->assertJsonPath('role', 'customer');
});

test('register ignores an attempted admin role', function () {
    $this->postJson('/api/register', [
        'name' => 'Eve',
        'email' => 'eve@shop.test',
        'password' => 'password',
        'password_confirmation' => 'password',
        'role' => 'admin',
    ])->assertCreated()
        ->assertJsonPath('user.role', 'customer');
});

test('an admin can log in', function () {
    \App\Models\User::query()->create([
        'name' => 'Admin',
        'email' => 'admin@northline.test',
        'password' => 'password',
        'role' => 'admin',
    ]);

    $this->postJson('/api/login', [
        'email' => 'admin@northline.test',
        'password' => 'password',
    ])->assertOk()
        ->assertJsonPath('user.role', 'admin');
});

test('login rejects a bad password', function () {
    $this->postJson('/api/register', [
        'name' => 'Ada',
        'email' => 'ada@shop.test',
        'password' => 'password',
        'password_confirmation' => 'password',
    ])->assertCreated();

    $this->postJson('/api/login', [
        'email' => 'ada@shop.test',
        'password' => 'nope-nope',
    ])->assertUnprocessable();
});

test('a user can update their profile', function () {
    $token = $this->postJson('/api/register', [
        'name' => 'Ada',
        'email' => 'ada@shop.test',
        'password' => 'password',
        'password_confirmation' => 'password',
    ])->json('token');

    $this->withToken($token)
        ->patchJson('/api/me', [
            'name' => 'Ada Lovelace',
            'phone' => '555-0100',
            'address' => '12 Baker Street',
        ])
        ->assertOk()
        ->assertJsonPath('name', 'Ada Lovelace')
        ->assertJsonPath('phone', '555-0100')
        ->assertJsonPath('address', '12 Baker Street');
});
