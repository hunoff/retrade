<template>
  <div class="rt-shop">
    <GlobalNav />

    <main class="rt-shop__main">
      <router-view v-slot="{ Component }">
        <component :is="Component" />
      </router-view>
    </main>

    <footer class="rt-shop__footer">
      <div class="rt-container">闲转 · 二手交易平台 · 仅用于学习演示</div>
    </footer>
  </div>
</template>

<script setup>
import GlobalNav from '@/components/GlobalNav.vue'
</script>

<style scoped lang="scss">
.rt-shop {
  display: flex;
  flex-direction: column;
  min-height: 100%;
  background: var(--rt-bg-page);

  &__main {
    flex: 1 1 auto;
    padding: var(--rt-space-5) 0 var(--rt-space-7);
  }

  &__footer {
    padding: var(--rt-space-5) 0;
    border-top: 1px solid var(--rt-border);
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
    text-align: center;
  }
}
</style>
