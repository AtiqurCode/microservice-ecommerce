<script setup>
definePageMeta({ middleware: 'auth' })

const { user, updateProfile } = useAuth()
const toast = useToast()
const name = ref(user.value?.name || '')
const phone = ref(user.value?.phone || '')
const address = ref(user.value?.address || '')
const error = ref('')
const busy = ref(false)

watch(user, (value) => {
  if (!value) {
    return
  }
  name.value = value.name || ''
  phone.value = value.phone || ''
  address.value = value.address || ''
}, { immediate: true })

async function submit() {
  busy.value = true
  error.value = ''
  try {
    await updateProfile({
      name: name.value,
      phone: phone.value || null,
      address: address.value || null
    })
    toast.add({ title: 'Profile saved', color: 'success' })
  } catch (err) {
    error.value = err?.data?.message || 'Could not save.'
  } finally {
    busy.value = false
  }
}

useHead({ title: 'Account' })
</script>

<template>
  <UContainer class="py-10 md:py-14 max-w-xl">
    <p class="text-xs uppercase tracking-[0.16em] text-muted">
      Account
    </p>
    <h1 class="text-3xl sm:text-4xl font-bold tracking-tight mt-2">
      Profile
    </h1>
    <p class="text-muted mt-2 mb-8">
      Name, phone, and shipping address. Password reset is on the login page.
    </p>

    <form class="space-y-4" @submit.prevent="submit">
      <UFormField label="Name">
        <UInput v-model="name" required size="lg" class="w-full" />
      </UFormField>
      <UFormField label="Email">
        <UInput :model-value="user?.email" disabled size="lg" class="w-full" />
      </UFormField>
      <UFormField label="Phone">
        <UInput v-model="phone" size="lg" class="w-full" />
      </UFormField>
      <UFormField label="Address">
        <UTextarea v-model="address" class="w-full" />
      </UFormField>
      <p v-if="error" class="text-sm text-error">
        {{ error }}
      </p>
      <UButton type="submit" size="lg" color="neutral" :loading="busy">
        Save
      </UButton>
    </form>
  </UContainer>
</template>
