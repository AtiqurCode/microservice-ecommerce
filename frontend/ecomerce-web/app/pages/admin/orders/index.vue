<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const toast = useToast()
const orders = ref([])
const saving = ref(null)
const q = ref('')
const statusFilter = ref('all')
const statuses = [
  { label: 'Any status', value: 'all' },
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
  const query = {}
  if (q.value.trim()) {
    query.q = q.value.trim()
  }
  if (statusFilter.value && statusFilter.value !== 'all') {
    query.status = statusFilter.value
  }
  orders.value = asArray(await api('/orders/api/admin/orders', { query }).catch(() => []))
}

await load()

async function setStatus(order, status) {
  saving.value = order.id
  try {
    const updated = await api(`/orders/api/admin/orders/${order.id}`, {
      method: 'PATCH',
      body: { status }
    })
    orders.value = orders.value.map(item => item.id === order.id ? updated : item)
    toast.add({ title: `Order #${order.id} → ${status}`, color: 'success' })
  } catch (error) {
    toast.add({
      title: 'Could not update order',
      description: error?.data?.message || 'Order service rejected the change.',
      color: 'error'
    })
  } finally {
    saving.value = null
  }
}

useHead({ title: 'Orders' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-end justify-between gap-4 mb-6">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
          Orders
        </h1>
        <p class="text-muted mt-1">
          Open an order for full customer, payment, line-item, and stock-hold detail. Cancelling a held order releases inventory.
        </p>
      </div>
    </div>

    <form class="flex flex-wrap gap-3 mb-6" @submit.prevent="load">
      <UInput v-model="q" placeholder="Search id, email, name, item…" class="w-72" />
      <USelect v-model="statusFilter" :items="statuses" class="w-44" />
      <UButton type="submit" color="neutral">
        Search
      </UButton>
    </form>

    <div v-if="!orders.length" class="rounded-xl border border-dashed border-default p-10 text-center text-muted">
      No orders match.
    </div>

    <div v-else class="space-y-3">
      <article
        v-for="order in orders"
        :key="order.id"
        class="rounded-xl border border-default bg-default p-4 sm:p-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div>
            <NuxtLink :to="`/admin/orders/${order.id}`" class="font-semibold hover:underline underline-offset-4">
              Order #{{ order.id }}
            </NuxtLink>
            <p class="text-sm text-muted mt-1">
              {{ order.customer_name || `User ${order.user_id}` }}
              <span v-if="order.customer_email"> · {{ order.customer_email }}</span>
              · {{ formatDateShort(order.created_at) }} · {{ order.items?.length || 0 }} items
            </p>
          </div>
          <p class="font-semibold tabular-nums">{{ money(order.total) }}</p>
        </div>
        <ul class="mt-3 text-sm text-muted space-y-1">
          <li v-for="item in order.items" :key="item.id">
            {{ item.quantity }} × {{ item.name }}
          </li>
        </ul>
        <div class="mt-4 flex flex-wrap items-center gap-2">
          <UBadge :color="orderStatusColor(order.status)" variant="subtle" class="capitalize">
            {{ order.status.replaceAll('_', ' ') }}
          </UBadge>
          <UBadge
            v-if="order.payment"
            :color="order.payment.status === 'paid' ? 'success' : order.payment.status === 'failed' ? 'error' : 'warning'"
            variant="outline"
            class="capitalize"
          >
            pay {{ order.payment.status }}
          </UBadge>
          <USelect
            :model-value="order.status"
            :items="statuses.filter(item => item.value !== 'all')"
            class="w-44"
            :disabled="saving === order.id"
            @update:model-value="setStatus(order, $event)"
          />
          <UButton :to="`/admin/orders/${order.id}`" size="sm" color="neutral" variant="outline" class="ml-auto">
            Details
          </UButton>
        </div>
      </article>
    </div>
  </div>
</template>
