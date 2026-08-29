<template>
  <div class="rt-container rt-page">
    <section class="rt-card">
      <h1 class="rt-card__title">发现好物</h1>
      <p class="rt-card__desc">校园二手交易平台，闲置流转更省心。</p>
    </section>

    <section class="rt-card">
      <h2 class="rt-card__title">商品分类</h2>
      <EmptyState
        title="类目待接入"
        desc="将对接 GET /api/v1/categories（一二级类目树）" />
    </section>

    <section class="rt-card">
      <h2 class="rt-card__title">最新发布</h2>
      <EmptyState
        title="还没有商品"
        desc="将对接 GET /api/v1/products（仅返回已上架 status=2）" />
    </section>
  </div>
</template>

<script setup>
import EmptyState from '@/components/EmptyState.vue'
</script>

<style scoped lang="scss">
.rt-page {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-4);
}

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

  &__desc {
    margin: var(--rt-space-2) 0 0;
    font-size: var(--rt-font-size-sm);
    line-height: var(--rt-line-height);
    color: var(--rt-text-secondary);
  }
}
</style>
