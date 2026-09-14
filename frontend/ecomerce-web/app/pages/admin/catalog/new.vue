<script setup>
definePageMeta({
  layout: 'admin',
  middleware: 'admin'
})

const api = useApi()
const toast = useToast()
const categories = await api('/products/api/categories').catch(() => [])

const form = reactive({
  name: '',
  description: '',
  price: 29,
  compareAtPrice: '',
  imageUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1200&q=80',
  categoryId: categories[0]?.id ? String(categories[0].id) : '',
  rating: 4.5,
  reviewCount: 0,
  quantity: 12,
  active: true,
  variantsJson: '[]'
})
const busy = ref(false)
const error = ref('')

async function submit() {
  busy.value = true
  error.value = ''
  try {
    const product = await api('/products/api/admin/products', {
      method: 'POST',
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
    await api(`/inventory/api/admin/inventory/${product.id}`, {
      method: 'PUT',
      body: { quantity: Number(form.quantity) }
    })
    toast.add({ title: 'Product created', color: 'success' })
    await navigateTo('/admin/catalog')
  } catch (err) {
    error.value = err?.data?.message || 'Could not create the product.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'New product' })
</script>

<template>
  <div class="max-w-xl">
    <NuxtLink to="/admin/catalog" class="text-sm text-muted hover:text-highlighted">
      ← Catalog
    </NuxtLink>
    <h1 class="text-2xl sm:text-3xl font-bold tracking-tight mt-3 mb-6">
      New product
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
      <UFormField label="Opening stock" hint="Written to the inventory service after the product is created.">
        <UInput v-model="form.quantity" type="number" min="0" />
      </UFormField>
      <UFormField label="Active">
        <UCheckbox v-model="form.active" label="Visible in the shop" />
      </UFormField>
      <UFormField label="Variants JSON" hint='e.g. [{"name":"Color","options":["Black","Walnut"]}]'>
        <UTextarea v-model="form.variantsJson" class="w-full font-mono text-sm" />
      </UFormField>
      <p v-if="error" class="text-sm text-error">{{ error }}</p>
      <UButton type="submit" color="neutral" :loading="busy">
        Create product
      </UButton>
    </form>
  </div>
</template>
