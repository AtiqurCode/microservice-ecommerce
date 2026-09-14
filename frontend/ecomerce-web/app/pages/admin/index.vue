<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const products = await api('/products/api/products').catch(() => [])
const inventory = await api('/inventory/api/inventory').catch(() => [])
const orders = await api('/orders/api/admin/orders').catch(() => [])

const stockById = Object.fromEntries(inventory.map(item => [String(item.productId), item.quantity]))
const lowStock = products.filter(product => (stockById[String(product.id)] ?? 0) <= 5).length
const soldOut = products.filter(product => (stockById[String(product.id)] ?? 0) === 0).length

function countStatus(status) {
  return orders.filter(order => order.status === status).length
}

const revenue = orders
  .filter(order => ['confirmed', 'shipped', 'delivered'].includes(order.status))
  .reduce((sum, order) => sum + Number(order.total || 0), 0)

useHead({ title: 'Admin' })
</script>

<template>
  <div>
    <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
      Overview
    </h1>
    <p class="text-muted mt-1 mb-8">
      Live counts from product, inventory, and order services.
    </p>

    <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Products</p>
        <p class="text-3xl font-semibold mt-2">{{ products.length }}</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Low stock</p>
        <p class="text-3xl font-semibold mt-2">{{ lowStock }}</p>
        <p class="text-xs text-muted mt-1">{{ soldOut }} sold out</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Orders</p>
        <p class="text-3xl font-semibold mt-2">{{ orders.length }}</p>
        <p class="text-xs text-muted mt-1">{{ countStatus('confirmed') }} confirmed · {{ countStatus('shipped') }} shipped</p>
      </div>
      <div class="rounded-xl border border-default bg-default p-5">
        <p class="text-xs uppercase tracking-[0.14em] text-muted">Booked revenue</p>
        <p class="text-3xl font-semibold mt-2">{{ money(revenue) }}</p>
        <p class="text-xs text-muted mt-1">Excludes cancelled</p>
      </div>
    </div>

    <div class="mt-8 grid gap-4 sm:grid-cols-3">
      <UButton to="/admin/catalog" color="neutral" size="lg" block>
        Edit prices
      </UButton>
      <UButton to="/admin/inventory" color="neutral" variant="outline" size="lg" block>
        Adjust stock
      </UButton>
      <UButton to="/admin/orders" color="neutral" variant="outline" size="lg" block>
        Fulfill orders
      </UButton>
    </div>
  </div>
</template>
