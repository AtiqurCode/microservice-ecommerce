<script setup>
definePageMeta({ middleware: 'auth' })

const api = useApi()
const orders = await api('/orders/api/orders').catch(() => [])

function formatDate(value) {
  return new Date(value).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric'
  })
}

useHead({ title: 'Orders' })
</script>

<template>
  <UContainer class="py-10 md:py-14">
    <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mb-2">
      Orders
    </h1>
    <p class="text-muted mb-8">
      Confirmations also land in Mailpit.
    </p>

    <div v-if="!orders.length" class="rounded-2xl border border-dashed border-default px-6 py-20 text-center">
      <UIcon name="i-lucide-package" class="size-10 mx-auto text-muted" />
      <p class="text-2xl font-semibold mt-4">
        No orders yet
      </p>
      <p class="text-muted mt-2">
        When you place one, the receipt lives here.
      </p>
      <UButton to="/products" color="neutral" class="mt-6">
        Start shopping
      </UButton>
    </div>

    <div v-else class="space-y-3">
      <NuxtLink
        v-for="order in orders"
        :key="order.id"
        :to="`/orders/${order.id}`"
        class="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-default p-5 hover:border-highlighted hover:bg-elevated/50 transition"
      >
        <div class="flex items-center gap-4 min-w-0">
          <img
            v-if="order.items?.[0]?.image_url"
            :src="order.items[0].image_url"
            :alt="order.items[0].name"
            class="w-14 h-14 rounded-lg object-cover hidden sm:block"
          >
          <div>
            <p class="font-semibold">
              Order #{{ order.id }}
            </p>
            <p class="text-sm text-muted mt-1">
              {{ formatDate(order.created_at) }} · {{ order.items?.length || 0 }} item{{ (order.items?.length || 0) === 1 ? '' : 's' }}
            </p>
          </div>
        </div>
        <div class="flex items-center gap-4">
          <UBadge :color="orderStatusColor(order.status)" variant="subtle" class="capitalize">
            {{ order.status.replaceAll('_', ' ') }}
          </UBadge>
          <p class="font-semibold tabular-nums">
            {{ money(order.total) }}
          </p>
        </div>
      </NuxtLink>
    </div>
  </UContainer>
</template>
