<script setup lang="ts">
withDefaults(defineProps<{
  width?: string
  height?: string
  radius?: string
}>(), {
  width: '100%',
  height: '16px',
  radius: '6px'
})
</script>

<template>
  <span
    class="skeleton-block"
    :style="{ width, height, borderRadius: radius }"
    aria-hidden="true"
  />
</template>

<style scoped>
.skeleton-block {
  display: block;
  max-width: 100%;
  background:
    linear-gradient(
      90deg,
      var(--color-surface-muted) 0%,
      color-mix(in srgb, var(--color-primary) 10%, var(--color-surface-muted)) 42%,
      var(--color-surface-muted) 78%
    );
  background-size: 220% 100%;
  animation: skeleton-shimmer 1.35s ease-in-out infinite;
}

@keyframes skeleton-shimmer {
  from {
    background-position: 120% 0;
  }

  to {
    background-position: -120% 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .skeleton-block {
    animation: none;
  }
}
</style>
