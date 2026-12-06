<script setup>
const email = ref('')
const toast = useToast()

function subscribe() {
  if (!email.value.includes('@')) {
    toast.add({ title: 'Enter a valid email', color: 'error' })
    return
  }
  toast.add({
    title: 'You’re on the list',
    description: 'New drops and restocks go out weekly.',
    color: 'success',
    icon: 'i-lucide-mail'
  })
  email.value = ''
}
</script>

<template>
  <footer class="mt-auto border-t border-default bg-elevated/40">
    <UContainer class="py-14 grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
      <div>
        <p class="flex items-center gap-2 text-xl font-bold tracking-[-0.04em]">
          <AppLogo class="size-6" />
          Northline
        </p>
        <p class="mt-3 text-sm text-muted leading-relaxed max-w-xs">
          Everyday objects with real stock counts. Audio, wearables, home, and the small things that actually get used.
        </p>
      </div>
      <div>
        <p class="text-xs font-semibold uppercase tracking-[0.16em] mb-4">
          Shop
        </p>
        <ul class="space-y-2.5 text-sm">
          <li>
            <NuxtLink to="/products" class="hover:underline underline-offset-4">
              All products
            </NuxtLink>
          </li>
          <li>
            <NuxtLink to="/cart" class="hover:underline underline-offset-4">
              Shopping bag
            </NuxtLink>
          </li>
          <li>
            <NuxtLink to="/orders" class="hover:underline underline-offset-4">
              Order tracking
            </NuxtLink>
          </li>
        </ul>
      </div>
      <div>
        <p class="text-xs font-semibold uppercase tracking-[0.16em] mb-4">
          Help
        </p>
        <ul class="space-y-2.5 text-sm text-muted">
          <li>Free shipping over {{ money(FREE_SHIPPING_MIN) }}</li>
          <li>Ships in 2–4 business days</li>
          <li>30-day returns on unused items</li>
          <li>shop@ecommerce.local</li>
        </ul>
      </div>
      <div>
        <p class="text-xs font-semibold uppercase tracking-[0.16em] mb-4">
          Newsletter
        </p>
        <p class="text-sm text-muted mb-3">
          Restocks, not spam.
        </p>
        <form class="flex gap-2" @submit.prevent="subscribe">
          <UInput
            v-model="email"
            type="email"
            placeholder="Email address"
            class="flex-1"
            aria-label="Email address"
          />
          <UButton type="submit" color="neutral">
            Join
          </UButton>
        </form>
      </div>
    </UContainer>
    <div class="border-t border-default">
      <UContainer class="py-4 text-xs text-muted flex flex-wrap justify-between gap-2">
        <span>© {{ new Date().getFullYear() }} Northline. All rights reserved.</span>
        <span class="inline-flex items-center gap-4">
          <span class="inline-flex items-center gap-1">
            <UIcon name="i-lucide-shield-check" class="size-3.5" />
            Secure checkout
          </span>
          <span class="inline-flex items-center gap-1">
            <UIcon name="i-lucide-truck" class="size-3.5" />
            Tracked shipping
          </span>
        </span>
      </UContainer>
    </div>
  </footer>
</template>
