<script setup>
const api = useApi()
const email = ref('')
const sent = ref(false)
const error = ref('')
const busy = ref(false)

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await api('/auth/api/forgot-password', {
      method: 'POST',
      body: { email: email.value }
    })
    sent.value = true
  } catch (err) {
    error.value = err?.data?.message || 'Could not send the reset email.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Forgot password' })
</script>

<template>
  <UContainer class="py-16 max-w-md">
    <h1 class="text-3xl font-bold tracking-tight">
      Reset password
    </h1>
    <p class="text-muted mt-2 mb-8">
      We’ll email a Laravel reset link. Check Mailpit at localhost:8025.
    </p>

    <UAlert
      v-if="sent"
      color="success"
      variant="subtle"
      title="If that email exists, a reset link is on the way."
    />

    <form v-else class="space-y-4" @submit.prevent="submit">
      <UFormField label="Email">
        <UInput v-model="email" type="email" required size="lg" class="w-full" />
      </UFormField>
      <p v-if="error" class="text-sm text-error">{{ error }}</p>
      <UButton type="submit" size="lg" color="neutral" :loading="busy" block>
        Send reset link
      </UButton>
    </form>

    <p class="text-sm text-muted mt-6">
      <NuxtLink to="/login" class="underline underline-offset-4">Back to login</NuxtLink>
    </p>
  </UContainer>
</template>
