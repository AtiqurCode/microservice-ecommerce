<script setup>
definePageMeta({ middleware: 'auth' })

const route = useRoute()
const api = useApi()
const order = ref(await api(`/orders/api/orders/${route.params.id}`))

const paidQuery = computed(() => route.query.paid === '1')
const cancelledQuery = computed(() => route.query.cancelled === '1')

const waitingStatuses = ['awaiting_payment', 'pending', 'stock_reserved']

let timer
let cancelStarted = false

async function syncCancelFromStripe() {
  if (!cancelledQuery.value || cancelStarted) {
    return
  }
  if (!waitingStatuses.includes(order.value.status)) {
    return
  }
  cancelStarted = true
  try {
    // Stripe cancel_url does not send a webhook — tell Order to fail + release stock.
    order.value = await api(`/orders/api/orders/${route.params.id}/cancel-payment`, {
      method: 'POST'
    })
  } catch {
    cancelStarted = false
  }
}

onMounted(async () => {
  await syncCancelFromStripe()

  timer = setInterval(async () => {
    if (!waitingStatuses.includes(order.value.status)) {
      clearInterval(timer)
      return
    }
    order.value = await api(`/orders/api/orders/${route.params.id}`)
  }, 1500)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
})

function formatDate(value) {
  return new Date(value).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit'
  })
}

async function resumePayment() {
  // Ask Order/Payment for a live session — stored URLs die after complete/expire.
  try {
    const fresh = await api('/orders/api/orders', { method: 'POST' })
    const url = fresh.checkout_url || fresh.payment?.checkoutUrl
    if (url) {
      window.location.href = url
      return
    }
  } catch {
    const url = order.value.payment?.checkoutUrl
    if (url) {
      window.location.href = url
    }
  }
}

useHead({ title: `Order #${order.value.id}` })
</script>

<template>
  <UContainer class="py-10 md:py-14 max-w-3xl">
    <NuxtLink to="/orders" class="text-sm text-muted hover:text-highlighted inline-flex items-center gap-1 mb-6">
      <UIcon name="i-lucide-arrow-left" class="size-4" />
      All orders
    </NuxtLink>

    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <p class="text-xs uppercase tracking-[0.16em] text-muted">
          Thank you
        </p>
        <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mt-1">
          Order #{{ order.id }}
        </h1>
        <p class="text-muted mt-2">
          {{ formatDate(order.created_at) }}
        </p>
      </div>
      <UBadge :color="orderStatusColor(order.status)" variant="subtle" size="lg" class="capitalize">
        {{ order.status.replaceAll('_', ' ') }}
      </UBadge>
    </div>

    <UAlert
      v-if="paidQuery && waitingStatuses.includes(order.status)"
      class="mt-8"
      color="info"
      variant="subtle"
      icon="i-lucide-loader-circle"
      title="Payment received — confirming"
      description="Stripe redirected you back. We’re waiting for the payment webhook to confirm the order."
    />
    <UAlert
      v-else-if="cancelledQuery || order.status === 'payment_failed'"
      class="mt-8"
      color="warning"
      variant="subtle"
      icon="i-lucide-circle-alert"
      title="Payment cancelled or failed"
      description="No charge went through. Your bag still has the items — open it and try checkout again."
    />
    <UAlert
      v-else-if="order.status === 'awaiting_payment' || order.status === 'stock_reserved'"
      class="mt-8"
      color="warning"
      variant="subtle"
      icon="i-lucide-credit-card"
      title="Awaiting payment"
      description="Finish paying on Stripe. Stock is held until payment completes or fails."
    />
    <UAlert
      v-else-if="order.status === 'stock_failed'"
      class="mt-8"
      color="error"
      variant="subtle"
      icon="i-lucide-package-x"
      title="Not enough stock"
      description="Reservation failed. Add the items to your bag again if you still want them."
    />
    <UAlert
      v-else-if="order.status === 'confirmed'"
      class="mt-8"
      color="success"
      variant="subtle"
      icon="i-lucide-mail-check"
      title="Paid and confirmed"
      description="Check Mailpit for the receipt. Your bag was cleared after payment succeeded."
    />

    <div
      v-if="order.payment?.checkoutUrl && waitingStatuses.includes(order.status)"
      class="mt-6"
    >
      <UButton color="neutral" size="lg" @click="resumePayment">
        Continue to Stripe
      </UButton>
    </div>

    <div class="mt-8 rounded-2xl border border-default divide-y divide-default">
      <div
        v-for="item in order.items"
        :key="item.id"
        class="flex gap-4 p-4 sm:p-5"
      >
        <img
          :src="item.image_url"
          :alt="item.name"
          class="w-16 h-16 sm:w-20 sm:h-20 object-cover rounded-lg"
        >
        <div class="flex-1 min-w-0">
          <p class="font-medium">
            {{ item.name }}
          </p>
          <p class="text-sm text-muted mt-1">
            {{ item.quantity }} × {{ money(item.price) }}
          </p>
        </div>
        <p class="tabular-nums font-medium">
          {{ money(Number(item.price) * item.quantity) }}
        </p>
      </div>
      <div class="flex justify-between p-4 sm:p-5 font-semibold">
        <span>Total</span>
        <span class="tabular-nums">{{ money(order.total) }}</span>
      </div>
    </div>

    <div class="mt-8 flex flex-wrap gap-3">
      <UButton to="/cart" color="neutral" v-if="order.status === 'payment_failed'">
        Back to bag
      </UButton>
      <UButton to="/products" color="neutral">
        Continue shopping
      </UButton>
      <UButton to="/orders" variant="outline" color="neutral">
        View all orders
      </UButton>
    </div>
  </UContainer>
</template>
