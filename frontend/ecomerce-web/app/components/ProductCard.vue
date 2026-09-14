<script setup>
const props = defineProps({
  product: {
    type: Object,
    required: true
  },
  quantity: {
    type: Number,
    default: undefined
  }
})

const toast = useToast()
const { token } = useAuth()
const { add, refresh } = useCart()
const adding = ref(false)

const discount = computed(() => salePercent(props.product.price, props.product.compareAtPrice))
const soldOut = computed(() => props.quantity === 0)
const lowStock = computed(() => props.quantity !== undefined && props.quantity > 0 && props.quantity <= 5)

async function quickAdd() {
  if (soldOut.value) {
    return
  }

  if (!token.value) {
    await navigateTo({ path: '/login', query: { redirect: `/products/${props.product.id}` } })
    return
  }

  adding.value = true
  try {
    await add(props.product.id, 1)
    toast.add({
      title: 'Added to bag',
      description: props.product.name,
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
</script>

<template>
  <article class="group">
    <div class="relative overflow-hidden rounded-lg bg-elevated aspect-[4/5]">
      <NuxtLink :to="`/products/${product.id}`" class="absolute inset-0">
        <img
          :src="product.imageUrl"
          :alt="product.name"
          class="h-full w-full object-cover transition duration-500 group-hover:scale-[1.03] motion-reduce:transition-none motion-reduce:group-hover:scale-100"
          loading="lazy"
        >
      </NuxtLink>
      <div class="absolute top-3 left-3 z-10 flex flex-col gap-1">
        <UBadge v-if="soldOut" color="neutral" variant="solid" size="sm">
          Sold out
        </UBadge>
        <UBadge v-else-if="discount" color="error" variant="solid" size="sm">
          -{{ discount }}%
        </UBadge>
        <UBadge v-else-if="lowStock" color="warning" variant="subtle" size="sm">
          Low stock
        </UBadge>
      </div>
      <div class="absolute inset-x-3 bottom-3 z-10 translate-y-2 opacity-0 transition duration-200 group-hover:translate-y-0 group-hover:opacity-100 motion-reduce:translate-y-0 max-md:opacity-100 max-md:translate-y-0">
        <UButton
          block
          color="neutral"
          :loading="adding"
          :disabled="soldOut"
          @click="quickAdd"
        >
          {{ soldOut ? 'Sold out' : 'Add to bag' }}
        </UButton>
      </div>
    </div>
    <div class="mt-3 space-y-1">
      <p class="text-[11px] uppercase tracking-[0.14em] text-muted">
        {{ product.categoryName }}
      </p>
      <NuxtLink :to="`/products/${product.id}`" class="font-medium leading-snug hover:underline underline-offset-4">
        {{ product.name }}
      </NuxtLink>
      <StarRating
        v-if="product.rating"
        :rating="product.rating"
        :count="product.reviewCount"
      />
      <p class="text-sm flex items-baseline gap-2">
        <span class="font-semibold tabular-nums">{{ money(product.price) }}</span>
        <span
          v-if="discount"
          class="text-muted line-through tabular-nums"
        >
          {{ money(product.compareAtPrice) }}
        </span>
      </p>
    </div>
  </article>
</template>
