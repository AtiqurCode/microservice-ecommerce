<script setup>
const route = useRoute()
const { user, logout } = useAuth()

const links = [
  { label: 'Overview', to: '/admin', icon: 'i-lucide-layout-dashboard', exact: true },
  { label: 'Catalog', to: '/admin/catalog', icon: 'i-lucide-tags' },
  { label: 'Inventory', to: '/admin/inventory', icon: 'i-lucide-warehouse' },
  { label: 'Orders', to: '/admin/orders', icon: 'i-lucide-package' }
]

async function onLogout() {
  await logout()
  await navigateTo('/login')
}
</script>

<template>
  <div class="min-h-screen bg-elevated/40">
    <div class="flex min-h-screen">
      <aside class="hidden md:flex w-60 shrink-0 flex-col border-r border-default bg-default">
        <div class="h-16 px-5 flex items-center border-b border-default">
          <NuxtLink to="/admin" class="flex items-center gap-2 font-bold tracking-tight">
            <AppLogo class="size-5" />
            Northline Admin
          </NuxtLink>
        </div>
        <nav class="p-3 space-y-1">
          <NuxtLink
            v-for="link in links"
            :key="link.to"
            :to="link.to"
            class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm hover:bg-elevated"
            :class="(link.exact ? route.path === link.to : route.path.startsWith(link.to)) ? 'bg-elevated font-medium' : 'text-muted'"
          >
            <UIcon :name="link.icon" class="size-4" />
            {{ link.label }}
          </NuxtLink>
        </nav>
        <div class="mt-auto p-3 border-t border-default">
          <NuxtLink to="/" class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-muted hover:bg-elevated">
            <UIcon name="i-lucide-store" class="size-4" />
            View shop
          </NuxtLink>
        </div>
      </aside>

      <div class="flex-1 min-w-0 flex flex-col">
        <header class="h-16 border-b border-default bg-default flex items-center justify-between gap-3 px-4 sm:px-6">
          <div class="flex md:hidden items-center gap-2 overflow-x-auto">
            <NuxtLink
              v-for="link in links"
              :key="link.to"
              :to="link.to"
              class="text-sm whitespace-nowrap px-2 py-1"
              :class="(link.exact ? route.path === link.to : route.path.startsWith(link.to)) ? 'font-medium' : 'text-muted'"
            >
              {{ link.label }}
            </NuxtLink>
          </div>
          <p class="text-sm text-muted hidden md:block">
            Catalog, stock, and orders — each owned by its service.
          </p>
          <div class="flex items-center gap-2 ml-auto">
            <span class="text-sm max-w-40 truncate">{{ user?.name }}</span>
            <UButton color="neutral" variant="outline" size="sm" @click="onLogout">
              Log out
            </UButton>
          </div>
        </header>
        <main class="flex-1 p-4 sm:p-8">
          <slot />
        </main>
      </div>
    </div>
  </div>
</template>
