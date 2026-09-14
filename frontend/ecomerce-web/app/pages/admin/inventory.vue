<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const toast = useToast()
const products = await api('/products/api/admin/products').catch(() => [])
const inventory = await api('/inventory/api/inventory').catch(() => [])
const movements = ref(await api('/inventory/api/admin/movements').catch(() => []))
const reservations = ref(await api('/inventory/api/admin/reservations').catch(() => []))
const saving = ref(null)

const quantities = reactive(
  Object.fromEntries(
    products.map(product => [
      String(product.id),
      inventory.find(item => Number(item.productId) === Number(product.id))?.quantity ?? 0
    ])
  )
)

function statusOf(quantity) {
  if (Number(quantity) === 0) {
    return { color: 'error', label: 'Sold out' }
  }
  if (Number(quantity) <= 5) {
    return { color: 'warning', label: 'Low' }
  }
  return { color: 'success', label: 'In stock' }
}

function productName(productId) {
  return products.find(product => Number(product.id) === Number(productId))?.name || `product ${productId}`
}

async function saveStock(product) {
  saving.value = product.id
  try {
    const updated = await api(`/inventory/api/admin/inventory/${product.id}`, {
      method: 'PUT',
      body: { quantity: Number(quantities[String(product.id)]) }
    })
    quantities[String(product.id)] = updated.quantity
    movements.value = await api('/inventory/api/admin/movements').catch(() => movements.value)
    toast.add({ title: `Stock set to ${updated.quantity}`, color: 'success' })
  } catch (error) {
    toast.add({
      title: 'Could not update stock',
      description: error?.data?.message || 'Inventory service rejected the change.',
      color: 'error'
    })
  } finally {
    saving.value = null
  }
}

useHead({ title: 'Inventory' })
</script>

<template>
  <div>
    <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
      Inventory
    </h1>
    <p class="text-muted mt-1 mb-6">
      Checkout publishes OrderCreated. Inventory locks with Redis and reserves asynchronously.
    </p>

    <div class="overflow-x-auto rounded-xl border border-default bg-default">
      <table class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">Product</th>
            <th class="p-3 font-medium">On hand</th>
            <th class="p-3 font-medium">Status</th>
            <th class="p-3 font-medium" />
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="product in products" :key="product.id">
            <td class="p-3">
              <p class="font-medium">{{ product.name }}</p>
              <p class="text-xs text-muted">product {{ product.id }}</p>
            </td>
            <td class="p-3 w-36">
              <UInput v-model="quantities[String(product.id)]" type="number" min="0" class="w-28" />
            </td>
            <td class="p-3">
              <UBadge :color="statusOf(quantities[String(product.id)]).color" variant="subtle">
                {{ statusOf(quantities[String(product.id)]).label }}
              </UBadge>
            </td>
            <td class="p-3 text-right">
              <UButton size="sm" color="neutral" :loading="saving === product.id" @click="saveStock(product)">
                Update
              </UButton>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <h2 class="text-lg font-semibold mt-10 mb-3">Reservations</h2>
    <div v-if="!reservations.length" class="text-sm text-muted mb-8">
      No reservation records yet.
    </div>
    <div v-else class="overflow-x-auto rounded-xl border border-default bg-default mb-8">
      <table class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">Order</th>
            <th class="p-3 font-medium">Status</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="row in reservations" :key="row.orderId">
            <td class="p-3">#{{ row.orderId }}</td>
            <td class="p-3 capitalize">{{ row.status }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <h2 class="text-lg font-semibold mt-8 mb-3">Stock movements</h2>
    <div v-if="!movements.length" class="text-sm text-muted">
      No movements yet.
    </div>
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
            <td class="p-3 text-muted whitespace-nowrap">{{ new Date(row.createdAt).toLocaleString() }}</td>
            <td class="p-3">{{ productName(row.productId) }}</td>
            <td class="p-3 tabular-nums">{{ row.delta > 0 ? `+${row.delta}` : row.delta }}</td>
            <td class="p-3">{{ row.reason }}</td>
            <td class="p-3">{{ row.orderId ? `#${row.orderId}` : '—' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
