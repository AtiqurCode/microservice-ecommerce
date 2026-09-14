<script setup>
const props = defineProps({
  modelValue: {
    type: Number,
    required: true
  },
  min: {
    type: Number,
    default: 1
  },
  max: {
    type: Number,
    default: 99
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue'])

function bump(delta) {
  const next = Math.min(props.max, Math.max(props.min, props.modelValue + delta))
  if (next !== props.modelValue) {
    emit('update:modelValue', next)
  }
}
</script>

<template>
  <div class="inline-flex items-center rounded-lg border border-default bg-default">
    <button
      type="button"
      class="flex h-11 w-11 items-center justify-center text-lg disabled:opacity-40"
      :disabled="disabled || modelValue <= min"
      aria-label="Decrease quantity"
      @click="bump(-1)"
    >
      −
    </button>
    <span class="min-w-8 text-center text-sm tabular-nums" aria-live="polite">
      {{ modelValue }}
    </span>
    <button
      type="button"
      class="flex h-11 w-11 items-center justify-center text-lg disabled:opacity-40"
      :disabled="disabled || modelValue >= max"
      aria-label="Increase quantity"
      @click="bump(1)"
    >
      +
    </button>
  </div>
</template>
