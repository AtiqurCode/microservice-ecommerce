<script setup>
definePageMeta({ middleware: 'auth' })

const { cart, refresh, setQty, remove } = useCart()
const toast = useToast()
const busy = ref(false)
const error = ref('')
const updating = ref(null)

await refresh()

const subtotal = computed(() => Number(cart.value.total || 0))
const remainingForFree = computed(() => Math.max(0, FREE_SHIPPING_MIN - subtotal.value))
const shipProgress = computed(() => Math.min(100, (subtotal.value / FREE_SHIPPING_MIN) * 100))
const shippingFree = computed(() => subtotal.value >= FREE_SHIPPING_MIN)

async function changeQty(item, quantity) {
  updating.value = item.product_id
  try {
    await setQty(item.product_id, quantity)
  } catch (err) {
    toast.add({
      title: 'Could not update bag',
      description: err?.data?.message || 'Try again.',
      color: 'error'
    })
  } finally {
    updating.value = null
  }
}

async function removeItem(item) {
  updating.value = item.product_id
  try {
    await remove(item.product_id)
  } finally {
    updating.value = null
  }
}

async function checkout() {
  const api = useApi()
  busy.value = true
  error.value = ''
  try {
    const order = await api('/orders/api/orders', { method: 'POST' })
    const checkoutUrl = order.checkout_url || order.payment?.checkoutUrl
    if (checkoutUrl) {
      // Don't refresh cart first — items stay until PaymentCompleted.
      // Refreshing here made the bag look empty before Stripe loaded.
      window.location.href = checkoutUrl
      return
    }
    // No live Stripe URL (e.g. previous session already paid) — show the order.
    await refresh()
    await navigateTo(`/orders/${order.id}`)
  } catch (err) {
    error.value = err?.data?.message || 'Checkout failed. Check stock and try again.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Bag' })
</script>

<template>
  <UContainer class="py-10 md:py-14">
    <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mb-2">
      Your bag
    </h1>
    <p class="text-muted mb-8">
      {{ cart.items.length }} {{ cart.items.length === 1 ? 'item' : 'items' }}
    </p>

    <div v-if="!cart.items.length" class="rounded-2xl border border-dashed border-default px-6 py-20 text-center">
      <UIcon name="i-lucide-shopping-bag" class="size-10 mx-auto text-muted" />
      <p class="text-2xl font-semibold mt-4">
        Your bag is empty
      </p>
      <p class="text-muted mt-2">
        Headphones, a lamp, a better mug — they’re still on the shelf.
      </p>
      <UButton to="/products" color="neutral" class="mt-6">
        Continue shopping
      </UButton>
    </div>

    <div v-else class="grid gap-10 lg:grid-cols-[1fr_360px]">
      <ul class="divide-y divide-default">
        <li
          v-for="item in cart.items"
          :key="item.product_id"
          class="flex gap-4 py-6 first:pt-0"
        >
          <NuxtLink :to="`/products/${item.product_id}`" class="shrink-0">
            <img
              :src="item.image_url"
              :alt="item.name"
              class="w-24 h-24 sm:w-32 sm:h-32 object-cover rounded-xl"
            >
          </NuxtLink>
          <div class="flex-1 min-w-0">
            <div class="flex justify-between gap-3">
              <div>
                <NuxtLink :to="`/products/${item.product_id}`" class="font-medium hover:underline underline-offset-4">
                  {{ item.name }}
                </NuxtLink>
                <p class="text-sm text-muted mt-1">
                  {{ money(item.price) }} each
                </p>
              </div>
              <p class="font-semibold tabular-nums">
                {{ money(item.line_total) }}
              </p>
            </div>
            <div class="mt-4 flex flex-wrap items-center gap-3">
              <QtyControl
                :model-value="item.quantity"
                :disabled="updating === item.product_id"
                @update:model-value="changeQty(item, $event)"
              />
              <UButton
                color="neutral"
                variant="ghost"
                size="sm"
                @click="removeItem(item)"
              >
                Remove
              </UButton>
            </div>
          </div>
        </li>
      </ul>

      <aside class="h-fit rounded-2xl border border-default p-6 bg-elevated/40 lg:sticky lg:top-36">
        <h2 class="text-lg font-semibold">
          Order summary
        </h2>

        <div class="mt-5">
          <div v-if="remainingForFree > 0" class="text-sm">
            Add <span class="font-medium">{{ money(remainingForFree) }}</span> for free shipping.
          </div>
          <div v-else class="text-sm font-medium text-success">
            You’ve unlocked free shipping.
          </div>
          <UProgress :model-value="shipProgress" size="sm" class="mt-2" />
        </div>

        <dl class="mt-6 space-y-3 text-sm">
          <div class="flex justify-between">
            <dt class="text-muted">
              Subtotal
            </dt>
            <dd class="tabular-nums">
              {{ money(subtotal) }}
            </dd>
          </div>
          <div class="flex justify-between">
            <dt class="text-muted">
              Shipping
            </dt>
            <dd class="tabular-nums">
              {{ shippingFree ? 'Free' : 'Calculated at checkout' }}
            </dd>
          </div>
        </dl>
        <USeparator class="my-4" />
        <div class="flex justify-between text-base font-semibold">
          <span>Total</span>
          <span class="tabular-nums">{{ money(subtotal) }}</span>
        </div>
        <UButton
          class="mt-6"
          size="xl"
          color="neutral"
          block
          :loading="busy"
          @click="checkout"
        >
          Pay with Stripe
        </UButton>
        <p class="text-xs text-muted mt-3 leading-relaxed">
          Checkout creates your order, holds stock, then sends you to Stripe to pay. You’ll land back on the order page when Stripe redirects.
        </p>
        <p v-if="error" class="text-sm text-error mt-3">
          {{ error }}
        </p>
        <ul class="mt-5 space-y-2 text-xs text-muted">
          <li class="flex items-center gap-2">
            <UIcon name="i-lucide-shield-check" class="size-3.5" /> Stripe Checkout (test mode)
          </li>
          <li class="flex items-center gap-2">
            <UIcon name="i-lucide-package" class="size-3.5" /> Stock held while you pay
          </li>
        </ul>
      </aside>
    </div>
  </UContainer>
</template>
