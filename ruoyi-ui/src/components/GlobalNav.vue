<template>
  <header class="rt-nav">
    <div class="rt-container rt-nav__inner">
      <router-link to="/" class="rt-nav__logo">闲转</router-link>

      <nav class="rt-nav__links">
        <router-link to="/" class="rt-nav__link">首页</router-link>
        <router-link to="/publish" class="rt-nav__link">发布</router-link>
        <router-link to="/orders" class="rt-nav__link">订单</router-link>
        <router-link to="/messages" class="rt-nav__link">消息</router-link>
      </nav>

      <div class="rt-nav__actions">
        <el-button type="primary" @click="onPublish">免费发布</el-button>
      </div>
    </div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function onPublish() {
  router.push('/publish')
}
</script>

<style scoped lang="scss">
.rt-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  height: var(--rt-nav-height);
  background: var(--rt-bg-surface);
  border-bottom: 1px solid var(--rt-border);

  &__inner {
    display: flex;
    align-items: center;
    height: 100%;
    gap: var(--rt-space-5);
  }

  &__logo {
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-xl);
    color: var(--rt-color-primary);
    letter-spacing: 2px;
  }

  &__links {
    display: flex;
    align-items: center;
    gap: var(--rt-space-5);
    margin-right: auto;
  }

  &__link {
    font-size: var(--rt-font-size-md);
    color: var(--rt-text-secondary);
    transition: color 0.15s;

    &:hover {
      color: var(--rt-color-primary);
    }

    &.router-link-exact-active {
      color: var(--rt-color-primary);
    }
  }
}
</style>
