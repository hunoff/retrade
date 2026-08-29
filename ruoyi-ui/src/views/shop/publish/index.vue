<template>
  <div class="rt-container">
    <section class="rt-card">
      <h1 class="rt-card__title">发布商品</h1>
      <EmptyState
        title="发布表单待接入"
        desc="将对接 POST /api/v1/products（≤9 图、成色、价格 > 0）与 POST /api/v1/products/{id}/images" />
    </section>
  </div>
</template>

<script setup>
import EmptyState from '@/components/EmptyState.vue'
</script>

<style scoped lang="scss">
.rt-card {
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-lg);
    line-height: var(--rt-line-height);
    color: var(--rt-text-primary);
  }
}
</style>
