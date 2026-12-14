<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const route = useRoute()
const api = useApi()
const toast = useToast()

const order = ref(null)
const movements = ref([])
const reservation = ref(null)
const saving = ref(false)
const error = ref('')

const statuses = [
  { label: 'Awaiting payment', value: 'awaiting_payment' },
  { label: 'Pending', value: 'pending' },
  { label: 'Stock reserved', value: 'stock_reserved' },
  { label: 'Stock failed', value: 'stock_failed' },
  { label: 'Payment failed', value: 'payment_failed' },
  { label: 'Confirmed', value: 'confirmed' },
  { label: 'Shipped', value: 'shipped' },
  { label: 'Delivered', value: 'delivered' },
  { label: 'Cancelled', value: 'cancelled' }
]

async function load() {
  error.value = ''
  try {
    order.value = await api(`/orders/api/admin/orders/${route.params.id}`)
    const [allMovements, reservations] = await Promise.all([
      api('/inventory/api/admin/movements').catch(() => []),
      api('/inventory/api/admin/reservations').catch(() => [])
    ])
    movements.value = asArray(allMovements).filter(row => Number(row.orderId) === Number(route.params.id))
    reservation.value = asArray(reservations).find(row => Number(row.orderId) === Number(route.params.id)) || null
  } catch (err) {
    error.value = err?.data?.message || 'Order not found'
    throw createError({
      statusCode: err?.statusCode || err?.response?.status || 404,
      statusMessage: error.value
    })
  }
}

await load()

async function setStatus(status) {
  saving.value = true
  try {
    order.value = await api(`/orders/api/admin/orders/${route.params.id}`, {
      method: 'PATCH',
      body: { status }
    })
    toast.add({ title: `Order #${order.value.id} → ${status}`, color: 'success' })
  } catch (err) {
    toast.add({
      title: 'Could not update order',
      description: err?.data?.message || 'Order service rejected the change.',
      color: 'error'
    })
  } finally {
    saving.value = false
  }
}

useHead({ title: `Admin order #${route.params.id}` })
</script>

<template>
  <div v-if="order" class="max-w-5xl">
    <NuxtLink to="/admin/orders" class="text-sm text-muted hover:text-highlighted inline-flex items-center gap-1">
      <UIcon name="i-lucide-arrow-left" class="size-4" />
      All orders
    </NuxtLink>

    <div class="mt-4 flex flex-wrap items-start justify-between gap-4 mb-8">
      <div>
        <p class="text-xs uppercase tracking-[0.16em] text-muted">Order detail</p>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight mt-1">
          Order #{{ order.id }}
        </h1>
        <p class="text-muted mt-2 text-sm">
          Placed {{ formatDate(order.created_at) }}
          <span v-if="order.updated_at"> · Updated {{ formatDate(order.updated_at) }}</span>
        </p>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <UBadge :color="orderStatusColor(order.status)" variant="subtle" class="capitalize">
          {{ order.status.replaceAll('_', ' ') }}
        </UBadge>
        <USelect
          :model-value="order.status"
          :items="statuses"
          class="w-48"
          :disabled="saving"
          @update:model-value="setStatus"
        />
      </div>
    </div>

    <div class="grid gap-4 lg:grid-cols-3 mb-6">
      <div class="rounded-xl border border-default bg-default p-5 lg:col-span-2">
        <h2 class="text-sm font-semibold uppercase tracking-[0.12em] text-muted mb-4">Customer</h2>
        <dl class="grid sm:grid-cols-2 gap-3 text-sm">
          <div>
            <dt class="text-muted">Name</dt>
            <dd class="font-medium mt-0.5">{{ order.customer_name || '—' }}</dd>
          </div>
          <div>
            <dt class="text-muted">Email</dt>
            <dd class="font-medium mt-0.5">{{ order.customer_email || '—' }}</dd>
          </div>
          <div>
            <dt class="text-muted">User ID</dt>
            <dd class="font-medium mt-0.5">{{ order.user_id }}</dd>
          </div>
          <div>
            <dt class="text-muted">Total</dt>
            <dd class="font-semibold mt-0.5 tabular-nums">{{ money(order.total) }}</dd>
          </div>
        </dl>
      </div>

      <div class="rounded-xl border border-default bg-default p-5">
        <h2 class="text-sm font-semibold uppercase tracking-[0.12em] text-muted mb-4">Stock hold</h2>
        <p v-if="!reservation" class="text-sm text-muted">No reservation row for this order.</p>
        <template v-else>
          <p class="text-sm">
            Status:
            <span class="font-medium capitalize">{{ reservation.status }}</span>
          </p>
          <p class="text-xs text-muted mt-2">From inventory `stock_reservations`.</p>
        </template>
      </div>
    </div>

    <div class="rounded-xl border border-default bg-default p-5 mb-6">
      <div class="flex items-center justify-between gap-3 mb-4">
        <h2 class="text-sm font-semibold uppercase tracking-[0.12em] text-muted">Payment</h2>
        <UBadge
          v-if="order.payment"
          :color="orderStatusColor(order.payment.status === 'paid' ? 'paid' : order.payment.status === 'failed' ? 'payment_failed' : 'awaiting_payment')"
          variant="subtle"
          class="capitalize"
        >
          {{ order.payment.status }}
        </UBadge>
      </div>

      <p v-if="!order.payment" class="text-sm text-muted">
        No payment row in `payment_db` for this order yet.
      </p>
      <dl v-else class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4 text-sm">
        <div>
          <dt class="text-muted">Payment ID</dt>
          <dd class="font-medium mt-0.5">#{{ order.payment.id }}</dd>
        </div>
        <div>
          <dt class="text-muted">Amount</dt>
          <dd class="font-medium mt-0.5 tabular-nums">
            {{ moneyFromCents(order.payment.amountCents, order.payment.currency) }}
          </dd>
        </div>
        <div>
          <dt class="text-muted">Currency</dt>
          <dd class="font-medium mt-0.5 uppercase">{{ order.payment.currency }}</dd>
        </div>
        <div class="sm:col-span-2">
          <dt class="text-muted">Stripe session</dt>
          <dd class="font-mono text-xs mt-0.5 break-all">{{ order.payment.stripeSessionId || '—' }}</dd>
        </div>
        <div class="sm:col-span-2">
          <dt class="text-muted">PaymentIntent</dt>
          <dd class="font-mono text-xs mt-0.5 break-all">{{ order.payment.stripePaymentIntentId || '—' }}</dd>
        </div>
        <div v-if="order.payment.failureReason" class="sm:col-span-2">
          <dt class="text-muted">Failure reason</dt>
          <dd class="mt-0.5 text-error">{{ order.payment.failureReason }}</dd>
        </div>
        <div>
          <dt class="text-muted">Created</dt>
          <dd class="mt-0.5">{{ formatDate(order.payment.createdAt) }}</dd>
        </div>
        <div>
          <dt class="text-muted">Updated</dt>
          <dd class="mt-0.5">{{ formatDate(order.payment.updatedAt) }}</dd>
        </div>
        <div v-if="order.payment.checkoutUrl" class="sm:col-span-2 lg:col-span-3">
          <dt class="text-muted">Live checkout URL</dt>
          <dd class="mt-1">
            <a :href="order.payment.checkoutUrl" target="_blank" class="text-sm underline underline-offset-4 break-all">
              {{ order.payment.checkoutUrl }}
            </a>
          </dd>
        </div>
      </dl>
    </div>

    <div class="rounded-xl border border-default bg-default overflow-hidden mb-6">
      <div class="px-5 py-4 border-b border-default">
        <h2 class="text-sm font-semibold uppercase tracking-[0.12em] text-muted">Line items</h2>
      </div>
      <table class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">Product</th>
            <th class="p-3 font-medium">Qty</th>
            <th class="p-3 font-medium">Unit</th>
            <th class="p-3 font-medium text-right">Line</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="item in order.items" :key="item.id">
            <td class="p-3">
              <div class="flex items-center gap-3">
                <img
                  v-if="item.image_url"
                  :src="item.image_url"
                  :alt="item.name"
                  class="size-12 rounded-lg object-cover"
                >
                <div>
                  <p class="font-medium">{{ item.name }}</p>
                  <p class="text-xs text-muted">
                    product {{ item.product_id }}
                    ·
                    <NuxtLink :to="`/admin/catalog/${item.product_id}`" class="underline underline-offset-2">
                      edit
                    </NuxtLink>
                  </p>
                </div>
              </div>
            </td>
            <td class="p-3 tabular-nums">{{ item.quantity }}</td>
            <td class="p-3 tabular-nums">{{ money(item.price) }}</td>
            <td class="p-3 text-right tabular-nums font-medium">
              {{ money(Number(item.price) * Number(item.quantity)) }}
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="rounded-xl border border-default bg-default overflow-hidden">
      <div class="px-5 py-4 border-b border-default">
        <h2 class="text-sm font-semibold uppercase tracking-[0.12em] text-muted">
          Stock movements for this order
        </h2>
      </div>
      <p v-if="!movements.length" class="p-5 text-sm text-muted">
        No `stock_movements` rows linked to this order yet.
      </p>
      <table v-else class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">When</th>
            <th class="p-3 font-medium">Product</th>
            <th class="p-3 font-medium">Delta</th>
            <th class="p-3 font-medium">Reason</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="row in movements" :key="row.id">
            <td class="p-3 text-muted whitespace-nowrap">{{ formatDate(row.createdAt) }}</td>
            <td class="p-3">#{{ row.productId }}</td>
            <td class="p-3 tabular-nums">{{ row.delta > 0 ? `+${row.delta}` : row.delta }}</td>
            <td class="p-3">{{ row.reason }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
