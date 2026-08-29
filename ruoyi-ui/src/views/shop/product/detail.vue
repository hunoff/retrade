<template>
  <div class="rt-container">
    <section class="rt-card">
      <p class="rt-card__hint">商品 ID：{{ productId }}</p>
      <EmptyState
        title="商品详情待接入"
        desc="将对接 GET /api/v1/products/{id}，展示图片、成色、卖家信用与同类推荐" />
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const productId = computed(() => route.params.id)
</script>

<style scoped lang="scss">
.rt-card {
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);

  &__hint {
    margin: 0 0 var(--rt-space-2);
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }
}
</style>
