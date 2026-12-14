<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const statusFilter = ref('all')
const payments = ref([])
const statuses = [
  { label: 'Any status', value: 'all' },
  { label: 'Pending', value: 'pending' },
  { label: 'Paid', value: 'paid' },
  { label: 'Failed', value: 'failed' }
]

function paymentColor(status) {
  if (status === 'paid') {
    return 'success'
  }
  if (status === 'failed') {
    return 'error'
  }
  return 'warning'
}

async function load() {
  const query = { limit: 200 }
  if (statusFilter.value && statusFilter.value !== 'all') {
    query.status = statusFilter.value
  }
  payments.value = asArray(await api('/payments/api/admin/payments', { query }).catch(() => []))
}

await load()

useHead({ title: 'Payments' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-end justify-between gap-4 mb-6">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
          Payments
        </h1>
        <p class="text-muted mt-1">
          Rows from `payment_db.payments` — Stripe Checkout sessions owned by the payment service.
        </p>
      </div>
      <UButton to="/admin/activity" color="neutral" variant="outline">
        Activity & logs
      </UButton>
    </div>

    <form class="flex flex-wrap gap-3 mb-6" @submit.prevent="load">
      <USelect v-model="statusFilter" :items="statuses" class="w-44" />
      <UButton type="submit" color="neutral">
        Filter
      </UButton>
    </form>

    <div v-if="!payments.length" class="rounded-xl border border-dashed border-default p-10 text-center text-muted">
      No payments yet. Complete a checkout with Stripe test mode to populate this table.
    </div>

    <div v-else class="overflow-x-auto rounded-xl border border-default bg-default">
      <table class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">Payment</th>
            <th class="p-3 font-medium">Order</th>
            <th class="p-3 font-medium">Customer</th>
            <th class="p-3 font-medium">Amount</th>
            <th class="p-3 font-medium">Status</th>
            <th class="p-3 font-medium">Stripe</th>
            <th class="p-3 font-medium">When</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="payment in payments" :key="payment.id">
            <td class="p-3 font-medium">#{{ payment.id }}</td>
            <td class="p-3">
              <NuxtLink :to="`/admin/orders/${payment.orderId}`" class="underline underline-offset-2">
                #{{ payment.orderId }}
              </NuxtLink>
            </td>
            <td class="p-3">
              <p>{{ payment.customerName || '—' }}</p>
              <p class="text-xs text-muted">{{ payment.customerEmail || '' }}</p>
            </td>
            <td class="p-3 tabular-nums whitespace-nowrap">
              {{ moneyFromCents(payment.amountCents, payment.currency) }}
            </td>
            <td class="p-3">
              <UBadge :color="paymentColor(payment.status)" variant="subtle" class="capitalize">
                {{ payment.status }}
              </UBadge>
              <p v-if="payment.failureReason" class="text-xs text-error mt-1 max-w-40 truncate">
                {{ payment.failureReason }}
              </p>
            </td>
            <td class="p-3">
              <p class="font-mono text-[11px] max-w-40 truncate" :title="payment.stripeSessionId || ''">
                {{ payment.stripeSessionId || '—' }}
              </p>
              <p
                v-if="payment.stripePaymentIntentId"
                class="font-mono text-[11px] text-muted max-w-40 truncate"
                :title="payment.stripePaymentIntentId"
              >
                {{ payment.stripePaymentIntentId }}
              </p>
            </td>
            <td class="p-3 text-muted whitespace-nowrap">{{ formatDateShort(payment.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
