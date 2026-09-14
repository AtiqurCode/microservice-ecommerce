<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const toast = useToast()
const products = ref(await api('/products/api/admin/products').catch(() => []))
const saving = ref(null)

function payload(product, extras = {}) {
  return {
    name: product.name,
    description: product.description,
    price: Number(product.price),
    compareAtPrice: product.compareAtPrice ? Number(product.compareAtPrice) : null,
    imageUrl: product.imageUrl,
    categoryId: product.categoryId,
    rating: product.rating,
    reviewCount: product.reviewCount,
    active: product.active !== false,
    variants: product.variants || [],
    ...extras
  }
}

async function savePrice(product) {
  saving.value = product.id
  try {
    await api(`/products/api/admin/products/${product.id}`, {
      method: 'PUT',
      body: payload(product)
    })
    toast.add({ title: 'Price saved', color: 'success' })
  } catch (error) {
    toast.add({
      title: 'Could not save',
      description: error?.data?.message || 'Check the product service.',
      color: 'error'
    })
  } finally {
    saving.value = null
  }
}

async function toggleActive(product) {
  saving.value = product.id
  try {
    const updated = await api(`/products/api/admin/products/${product.id}`, {
      method: 'PUT',
      body: payload(product, { active: !product.active })
    })
    products.value = products.value.map(item => item.id === product.id ? updated : item)
    toast.add({ title: updated.active ? 'Activated' : 'Deactivated', color: 'success' })
  } catch (error) {
    toast.add({
      title: 'Could not update',
      description: error?.data?.message || 'Check the product service.',
      color: 'error'
    })
  } finally {
    saving.value = null
  }
}

useHead({ title: 'Catalog' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-end justify-between gap-4 mb-6">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight">
          Catalog
        </h1>
        <p class="text-muted mt-1">
          Product service owns names, copy, prices, variants, and active flag.
        </p>
      </div>
      <UButton to="/admin/catalog/new" color="neutral">
        New product
      </UButton>
    </div>

    <div class="overflow-x-auto rounded-xl border border-default bg-default">
      <table class="w-full text-sm">
        <thead class="text-left text-xs uppercase tracking-[0.12em] text-muted border-b border-default">
          <tr>
            <th class="p-3 font-medium">Product</th>
            <th class="p-3 font-medium">Category</th>
            <th class="p-3 font-medium w-32">Price</th>
            <th class="p-3 font-medium w-32">Compare at</th>
            <th class="p-3 font-medium">Active</th>
            <th class="p-3 font-medium" />
          </tr>
        </thead>
        <tbody class="divide-y divide-default">
          <tr v-for="product in products" :key="product.id">
            <td class="p-3">
              <div class="flex items-center gap-3 min-w-52">
                <img :src="product.imageUrl" :alt="product.name" class="size-12 rounded-lg object-cover">
                <div>
                  <p class="font-medium">{{ product.name }}</p>
                  <p class="text-xs text-muted">#{{ product.id }}</p>
                </div>
              </div>
            </td>
            <td class="p-3 text-muted">{{ product.categoryName }}</td>
            <td class="p-3">
              <UInput v-model="product.price" type="number" step="0.01" min="0" class="w-28" />
            </td>
            <td class="p-3">
              <UInput v-model="product.compareAtPrice" type="number" step="0.01" min="0" class="w-28" />
            </td>
            <td class="p-3">
              <UBadge :color="product.active ? 'success' : 'neutral'" variant="subtle">
                {{ product.active ? 'Live' : 'Hidden' }}
              </UBadge>
            </td>
            <td class="p-3 text-right whitespace-nowrap">
              <UButton size="sm" color="neutral" variant="outline" :loading="saving === product.id" @click="savePrice(product)">
                Save
              </UButton>
              <UButton size="sm" color="neutral" variant="ghost" :loading="saving === product.id" @click="toggleActive(product)">
                {{ product.active ? 'Deactivate' : 'Activate' }}
              </UButton>
              <UButton size="sm" color="neutral" variant="ghost" :to="`/admin/catalog/${product.id}`">
                Edit
              </UButton>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
