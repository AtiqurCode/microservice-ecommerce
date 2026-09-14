<template>
  <div class="min-h-screen flex flex-col">
    <ShopHeader />
    <UMain class="flex-1">
      <slot />
    </UMain>
    <ShopFooter />
  </div>
</template>
