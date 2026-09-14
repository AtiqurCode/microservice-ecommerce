<script setup>
const route = useRoute()
const api = useApi()
const email = ref(String(route.query.email || ''))
const token = ref(String(route.query.token || ''))
const password = ref('')
const passwordConfirmation = ref('')
const error = ref('')
const done = ref(false)
const busy = ref(false)

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await api('/auth/api/reset-password', {
      method: 'POST',
      body: {
        email: email.value,
        token: token.value,
        password: password.value,
        password_confirmation: passwordConfirmation.value
      }
    })
    done.value = true
  } catch (err) {
    error.value = err?.data?.errors?.email?.[0] || err?.data?.message || 'Reset failed. Request a new link.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Set new password' })
</script>

<template>
  <UContainer class="py-16 max-w-md">
    <h1 class="text-3xl font-bold tracking-tight">
      New password
    </h1>
    <p class="text-muted mt-2 mb-8">
      Laravel password broker. Token comes from the email link.
    </p>

    <UAlert
      v-if="done"
      color="success"
      variant="subtle"
      title="Password updated."
      description="You can log in with the new password."
      class="mb-6"
    />

    <form v-if="!done" class="space-y-4" @submit.prevent="submit">
      <UFormField label="Email">
        <UInput v-model="email" type="email" required size="lg" class="w-full" />
      </UFormField>
      <UFormField label="New password">
        <UInput v-model="password" type="password" required size="lg" class="w-full" />
      </UFormField>
      <UFormField label="Confirm password">
        <UInput v-model="passwordConfirmation" type="password" required size="lg" class="w-full" />
      </UFormField>
      <p v-if="error" class="text-sm text-error">{{ error }}</p>
      <UButton type="submit" size="lg" color="neutral" :loading="busy" block>
        Update password
      </UButton>
    </form>

    <p class="text-sm text-muted mt-6">
      <NuxtLink to="/login" class="underline underline-offset-4">Log in</NuxtLink>
    </p>
  </UContainer>
</template>
