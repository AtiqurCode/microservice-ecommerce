<script setup>
const api = useApi()
const products = await api('/products/api/products').catch(() => [])
const categories = await api('/products/api/categories').catch(() => [])
const inventory = await api('/inventory/api/inventory').catch(() => [])

const stockById = Object.fromEntries(inventory.map(item => [String(item.productId), item.quantity]))
const featured = products.slice(0, 8)
const sale = products.filter(product => salePercent(product.price, product.compareAtPrice) > 0).slice(0, 4)
const bestsellers = [...products].sort((a, b) => (b.reviewCount || 0) - (a.reviewCount || 0)).slice(0, 4)

useHead({ title: 'Shop everyday essentials' })
</script>

<template>
  <div>
    <section class="relative">
      <img
        src="https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=2000&q=80"
        alt="Northline store interior"
        class="h-[78vh] min-h-[480px] w-full object-cover"
      >
      <div class="absolute inset-0 bg-gradient-to-r from-black/75 via-black/40 to-black/15" />
      <div class="absolute inset-0 flex items-center">
        <UContainer>
          <p class="text-white/70 text-xs uppercase tracking-[0.22em]">
            Fall drop · In stock now
          </p>
          <h1 class="mt-4 text-white text-4xl sm:text-5xl md:text-7xl font-bold tracking-[-0.05em] max-w-2xl text-pretty leading-[0.95]">
            Built for the week. Priced for real life.
          </h1>
          <p class="mt-5 max-w-md text-white/80 text-base sm:text-lg leading-relaxed">
            Headphones, bags, home objects, and the small kit you actually carry. Live inventory — if it’s here, you can check out.
          </p>
          <div class="mt-8 flex flex-wrap gap-3">
            <UButton to="/products" size="xl" color="neutral" class="bg-white text-neutral-950 hover:bg-white/90">
              Shop all
            </UButton>
            <UButton
              v-if="sale.length"
              to="/products"
              size="xl"
              color="neutral"
              variant="outline"
              class="text-white border-white/40 hover:bg-white/10"
            >
              View sale
            </UButton>
          </div>
        </UContainer>
      </div>
    </section>

    <UContainer class="py-6 grid grid-cols-2 lg:grid-cols-4 gap-px bg-default">
      <div class="flex items-center gap-3 py-4 pr-4">
        <UIcon name="i-lucide-truck" class="size-5 shrink-0" />
        <div>
          <p class="text-sm font-medium">Free shipping</p>
          <p class="text-xs text-muted">On orders over {{ money(FREE_SHIPPING_MIN) }}</p>
        </div>
      </div>
      <div class="flex items-center gap-3 py-4 pr-4">
        <UIcon name="i-lucide-rotate-ccw" class="size-5 shrink-0" />
        <div>
          <p class="text-sm font-medium">30-day returns</p>
          <p class="text-xs text-muted">Unused items, original packing</p>
        </div>
      </div>
      <div class="flex items-center gap-3 py-4 pr-4">
        <UIcon name="i-lucide-package-check" class="size-5 shrink-0" />
        <div>
          <p class="text-sm font-medium">Real stock</p>
          <p class="text-xs text-muted">Reserved when you place the order</p>
        </div>
      </div>
      <div class="flex items-center gap-3 py-4">
        <UIcon name="i-lucide-mail" class="size-5 shrink-0" />
        <div>
          <p class="text-sm font-medium">Instant receipt</p>
          <p class="text-xs text-muted">Confirmation emailed on checkout</p>
        </div>
      </div>
    </UContainer>

    <UContainer class="py-12 md:py-16">
      <div class="flex items-end justify-between gap-4 mb-8">
        <div>
          <p class="text-xs uppercase tracking-[0.16em] text-muted">Shop by category</p>
          <h2 class="text-3xl font-bold tracking-tight mt-1">Find your aisle</h2>
        </div>
      </div>
      <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <NuxtLink
          v-for="category in categories"
          :key="category.id"
          :to="`/products?category=${category.id}`"
          class="group relative overflow-hidden rounded-xl aspect-[4/5] sm:aspect-[3/4]"
        >
          <img
            :src="CATEGORY_IMAGES[category.name] || products[0]?.imageUrl"
            :alt="category.name"
            class="absolute inset-0 h-full w-full object-cover transition duration-500 group-hover:scale-105"
          >
          <div class="absolute inset-0 bg-gradient-to-t from-black/70 via-black/15 to-transparent" />
          <div class="absolute inset-x-0 bottom-0 p-5 text-white">
            <p class="text-xl font-semibold">{{ category.name }}</p>
            <p class="text-sm text-white/80 mt-1">Shop {{ category.name.toLowerCase() }} →</p>
          </div>
        </NuxtLink>
      </div>
    </UContainer>

    <section v-if="sale.length" class="bg-elevated/60 py-12 md:py-16">
      <UContainer>
        <div class="flex items-end justify-between gap-4 mb-8">
          <div>
            <p class="text-xs uppercase tracking-[0.16em] text-error">Limited time</p>
            <h2 class="text-3xl font-bold tracking-tight mt-1">On sale</h2>
          </div>
          <UButton to="/products" variant="ghost" color="neutral" trailing-icon="i-lucide-arrow-right">
            See all
          </UButton>
        </div>
        <div class="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
          <ProductCard
            v-for="product in sale"
            :key="product.id"
            :product="product"
            :quantity="stockById[String(product.id)]"
          />
        </div>
      </UContainer>
    </section>

    <UContainer class="py-12 md:py-16">
      <div class="flex items-end justify-between gap-4 mb-8">
        <div>
          <p class="text-xs uppercase tracking-[0.16em] text-muted">Staff + customers</p>
          <h2 class="text-3xl font-bold tracking-tight mt-1">Trending now</h2>
        </div>
        <UButton to="/products" variant="ghost" color="neutral" trailing-icon="i-lucide-arrow-right">
          Shop the catalog
        </UButton>
      </div>
      <div class="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
        <ProductCard
          v-for="product in featured"
          :key="product.id"
          :product="product"
          :quantity="stockById[String(product.id)]"
        />
      </div>
    </UContainer>

    <section class="relative">
      <img
        src="https://images.unsplash.com/photo-1493663284031-b7e3aefcae8e?auto=format&fit=crop&w=2000&q=80"
        alt="Living space with Northline home objects"
        class="h-[420px] w-full object-cover"
      >
      <div class="absolute inset-0 bg-black/45" />
      <div class="absolute inset-0 flex items-center">
        <UContainer class="text-white max-w-3xl">
          <p class="text-xs uppercase tracking-[0.2em] text-white/70">Home collection</p>
          <h2 class="text-4xl sm:text-5xl font-bold tracking-tight mt-3">Quiet rooms. Better objects.</h2>
          <p class="mt-4 text-white/80 max-w-lg">Lamps, linen, stoneware — pieces that disappear into a space and still earn their keep.</p>
          <UButton
            class="mt-6 bg-white text-neutral-950 hover:bg-white/90"
            color="neutral"
            :to="categories.find(c => c.name === 'Home') ? `/products?category=${categories.find(c => c.name === 'Home').id}` : '/products'"
          >
            Shop home
          </UButton>
        </UContainer>
      </div>
    </section>

    <UContainer class="py-12 md:py-16">
      <div class="flex items-end justify-between gap-4 mb-8">
        <div>
          <p class="text-xs uppercase tracking-[0.16em] text-muted">Most reviewed</p>
          <h2 class="text-3xl font-bold tracking-tight mt-1">Bestsellers</h2>
        </div>
      </div>
      <div class="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
        <ProductCard
          v-for="product in bestsellers"
          :key="product.id"
          :product="product"
          :quantity="stockById[String(product.id)]"
        />
      </div>
    </UContainer>
  </div>
</template>
