<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()

const products = asArray(await api('/products/api/admin/products').catch(() => []))
const movements = ref(asArray(await api('/inventory/api/admin/movements').catch(() => [])))
const reservations = ref(asArray(await api('/inventory/api/admin/reservations').catch(() => [])))
const payments = ref(asArray(await api('/payments/api/admin/payments', { query: { limit: 100 } }).catch(() => [])))
const stripeEvents = ref(asArray(await api('/payments/api/admin/stripe-events', { query: { limit: 100 } }).catch(() => [])))

function productName(productId) {
  return products.find(product => Number(product.id) === Number(productId))?.name || `product ${productId}`
}

async function refresh() {
  const [nextMovements, nextReservations, nextPayments, nextEvents] = await Promise.all([
    api('/inventory/api/admin/movements').catch(() => movements.value),
    api('/inventory/api/admin/reservations').catch(() => reservations.value),
    api('/payments/api/admin/payments', { query: { limit: 100 } }).catch(() => payments.value),
    api('/payments/api/admin/stripe-events', { query: { limit: 100 } }).catch(() => stripeEvents.value)
  ])
  movements.value = asArray(nextMovements)
  reservations.value = asArray(nextReservations)
  payments.value = asArray(nextPayments)
  stripeEvents.value = asArray(nextEvents)
}

useHead({ title: 'Activity' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-end justify-between gap-4 mb-6">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
          Activity & logs
        </h1>
        <p class="text-muted mt-1 max-w-2xl">
          Live records already stored in the databases — stock movements, reservations, payments, and processed Stripe webhook events.
        </p>
      </div>
      <UButton color="neutral" variant="outline" @click="refresh">
        Refresh
      </UButton>
    </div>

    <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4 mb-8">
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Stock movements</p>
        <p class="text-3xl font-semibold mt-2">{{ movements.length }}</p>
        <p class="text-xs text-muted mt-1">inventory_db</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Reservations</p>
        <p class="text-3xl font-semibold mt-2">{{ reservations.length }}</p>
        <p class="text-xs text-muted mt-1">inventory_db</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Payments</p>
        <p class="text-3xl font-semibold mt-2">{{ payments.length }}</p>
        <p class="text-xs text-muted mt-1">payment_db</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Stripe events</p>
        <p class="text-3xl font-semibold mt-2">{{ stripeEvents.length }}</p>
        <p class="text-xs text-muted mt-1">processed_stripe_events</p>
      </div>
    </div>

    <section class="mb-10">
      <div class="flex items-center justify-between gap-3 mb-3">
        <h2 class="text-lg font-semibold">Stock movements</h2>
        <UButton to="/admin/inventory" size="sm" color="neutral" variant="ghost">
          Inventory
        </UButton>
      </div>
      <div v-if="!movements.length" class="text-sm text-muted">No movements yet.</div>
      <div v-else class="overflow-x-auto rounded-xl border border-default bg-default">
        <table class="w-full text-sm">
          <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
            <tr>
              <th class="p-3 font-medium">When</th>
              <th class="p-3 font-medium">Product</th>
              <th class="p-3 font-medium">Delta</th>
              <th class="p-3 font-medium">Reason</th>
              <th class="p-3 font-medium">Order</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-default">
            <tr v-for="row in movements" :key="row.id">
              <td class="p-3 text-muted whitespace-nowrap">{{ formatDateShort(row.createdAt) }}</td>
              <td class="p-3">
                <NuxtLink :to="`/admin/catalog/${row.productId}`" class="hover:underline underline-offset-2">
                  {{ productName(row.productId) }}
                </NuxtLink>
              </td>
              <td class="p-3 tabular-nums">{{ row.delta > 0 ? `+${row.delta}` : row.delta }}</td>
              <td class="p-3">{{ row.reason }}</td>
              <td class="p-3">
                <NuxtLink
                  v-if="row.orderId"
                  :to="`/admin/orders/${row.orderId}`"
                  class="underline underline-offset-2"
                >
                  #{{ row.orderId }}
                </NuxtLink>
                <span v-else>—</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="mb-10">
      <h2 class="text-lg font-semibold mb-3">Stock reservations</h2>
      <div v-if="!reservations.length" class="text-sm text-muted">No reservations yet.</div>
      <div v-else class="overflow-x-auto rounded-xl border border-default bg-default">
        <table class="w-full text-sm">
          <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
            <tr>
              <th class="p-3 font-medium">Order</th>
              <th class="p-3 font-medium">Status</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-default">
            <tr v-for="row in reservations" :key="row.orderId">
              <td class="p-3">
                <NuxtLink :to="`/admin/orders/${row.orderId}`" class="underline underline-offset-2">
                  #{{ row.orderId }}
                </NuxtLink>
              </td>
              <td class="p-3 capitalize">{{ row.status }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="mb-10">
      <div class="flex items-center justify-between gap-3 mb-3">
        <h2 class="text-lg font-semibold">Payments</h2>
        <UButton to="/admin/payments" size="sm" color="neutral" variant="ghost">
          All payments
        </UButton>
      </div>
      <div v-if="!payments.length" class="text-sm text-muted">No payments yet.</div>
      <div v-else class="overflow-x-auto rounded-xl border border-default bg-default">
        <table class="w-full text-sm">
          <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
            <tr>
              <th class="p-3 font-medium">When</th>
              <th class="p-3 font-medium">Payment</th>
              <th class="p-3 font-medium">Order</th>
              <th class="p-3 font-medium">Status</th>
              <th class="p-3 font-medium">Stripe session</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-default">
            <tr v-for="payment in payments.slice(0, 40)" :key="payment.id">
              <td class="p-3 text-muted whitespace-nowrap">{{ formatDate(payment.createdAt) }}</td>
              <td class="p-3">#{{ payment.id }}</td>
              <td class="p-3">
                <NuxtLink :to="`/admin/orders/${payment.orderId}`" class="underline underline-offset-2">
                  #{{ payment.orderId }}
                </NuxtLink>
              </td>
              <td class="p-3 capitalize">{{ payment.status }}</td>
              <td class="p-3 font-mono text-[11px] max-w-56 truncate">{{ payment.stripeSessionId || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section>
      <h2 class="text-lg font-semibold mb-3">Processed Stripe webhook events</h2>
      <p class="text-sm text-muted mb-3">
        Idempotency log from `processed_stripe_events` — each Stripe `event_id` is recorded once.
      </p>
      <div v-if="!stripeEvents.length" class="text-sm text-muted">
        No webhook events processed yet. Run `stripe listen` and complete a test payment.
      </div>
      <div v-else class="overflow-x-auto rounded-xl border border-default bg-default">
        <table class="w-full text-sm">
          <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
            <tr>
              <th class="p-3 font-medium">Processed</th>
              <th class="p-3 font-medium">Type</th>
              <th class="p-3 font-medium">Event ID</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-default">
            <tr v-for="event in stripeEvents" :key="event.eventId">
              <td class="p-3 text-muted whitespace-nowrap">{{ formatDate(event.processedAt) }}</td>
              <td class="p-3">{{ event.eventType }}</td>
              <td class="p-3 font-mono text-[11px] break-all">{{ event.eventId }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
