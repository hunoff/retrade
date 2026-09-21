<template>
  <header class="rt-nav">
    <div class="rt-container rt-nav__inner">
      <router-link to="/" class="rt-nav__logo">闲转</router-link>

      <nav class="rt-nav__links">
        <router-link to="/" class="rt-nav__link">首页</router-link>
        <router-link to="/publish" class="rt-nav__link">发布</router-link>
        <router-link to="/orders" class="rt-nav__link">订单</router-link>
        <router-link to="/messages" class="rt-nav__link">消息</router-link>
        <router-link v-if="loggedIn" to="/profile" class="rt-nav__link">我的</router-link>
      </nav>

      <div class="rt-nav__actions">
        <template v-if="loggedIn">
          <el-dropdown trigger="click" @command="onCommand">
            <span class="rt-nav__user">
              {{ displayName }}
              <el-icon class="rt-nav__caret"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">我的主页</el-dropdown-item>
                <el-dropdown-item command="publish">发布商品</el-dropdown-item>
                <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                <el-dropdown-item command="messages">我的消息</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <router-link to="/auth" class="rt-nav__login">登录 / 注册</router-link>
          <el-button type="primary" @click="onPublish">免费发布</el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import useC2cUserStore from '@/store/modules/c2cUser'

const router = useRouter()
const c2cUser = useC2cUserStore()

const loggedIn = computed(() => !!c2cUser.token)
const displayName = computed(() => c2cUser.nickname || c2cUser.account || '我')

function onPublish() {
  if (!loggedIn.value) {
    router.push({ path: '/auth', query: { redirect: '/publish' } })
    return
  }
  router.push('/publish')
}

async function onCommand(cmd) {
  if (cmd === 'logout') {
    await c2cUser.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  } else if (cmd === 'publish') {
    onPublish()
  } else if (cmd === 'profile') {
    router.push('/profile')
  } else {
    router.push('/' + cmd)
  }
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

  &__user {
    display: inline-flex;
    align-items: center;
    gap: var(--rt-space-1);
    font-size: var(--rt-font-size-md);
    color: var(--rt-text-primary);
    cursor: pointer;
    user-select: none;

    &:hover {
      color: var(--rt-color-primary);
    }
  }

  &__caret {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &__login {
    font-size: var(--rt-font-size-md);
    color: var(--rt-text-secondary);

    &:hover {
      color: var(--rt-color-primary);
    }
  }
}
</style>
