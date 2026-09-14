<script setup>
const route = useRoute()
const api = useApi()
const toast = useToast()
const { token } = useAuth()
const { add, refresh } = useCart()

const adding = ref(false)
const qty = ref(1)
const selectedVariant = reactive({})

const product = await api(`/products/api/products/${route.params.id}`)
const stock = await api(`/inventory/api/inventory/${route.params.id}`).catch(() => ({ quantity: 0 }))
const related = await api('/products/api/products', {
  query: { categoryId: product.categoryId }
}).catch(() => [])

for (const group of product.variants || []) {
  if (group?.name && group.options?.[0]) {
    selectedVariant[group.name] = group.options[0]
  }
}

const others = related.filter(item => item.id !== product.id).slice(0, 4)
const inStock = stock.quantity > 0
const lowStock = inStock && stock.quantity <= 5
const discount = salePercent(product.price, product.compareAtPrice)
const reviews = productReviews(product.id)
const shippingUntilFree = Math.max(0, FREE_SHIPPING_MIN - Number(product.price))

async function addToCart() {
  if (!token.value) {
    await navigateTo({ path: '/login', query: { redirect: route.fullPath } })
    return
  }

  adding.value = true
  try {
    await add(product.id, qty.value)
    toast.add({
      title: 'Added to bag',
      description: `${qty.value} × ${product.name}`,
      color: 'success',
      icon: 'i-lucide-shopping-bag'
    })
    await refresh()
  } catch (error) {
    toast.add({
      title: 'Could not add to bag',
      description: error?.data?.message || 'Try again in a moment.',
      color: 'error'
    })
  } finally {
    adding.value = false
  }
}

useHead({ title: product.name })
</script>

<template>
  <UContainer class="py-8 md:py-12">
    <nav class="text-sm text-muted mb-8 flex flex-wrap items-center gap-1">
      <NuxtLink to="/" class="hover:text-highlighted">
        Home
      </NuxtLink>
      <span>/</span>
      <NuxtLink to="/products" class="hover:text-highlighted">
        Shop
      </NuxtLink>
      <span>/</span>
      <NuxtLink :to="`/products?category=${product.categoryId}`" class="hover:text-highlighted">
        {{ product.categoryName }}
      </NuxtLink>
      <span>/</span>
      <span class="text-highlighted">{{ product.name }}</span>
    </nav>

    <div class="grid gap-10 lg:grid-cols-2 lg:gap-16">
      <div class="relative overflow-hidden rounded-2xl bg-elevated">
        <img
          :src="product.imageUrl"
          :alt="product.name"
          class="w-full aspect-square object-cover"
        >
        <UBadge
          v-if="discount"
          color="error"
          variant="solid"
          class="absolute top-4 left-4"
        >
          Save {{ discount }}%
        </UBadge>
      </div>

      <div class="lg:py-2">
        <p class="text-xs uppercase tracking-[0.16em] text-muted">
          {{ product.categoryName }}
        </p>
        <h1 class="text-3xl md:text-5xl font-bold tracking-tight mt-2 text-pretty">
          {{ product.name }}
        </h1>
        <div class="mt-3">
          <StarRating
            v-if="product.rating"
            :rating="product.rating"
            :count="product.reviewCount"
            size="md"
          />
        </div>
        <p class="mt-4 flex items-baseline gap-3">
          <span class="text-3xl font-semibold tabular-nums">{{ money(product.price) }}</span>
          <span v-if="discount" class="text-lg text-muted line-through tabular-nums">
            {{ money(product.compareAtPrice) }}
          </span>
        </p>
        <p class="text-muted mt-5 leading-relaxed">
          {{ product.description }}
        </p>

        <div class="mt-6">
          <UBadge v-if="!inStock" color="error" variant="subtle">
            Sold out
          </UBadge>
          <UBadge v-else-if="lowStock" color="warning" variant="subtle">
            Only {{ stock.quantity }} left
          </UBadge>
          <UBadge v-else color="success" variant="subtle">
            In stock · {{ stock.quantity }} available
          </UBadge>
        </div>

        <div class="mt-8">
          <div
            v-for="group in product.variants || []"
            :key="group.name"
            class="mb-4"
          >
            <p class="text-sm font-medium mb-2">{{ group.name }}</p>
            <div class="flex flex-wrap gap-2">
              <UButton
                v-for="option in group.options || []"
                :key="option"
                size="sm"
                color="neutral"
                :variant="selectedVariant[group.name] === option ? 'solid' : 'outline'"
                @click="selectedVariant[group.name] = option"
              >
                {{ option }}
              </UButton>
            </div>
          </div>
        </div>

        <div class="mt-8 flex flex-wrap items-center gap-4">
          <QtyControl
            v-model="qty"
            :max="Math.max(stock.quantity, 1)"
            :disabled="!inStock"
          />
          <UButton
            size="xl"
            color="neutral"
            class="min-w-48"
            :loading="adding"
            :disabled="!inStock"
            @click="addToCart"
          >
            {{ inStock ? 'Add to bag' : 'Sold out' }}
          </UButton>
        </div>

        <p v-if="shippingUntilFree > 0" class="text-sm text-muted mt-4">
          Add {{ money(shippingUntilFree) }} more for free shipping.
        </p>
        <p v-else class="text-sm text-muted mt-4">
          This item qualifies for free shipping on its own.
        </p>

        <UAccordion
          type="single"
          collapsible
          :items="[
            { label: 'Shipping', icon: 'i-lucide-truck', content: 'Ships in 2–4 business days after we confirm stock. Free on orders over $50. Tracking goes to your email.' },
            { label: 'Returns', icon: 'i-lucide-rotate-ccw', content: '30 days on unused items in original packaging. Inventory is held at checkout, not when you add to bag.' },
            { label: 'Details', icon: 'i-lucide-info', content: product.description }
          ]"
          class="mt-8"
        />
      </div>
    </div>

    <section class="mt-16 md:mt-20">
      <h2 class="text-2xl font-bold tracking-tight mb-6">
        Reviews
      </h2>
      <div class="grid gap-4 md:grid-cols-3">
        <article
          v-for="review in reviews"
          :key="review.title + review.name"
          class="rounded-xl border border-default p-5"
        >
          <StarRating :rating="review.rating" />
          <p class="font-semibold mt-3">
            {{ review.title }}
          </p>
          <p class="text-sm text-muted mt-2 leading-relaxed">
            {{ review.body }}
          </p>
          <p class="text-xs text-muted mt-4">
            {{ review.name }} · {{ review.date }}
          </p>
        </article>
      </div>
    </section>

    <section v-if="others.length" class="mt-16 md:mt-20">
      <h2 class="text-2xl font-bold tracking-tight mb-8">
        You may also like
      </h2>
      <div class="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
        <ProductCard
          v-for="item in others"
          :key="item.id"
          :product="item"
        />
      </div>
    </section>
  </UContainer>
</template>
