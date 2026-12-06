<script setup>
const { register, user } = useAuth()
const { refresh } = useCart()
const name = ref('')
const email = ref('')
const password = ref('')
const passwordConfirmation = ref('')
const error = ref('')
const busy = ref(false)

if (user.value) {
  await navigateTo('/products')
}

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await register(name.value, email.value, password.value, passwordConfirmation.value)
    await refresh()
    await navigateTo('/products')
  } catch (err) {
    const errors = err?.data?.errors
    error.value = errors ? Object.values(errors).flat().join(' ') : (err?.data?.message || 'Could not create the account.')
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Create account' })
</script>

<template>
  <div class="grid lg:grid-cols-2 min-h-[calc(100vh-12rem)]">
    <div class="relative hidden lg:block">
      <img
        src="https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?auto=format&fit=crop&w=1400&q=80"
        alt=""
        class="absolute inset-0 h-full w-full object-cover"
      >
      <div class="absolute inset-0 bg-black/35" />
      <div class="absolute bottom-10 left-10 right-10 text-white">
        <p class="text-3xl font-bold tracking-tight">Join Northline.</p>
        <p class="mt-2 text-white/80">One account for bag, orders, and confirmation emails.</p>
      </div>
    </div>
    <div class="flex items-center">
      <div class="w-full max-w-md mx-auto px-6 py-12 md:py-16">
        <AppLogo class="size-8 mb-6" />
        <p class="text-xs uppercase tracking-[0.16em] text-muted">
          Account
        </p>
        <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mt-2">
          Create your account
        </h1>
        <p class="text-muted mt-2 mb-8">
          Checkout is faster once you’re in.
        </p>

        <form class="space-y-4" @submit.prevent="submit">
          <UFormField label="Name">
            <UInput
              v-model="name"
              autocomplete="name"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <UFormField label="Email">
            <UInput
              v-model="email"
              type="email"
              autocomplete="email"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <UFormField label="Password" hint="At least 8 characters">
            <UInput
              v-model="password"
              type="password"
              autocomplete="new-password"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <UFormField label="Confirm password">
            <UInput
              v-model="passwordConfirmation"
              type="password"
              autocomplete="new-password"
              size="lg"
              class="w-full"
            />
          </UFormField>
          <p v-if="error" class="text-sm text-error">
            {{ error }}
          </p>
          <UButton type="submit" size="lg" color="neutral" :loading="busy" block>
            Create account
          </UButton>
        </form>

        <p class="text-sm text-muted mt-6">
          Already have one?
          <NuxtLink to="/login" class="text-highlighted font-medium underline underline-offset-4">
            Log in
          </NuxtLink>
        </p>
      </div>
    </div>
  </div>
</template>
