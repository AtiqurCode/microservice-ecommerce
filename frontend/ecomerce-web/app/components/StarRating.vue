<script setup>
defineProps({
  rating: {
    type: Number,
    default: 0
  },
  count: {
    type: Number,
    default: 0
  },
  size: {
    type: String,
    default: 'sm'
  }
})
</script>

<template>
  <div class="inline-flex items-center gap-1.5" :aria-label="`${Number(rating).toFixed(1)} out of 5 stars`">
    <span class="inline-flex" aria-hidden="true">
      <UIcon
        v-for="n in 5"
        :key="n"
        name="i-lucide-star"
        :class="[
          size === 'md' ? 'size-4' : 'size-3.5',
          n <= Math.round(rating) ? 'text-amber-500 fill-amber-500' : 'text-muted/40'
        ]"
      />
    </span>
    <span class="text-xs text-muted tabular-nums">
      {{ Number(rating).toFixed(1) }}
      <template v-if="count">
        ({{ formatCount(count) }})
      </template>
    </span>
  </div>
</template>
