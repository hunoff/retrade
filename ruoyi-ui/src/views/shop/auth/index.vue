<template>
  <div class="rt-auth">
    <header class="rt-auth__bar">
      <router-link to="/" class="rt-auth__logo">闲转</router-link>
      <router-link to="/" class="rt-auth__back">返回首页</router-link>
    </header>

    <main class="rt-auth__main">
      <div class="rt-auth__card">
        <h1 class="rt-auth__title">欢迎来到闲转</h1>
        <p class="rt-auth__sub">登录后即可发布闲置、与买家沟通</p>

        <el-tabs v-model="activeTab" class="rt-auth__tabs">
          <el-tab-pane label="登录" name="login">
            <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top">
              <el-form-item label="账号 / 手机号 / 邮箱" prop="account">
                <el-input
                  v-model="loginForm.account"
                  placeholder="请输入账号"
                  size="large"
                  @keyup.enter="onLogin"
                />
              </el-form-item>
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  placeholder="请输入密码"
                  size="large"
                  show-password
                  @keyup.enter="onLogin"
                />
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="loginLoading"
                class="rt-auth__submit"
                @click="onLogin"
              >登 录</el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="注册" name="register">
            <el-form ref="regRef" :model="regForm" :rules="regRules" label-position="top">
              <el-form-item label="登录名（必填，唯一）" prop="username">
                <el-input v-model="regForm.username" placeholder="设置登录名" size="large" />
              </el-form-item>
              <el-form-item label="昵称（选填）" prop="nickname">
                <el-input v-model="regForm.nickname" placeholder="默认同登录名" size="large" />
              </el-form-item>
              <el-form-item label="手机号（选填）" prop="phone">
                <el-input v-model="regForm.phone" placeholder="选填" size="large" />
              </el-form-item>
              <el-form-item label="密码（≥6 位）" prop="password">
                <el-input
                  v-model="regForm.password"
                  type="password"
                  placeholder="设置密码"
                  size="large"
                  show-password
                />
              </el-form-item>
              <el-form-item label="确认密码" prop="confirm">
                <el-input
                  v-model="regForm.confirm"
                  type="password"
                  placeholder="再次输入密码"
                  size="large"
                  show-password
                />
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="regLoading"
                class="rt-auth__submit"
                @click="onRegister"
              >注 册 并 登 录</el-button>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import useC2cUserStore from '@/store/modules/c2cUser'

const route = useRoute()
const router = useRouter()
const c2cUser = useC2cUserStore()

const activeTab = ref('login')
const loginLoading = ref(false)
const regLoading = ref(false)

const loginForm = reactive({ account: '', password: '' })
const loginRules = {
  account: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const loginRef = ref()

const regForm = reactive({ username: '', nickname: '', phone: '', password: '', confirm: '' })
const regRules = {
  username: [
    { required: true, message: '请设置登录名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '登录名 3-20 位字母/数字/下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) =>
        value === regForm.password ? cb() : cb(new Error('两次密码不一致')),
      trigger: 'blur'
    }
  ]
}
const regRef = ref()

function goRedirect() {
  const redirect = route.query.redirect
  router.replace(redirect && String(redirect).startsWith('/') ? redirect : '/')
}

async function onLogin() {
  loginRef.value.validate(async valid => {
    if (!valid) return
    loginLoading.value = true
    try {
      await c2cUser.login({ account: loginForm.account.trim(), password: loginForm.password })
      ElMessage.success('登录成功')
      goRedirect()
    } catch (e) {
      // 错误已由拦截器提示
    } finally {
      loginLoading.value = false
    }
  })
}

async function onRegister() {
  regRef.value.validate(async valid => {
    if (!valid) return
    regLoading.value = true
    try {
      const payload = {
        username: regForm.username.trim(),
        password: regForm.password,
        nickname: regForm.nickname ? regForm.nickname.trim() : ''
      }
      if (regForm.phone) payload.phone = regForm.phone.trim()
      await c2cUser.register(payload)
      ElMessage.success('注册成功')
      goRedirect()
    } catch (e) {
      // 错误已由拦截器提示
    } finally {
      regLoading.value = false
    }
  })
}
</script>

<style scoped lang="scss">
.rt-auth {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--rt-bg-page);

  &__bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: var(--rt-nav-height);
    padding: 0 var(--rt-space-5);
    background: var(--rt-bg-surface);
    border-bottom: 1px solid var(--rt-border);
  }

  &__logo {
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-xl);
    color: var(--rt-color-primary);
    letter-spacing: 2px;
  }

  &__back {
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);
  }

  &__main {
    flex: 1 1 auto;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: var(--rt-space-7) var(--rt-space-4);
  }

  &__card {
    width: 100%;
    max-width: 420px;
    padding: var(--rt-space-6);
    background: var(--rt-bg-surface);
    border: 1px solid var(--rt-border);
    border-radius: var(--rt-radius-lg);
  }

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-2xl);
    color: var(--rt-text-primary);
  }

  &__sub {
    margin: var(--rt-space-2) 0 var(--rt-space-5);
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);
  }

  &__tabs {
    :deep(.el-tabs__header) {
      margin-bottom: var(--rt-space-5);
    }
  }

  &__submit {
    width: 100%;
    margin-top: var(--rt-space-2);
  }
}
</style>
