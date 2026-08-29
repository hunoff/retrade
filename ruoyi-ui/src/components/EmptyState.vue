<template>
  <div class="rt-empty">
    <div class="rt-empty__icon"></div>
    <p class="rt-empty__title">{{ title }}</p>
    <p v-if="desc" class="rt-empty__desc">{{ desc }}</p>
    <div v-if="$slots.default" class="rt-empty__extra">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '暂无内容' },
  desc: { type: String, default: '' }
})
</script>

<style scoped lang="scss">
.rt-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--rt-space-7) var(--rt-space-4);
  text-align: center;

  &__icon {
    width: 56px;
    height: 56px;
    margin-bottom: var(--rt-space-4);
    border: 2px dashed var(--rt-border-strong);
    border-radius: var(--rt-radius-lg);
    background: var(--rt-bg-surface-muted);
  }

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

  &__extra {
    margin-top: var(--rt-space-4);
  }
}
</style>
