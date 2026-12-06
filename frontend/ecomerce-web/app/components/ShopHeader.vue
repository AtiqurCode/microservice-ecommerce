<script setup>
const route = useRoute()
const { user, logout } = useAuth()
const { count, refresh } = useCart()
const api = useApi()

const query = ref(String(route.query.q || ''))
const mobileSearch = ref(false)
const categories = ref([])

categories.value = await api('/products/api/categories').catch(() => [])

watch(() => route.query.q, (value) => {
  query.value = String(value || '')
})

async function onSearch() {
  mobileSearch.value = false
  await navigateTo({
    path: '/products',
    query: {
      ...(route.query.category ? { category: String(route.query.category) } : {}),
      ...(query.value.trim() ? { q: query.value.trim() } : {})
    }
  })
}

async function onLogout() {
  await logout()
  await refresh()
  await navigateTo('/')
}

const accountItems = computed(() => {
  if (user.value) {
    return [
      [{ label: user.value.name, slot: 'account' }],
      [
        { label: 'Account', to: '/account', icon: 'i-lucide-user-round' },
        { label: 'Orders', to: '/orders', icon: 'i-lucide-package' },
        { label: 'Bag', to: '/cart', icon: 'i-lucide-shopping-bag' },
        ...(user.value.role === 'admin'
          ? [{ label: 'Admin', to: '/admin', icon: 'i-lucide-layout-dashboard' }]
          : [])
      ],
      [{ label: 'Log out', icon: 'i-lucide-log-out', onSelect: onLogout }]
    ]
  }

  return [
    [
      { label: 'Log in', to: '/login', icon: 'i-lucide-log-in' },
      { label: 'Create account', to: '/register', icon: 'i-lucide-user-plus' }
    ]
  ]
})
</script>

<template>
  <div class="sticky top-0 z-40">
    <div class="bg-neutral-950 text-white">
      <p class="text-center text-[11px] sm:text-xs tracking-[0.12em] uppercase py-2 px-3">
        Free shipping over {{ money(FREE_SHIPPING_MIN) }} · 30-day returns · In-stock reserved at checkout
      </p>
    </div>

    <header class="border-b border-default bg-default/90 backdrop-blur-md">
      <UContainer class="flex items-center gap-3 h-16 sm:h-[4.25rem]">
        <UButton
          class="md:hidden"
          color="neutral"
          variant="ghost"
          square
          aria-label="Search"
          @click="mobileSearch = !mobileSearch"
        >
          <UIcon name="i-lucide-search" class="size-5" />
        </UButton>

        <NuxtLink to="/" class="shrink-0 mr-2 flex items-center gap-2">
          <AppLogo class="size-7 sm:size-8" />
          <span>
            <span class="block text-lg sm:text-xl font-bold tracking-[-0.04em] leading-none">Northline</span>
            <span class="hidden sm:block text-[10px] uppercase tracking-[0.22em] text-muted mt-0.5">Est. shop</span>
          </span>
        </NuxtLink>

        <form class="hidden md:flex flex-1 max-w-xl mx-auto" @submit.prevent="onSearch">
          <UInput
            v-model="query"
            icon="i-lucide-search"
            size="lg"
            placeholder="Search headphones, bags, home…"
            class="w-full"
            aria-label="Search products"
          />
        </form>

        <div class="ml-auto flex items-center gap-0.5 sm:gap-1">
          <UDropdownMenu :items="accountItems">
            <UButton color="neutral" variant="ghost" class="hidden sm:inline-flex">
              <UIcon name="i-lucide-user" class="size-5" />
              <span class="hidden lg:inline max-w-28 truncate">
                {{ user ? user.name.split(' ')[0] : 'Account' }}
              </span>
            </UButton>
          </UDropdownMenu>
          <UButton to="/login" color="neutral" variant="ghost" class="sm:hidden" aria-label="Account" square>
            <UIcon name="i-lucide-user" class="size-5" />
          </UButton>
          <UButton
            to="/cart"
            color="neutral"
            variant="ghost"
            class="relative"
            aria-label="Shopping bag"
          >
            <UIcon name="i-lucide-shopping-bag" class="size-5" />
            <span class="hidden lg:inline">Bag</span>
            <span
              v-if="count"
              class="absolute -top-0.5 -right-0.5 min-w-5 h-5 px-1 rounded-full bg-neutral-950 dark:bg-white text-white dark:text-neutral-950 text-[11px] leading-5 text-center font-medium"
            >
              {{ count }}
            </span>
          </UButton>
          <UColorModeButton />
        </div>
      </UContainer>

      <UContainer v-if="mobileSearch" class="pb-3 md:hidden">
        <form @submit.prevent="onSearch">
          <UInput
            v-model="query"
            icon="i-lucide-search"
            size="lg"
            placeholder="Search the shop"
            autofocus
            aria-label="Search products"
          />
        </form>
      </UContainer>

      <div class="border-t border-default hidden md:block">
        <UContainer class="flex items-center gap-6 h-11 text-sm">
          <NuxtLink
            to="/products"
            class="font-medium hover:text-primary"
            :class="route.path === '/products' && !route.query.category ? 'underline underline-offset-8' : ''"
          >
            All
          </NuxtLink>
          <NuxtLink
            v-for="category in categories"
            :key="category.id"
            :to="`/products?category=${category.id}`"
            class="text-muted hover:text-highlighted"
            :class="String(route.query.category) === String(category.id) ? 'text-highlighted font-medium underline underline-offset-8' : ''"
          >
            {{ category.name }}
          </NuxtLink>
          <NuxtLink
            v-if="user"
            to="/orders"
            class="ml-auto text-muted hover:text-highlighted"
          >
            Orders
          </NuxtLink>
          <NuxtLink
            v-if="user?.role === 'admin'"
            to="/admin"
            class="text-muted hover:text-highlighted"
            :class="!user ? 'ml-auto' : ''"
          >
            Admin
          </NuxtLink>
        </UContainer>
      </div>
    </header>
  </div>
</template>
