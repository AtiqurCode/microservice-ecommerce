<script setup>
const { loadUser } = useAuth()
const { refresh } = useCart()

await loadUser()
await refresh()
</script>

<template>
  <UApp>
    <NuxtLayout>
      <NuxtPage />
    </NuxtLayout>
  </UApp>
</template>
