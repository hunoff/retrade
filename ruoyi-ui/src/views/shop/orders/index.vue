<template>
  <div class="rt-container">
    <section class="rt-card">
      <h1 class="rt-card__title">我的订单</h1>
      <EmptyState
        title="订单列表待接入"
        desc="M2 交易闭环：待付款 / 待发货 / 待收货 / 已完成 / 售后" />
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
