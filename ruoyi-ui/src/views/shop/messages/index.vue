<template>
  <div class="rt-container">
    <section class="rt-card">
      <h1 class="rt-card__title">消息</h1>
      <EmptyState
        title="消息中心待接入"
        desc="M3：商品咨询（公开可溯）与实时私信（WebSocket）" />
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
