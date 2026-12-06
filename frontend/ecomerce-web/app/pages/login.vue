<script setup>
const route = useRoute()
const { login, user } = useAuth()
const { refresh } = useCart()
const email = ref('demo@shop.test')
const password = ref('password')
const error = ref('')
const busy = ref(false)

if (user.value) {
  await navigateTo(safeRedirect(route.query.redirect))
}

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await login(email.value, password.value)
    await refresh()
    const fallback = user.value?.role === 'admin' ? '/admin' : '/products'
    await navigateTo(route.query.redirect ? safeRedirect(route.query.redirect) : fallback)
  } catch (err) {
    error.value = err?.data?.message || err?.data?.errors?.email?.[0] || 'Check your email and password.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Log in' })
</script>

<template>
  <div class="grid lg:grid-cols-2 min-h-[calc(100vh-12rem)]">
    <div class="relative hidden lg:block">
      <img
        src="https://images.unsplash.com/photo-1441984904996-e0b6ba687e04?auto=format&fit=crop&w=1400&q=80"
        alt=""
        class="absolute inset-0 h-full w-full object-cover"
      >
      <div class="absolute inset-0 bg-black/35" />
      <div class="absolute bottom-10 left-10 right-10 text-white">
        <p class="text-3xl font-bold tracking-tight">Welcome back.</p>
        <p class="mt-2 text-white/80">Your bag, orders, and restock alerts live here.</p>
      </div>
    </div>
    <div class="flex items-center">
      <div class="w-full max-w-md mx-auto px-6 py-12 md:py-16">
        <AppLogo class="size-8 mb-6" />
        <p class="text-xs uppercase tracking-[0.16em] text-muted">
          Account
        </p>
        <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mt-2">
          Sign in
        </h1>
        <p class="text-muted mt-2 mb-8">
          Pick up your bag and track orders.
        </p>

        <UAlert
          color="neutral"
          variant="subtle"
          icon="i-lucide-key-round"
          title="Demo accounts"
          description="Shopper demo@shop.test · Admin admin@northline.test · password on both"
          class="mb-6"
        />

        <form class="space-y-4" @submit.prevent="submit">
          <UFormField label="Email">
            <UInput
              v-model="email"
              type="email"
              autocomplete="email"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <UFormField label="Password">
            <UInput
              v-model="password"
              type="password"
              autocomplete="current-password"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <p v-if="error" class="text-sm text-error">
            {{ error }}
          </p>
          <UButton type="submit" size="lg" color="neutral" :loading="busy" block>
            Log in
          </UButton>
        </form>

        <p class="text-sm text-muted mt-4">
          <NuxtLink to="/forgot-password" class="underline underline-offset-4">
            Forgot password?
          </NuxtLink>
        </p>

        <p class="text-sm text-muted mt-6">
          New here?
          <NuxtLink to="/register" class="text-highlighted font-medium underline underline-offset-4">
            Create an account
          </NuxtLink>
        </p>
      </div>
    </div>
  </div>
</template>
