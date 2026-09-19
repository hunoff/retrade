import router from './router'
import { ElMessage } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isHttp, isPathMatch } from '@/utils/validate'
import { isRelogin } from '@/utils/request'
import { getC2cToken } from '@/utils/auth-c2c'
import useUserStore from '@/store/modules/user'
import useLockStore from '@/store/modules/lock'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

NProgress.configure({ showSpinner: false })

// 免登录白名单：RuoYi 后台登录/注册 + 闲转 C 端公开页面
// 说明：/publish、/orders、/messages 已改为「闲转 accessToken」受保护（见下方 C2C 守卫），
// 不再走此白名单的免登录放行；其鉴权在 router.beforeEach 顶部单独拦截。
const whiteList = [
  '/login',
  '/register',
  '/',
  '/product/*'
]

const isWhiteList = (path) => {
  return whiteList.some(pattern => isPathMatch(pattern, path))
}

// 闲转 C 端需要登录的路由（与 RuoYi 后台 token 隔离，单独校验 C2c-Token）
const c2cProtectedPaths = ['/publish', '/orders', '/messages']
const isC2cProtected = (path) =>
  c2cProtectedPaths.some(p => path === p || path.startsWith(p + '/'))

router.beforeEach(async (to, from) => {
  NProgress.start()
  // —— 闲转 C 端受保护路由：校验闲转 accessToken（与 RuoYi 后台 token 隔离）——
  if (isC2cProtected(to.path)) {
    if (!getC2cToken()) {
      NProgress.done()
      return { path: '/auth', query: { redirect: to.fullPath } }
    }
    to.meta.title && useSettingsStore().setTitle(to.meta.title)
    return true
  }
  // —— 以下为原 RuoYi 后台逻辑 ——
  if (getToken()) {
    to.meta.title && useSettingsStore().setTitle(to.meta.title)
    const isLock = useLockStore().isLock
    // 已登录时访问 /login：回到后台首页（/ 现在是 C 端首页，不能跳过去）
    if (to.path === '/login') {
      NProgress.done()
      return { path: '/index' }
    }
    if (isWhiteList(to.path)) {
      return true
    }
    if (isLock && to.path !== '/lock') {
      NProgress.done()
      return { path: '/lock' }
    }
    if (!isLock && to.path === '/lock') {
      NProgress.done()
      return { path: '/' }
    }
    if (useUserStore().roles.length === 0) {
      isRelogin.show = true
      try {
        // 拉取user_info信息
        await useUserStore().getInfo()
        isRelogin.show = false
        // 根据roles权限生成可访问的路由
        const accessRoutes = await usePermissionStore().generateRoutes()
        accessRoutes.forEach(route => {
          if (!isHttp(route.path)) {
            router.addRoute(route)
          }
        })
        // 重新导航到目标路由，确保动态路由已注册
        return { ...to, replace: true }
      } catch (err) {
        await useUserStore().logOut()
        ElMessage.error(err)
        return { path: '/index' }
      }
    }
    return true
  } else {
    // 没有token
    if (isWhiteList(to.path)) {
      // 在免登录白名单，直接进入
      return true
    }
    NProgress.done()
    return `/login?redirect=${to.fullPath}` // 否则全部重定向到登录页
  }
})

router.afterEach(() => {
  NProgress.done()
})
