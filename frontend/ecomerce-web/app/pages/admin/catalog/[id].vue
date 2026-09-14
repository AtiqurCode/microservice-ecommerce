<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const route = useRoute()
const api = useApi()
const toast = useToast()
const categories = await api('/products/api/categories').catch(() => [])
const catalog = await api('/products/api/admin/products').catch(() => [])
const product = catalog.find(item => String(item.id) === String(route.params.id))
if (!product) {
  throw createError({ statusCode: 404, statusMessage: 'Product not found' })
}
const stock = await api(`/inventory/api/inventory/${route.params.id}`).catch(() => ({ quantity: 0 }))

const form = reactive({
  name: product.name,
  description: product.description,
  price: product.price,
  compareAtPrice: product.compareAtPrice ?? '',
  imageUrl: product.imageUrl,
  categoryId: String(product.categoryId),
  rating: product.rating ?? 0,
  reviewCount: product.reviewCount ?? 0,
  quantity: stock.quantity ?? 0,
  active: product.active !== false,
  variantsJson: JSON.stringify(product.variants || [], null, 2)
})
const busy = ref(false)
const removing = ref(false)
const error = ref('')

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await api(`/products/api/admin/products/${route.params.id}`, {
      method: 'PUT',
      body: {
        name: form.name,
        description: form.description,
        price: Number(form.price),
        compareAtPrice: form.compareAtPrice === '' ? null : Number(form.compareAtPrice),
        imageUrl: form.imageUrl,
        categoryId: Number(form.categoryId),
        rating: Number(form.rating),
        reviewCount: Number(form.reviewCount),
        active: form.active,
        variants: JSON.parse(form.variantsJson || '[]')
      }
    })
    await api(`/inventory/api/admin/inventory/${route.params.id}`, {
      method: 'PUT',
      body: { quantity: Number(form.quantity) }
    })
    toast.add({ title: 'Saved', color: 'success' })
    await navigateTo('/admin/catalog')
  } catch (err) {
    error.value = err?.data?.message || 'Could not save.'
  } finally {
    busy.value = false
  }
}

async function remove() {
  if (!confirm('Delete this product from the catalog?')) {
    return
  }
  removing.value = true
  try {
    await api(`/inventory/api/admin/inventory/${route.params.id}`, { method: 'DELETE' }).catch(() => null)
    await api(`/products/api/admin/products/${route.params.id}`, { method: 'DELETE' })
    toast.add({ title: 'Deleted', color: 'success' })
    await navigateTo('/admin/catalog')
  } catch (err) {
    error.value = err?.data?.message || 'Could not delete.'
  } finally {
    removing.value = false
  }
}

useHead({ title: product.name })
</script>

<template>
  <div class="max-w-xl">
    <NuxtLink to="/admin/catalog" class="text-sm text-muted hover:text-highlighted">
      ← Catalog
    </NuxtLink>
    <h1 class="text-2xl sm:text-3xl font-bold tracking-tight mt-3 mb-6">
      Edit product
    </h1>
    <form class="space-y-4" @submit.prevent="submit">
      <UFormField label="Name">
        <UInput v-model="form.name" required class="w-full" />
      </UFormField>
      <UFormField label="Description">
        <UTextarea v-model="form.description" class="w-full" />
      </UFormField>
      <div class="grid grid-cols-2 gap-4">
        <UFormField label="Price">
          <UInput v-model="form.price" type="number" step="0.01" min="0" required />
        </UFormField>
        <UFormField label="Compare at">
          <UInput v-model="form.compareAtPrice" type="number" step="0.01" min="0" />
        </UFormField>
      </div>
      <UFormField label="Category">
        <USelect
          v-model="form.categoryId"
          :items="categories.map(category => ({ label: category.name, value: String(category.id) }))"
          class="w-full"
        />
      </UFormField>
      <UFormField label="Image URL">
        <UInput v-model="form.imageUrl" required class="w-full" />
      </UFormField>
      <div class="grid grid-cols-2 gap-4">
        <UFormField label="Rating">
          <UInput v-model="form.rating" type="number" step="0.1" min="0" max="5" />
        </UFormField>
        <UFormField label="On-hand stock">
          <UInput v-model="form.quantity" type="number" min="0" />
        </UFormField>
      </div>
      <UFormField label="Active">
        <UCheckbox v-model="form.active" label="Visible in the shop" />
      </UFormField>
      <UFormField label="Variants JSON">
        <UTextarea v-model="form.variantsJson" class="w-full font-mono text-sm" />
      </UFormField>
      <p v-if="error" class="text-sm text-error">{{ error }}</p>
      <div class="flex flex-wrap gap-2">
        <UButton type="submit" color="neutral" :loading="busy">
          Save
        </UButton>
        <UButton color="error" variant="outline" :loading="removing" @click="remove">
          Delete
        </UButton>
      </div>
    </form>
  </div>
</template>
