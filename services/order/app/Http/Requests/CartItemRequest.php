<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class CartItemRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    /**
     * @return array<string, mixed>
     */
    public function rules(): array
    {
        $quantity = $this->isMethod('put') || $this->isMethod('patch')
            ? ['required', 'integer', 'min:0']
            : ['required', 'integer', 'min:1'];

        return [
            'product_id' => ['required', 'integer', 'min:1'],
            'quantity' => $quantity,
        ];
    }
}
