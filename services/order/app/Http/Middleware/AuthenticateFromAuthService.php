<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Http;
use Symfony\Component\HttpFoundation\Response;

class AuthenticateFromAuthService
{
    public function handle(Request $request, Closure $next): Response
    {
        $token = $request->bearerToken();

        if (! $token) {
            abort(401, 'Missing token');
        }

        $response = Http::acceptJson()
            ->withToken($token)
            ->timeout(5)
            ->get(rtrim((string) config('services.auth.url'), '/').'/api/me');

        if (! $response->successful()) {
            abort(401, 'Invalid token');
        }

        $request->attributes->set('auth_user', $response->json());

        return $next($request);
    }
}
