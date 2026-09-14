<script setup>
definePageMeta({ middleware: 'auth' })

const route = useRoute()
const api = useApi()
const order = ref(await api(`/orders/api/orders/${route.params.id}`))

let timer

onMounted(() => {
  timer = setInterval(async () => {
    if (!['pending', 'stock_reserved'].includes(order.value.status)) {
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
      v-if="order.status === 'pending' || order.status === 'stock_reserved'"
      class="mt-8"
      color="warning"
      variant="subtle"
      icon="i-lucide-loader-circle"
      title="Reserving stock"
      description="Inventory is locking SKUs over RabbitMQ. This page refreshes on its own."
    />
    <UAlert
      v-else-if="order.status === 'stock_failed'"
      class="mt-8"
      color="error"
      variant="subtle"
      icon="i-lucide-package-x"
      title="Not enough stock"
      description="Reservation failed. The bag was already cleared — add the items again if you still want them."
    />
    <UAlert
      v-else-if="order.status === 'confirmed'"
      class="mt-8"
      color="success"
      variant="subtle"
      icon="i-lucide-mail-check"
      title="Confirmation sent"
      description="Check Mailpit for the receipt. Stock is reserved."
    />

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
      <UButton to="/products" color="neutral">
        Continue shopping
      </UButton>
      <UButton to="/orders" variant="outline" color="neutral">
        View all orders
      </UButton>
    </div>
  </UContainer>
</template>
