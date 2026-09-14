<script setup>
const route = useRoute()
const api = useApi()

const selected = ref(String(route.query.category || ''))
const query = ref(String(route.query.q || ''))
const sort = ref('featured')
const categories = await api('/products/api/categories').catch(() => [])
const inventory = await api('/inventory/api/inventory').catch(() => [])
const products = ref([])
const loading = ref(true)

const stockById = computed(() => Object.fromEntries(inventory.map(item => [String(item.productId), item.quantity])))

async function loadProducts(showSkeleton = true) {
  if (showSkeleton) {
    loading.value = true
  }
  const params = {}
  if (selected.value) {
    params.categoryId = selected.value
  }
  const needle = query.value.trim()
  if (needle) {
    try {
      const hits = await api('/search/api/search', { query: { q: needle } })
      products.value = selected.value
        ? hits.filter(item => String(item.categoryId) === selected.value)
        : hits
      loading.value = false
      return
    } catch {
      params.q = needle
    }
  }
  products.value = await api('/products/api/products', { query: params }).catch(() => [])
  loading.value = false
}

const sorted = computed(() => {
  const list = [...products.value]
  if (sort.value === 'price-asc') {
    return list.sort((a, b) => Number(a.price) - Number(b.price))
  }
  if (sort.value === 'price-desc') {
    return list.sort((a, b) => Number(b.price) - Number(a.price))
  }
  if (sort.value === 'rating') {
    return list.sort((a, b) => (b.rating || 0) - (a.rating || 0))
  }
  return list
})

watch([selected, query], async () => {
  await loadProducts(false)
  await navigateTo({
    path: '/products',
    query: {
      ...(selected.value ? { category: selected.value } : {}),
      ...(query.value.trim() ? { q: query.value.trim() } : {})
    }
  }, { replace: true })
})

watch(() => route.query, (value) => {
  const nextCategory = String(value.category || '')
  const nextQuery = String(value.q || '')
  if (nextCategory !== selected.value) {
    selected.value = nextCategory
  }
  if (nextQuery !== query.value) {
    query.value = nextQuery
  }
})

await loadProducts()

const selectedName = computed(() => {
  if (query.value.trim()) {
    return `Results for “${query.value.trim()}”`
  }
  if (!selected.value) {
    return 'All products'
  }
  return categories.find(category => String(category.id) === selected.value)?.name || 'Products'
})

useHead({ title: selectedName })
</script>

<template>
  <UContainer class="py-10 md:py-12">
    <p class="text-xs uppercase tracking-[0.16em] text-muted">
      Catalog
    </p>
    <div class="mt-2 mb-8 flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 class="text-3xl sm:text-4xl font-bold tracking-tight">
          {{ selectedName }}
        </h1>
        <p class="text-muted mt-2">
          {{ products.length }} {{ products.length === 1 ? 'item' : 'items' }}
        </p>
      </div>
      <USelect
        v-model="sort"
        :items="[
          { label: 'Featured', value: 'featured' },
          { label: 'Price: low to high', value: 'price-asc' },
          { label: 'Price: high to low', value: 'price-desc' },
          { label: 'Top rated', value: 'rating' }
        ]"
        class="w-48"
        aria-label="Sort products"
      />
    </div>

    <div class="flex flex-wrap gap-2 mb-10">
      <UButton
        :color="selected === '' ? 'neutral' : 'neutral'"
        :variant="selected === '' ? 'solid' : 'outline'"
        @click="selected = ''"
      >
        All
      </UButton>
      <UButton
        v-for="category in categories"
        :key="category.id"
        :variant="selected === String(category.id) ? 'solid' : 'outline'"
        color="neutral"
        @click="selected = String(category.id)"
      >
        {{ category.name }}
      </UButton>
    </div>

    <div v-if="loading" class="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
      <div v-for="n in 8" :key="n">
        <USkeleton class="aspect-[4/5] rounded-lg" />
        <USkeleton class="h-4 w-24 mt-3" />
        <USkeleton class="h-4 w-40 mt-2" />
      </div>
    </div>

    <div v-else-if="sorted.length" class="grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-4">
      <ProductCard
        v-for="product in sorted"
        :key="product.id"
        :product="product"
        :quantity="stockById[String(product.id)]"
      />
    </div>

    <div v-else class="rounded-2xl border border-dashed border-default px-6 py-20 text-center">
      <UIcon name="i-lucide-search-x" class="size-8 mx-auto text-muted" />
      <p class="text-2xl font-semibold mt-4">
        No matches
      </p>
      <p class="text-muted mt-2">
        Try another search or browse the full catalog.
      </p>
      <UButton class="mt-6" color="neutral" @click="selected = ''; query = ''">
        Clear filters
      </UButton>
    </div>
  </UContainer>
</template>
