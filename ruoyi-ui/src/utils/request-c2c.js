import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getC2cToken,
  removeC2cToken,
  removeC2cUser
} from '@/utils/auth-c2c'

// 闲转 C 端专用 axios 实例。
// 后端统一响应结构 { code: 'A0000', msg, data }，与 RuoYi 后台的 code:200 区分开，
// 因此 C 端请求走独立实例，不污染后台 request.js 的拦截逻辑。
const service = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API,
  timeout: 15000
})

// request 拦截器：携带 Bearer 令牌
service.interceptors.request.use(
  config => {
    // 是否显式关闭 token（公开接口用 { headers: { isToken: false } }）
    const isToken = (config.headers || {}).isToken === false
    const token = getC2cToken()
    if (token && !isToken) {
      config.headers['Authorization'] = 'Bearer ' + token
    }
    return config
  },
  error => {
    console.log(error)
    return Promise.reject(error)
  }
)

// 统一处理「未登录 / 令牌失效」：清理本地登录态并引导重新登录。
// 后端 UNAUTHORIZED = A0002，HTTP 状态固定 401（见 ErrorCode.UNAUTHORIZED）。
// 注意：HTTP 401 属于 axios 的 error 分支，不会进入下面的 success 分支，
// 因此 success 分支(A0002) 与 error 分支(401) 都要调用本函数，避免用户卡在错误页。
function handleUnauthorized(msg) {
  removeC2cToken()
  removeC2cUser()
  const path = window.location.pathname
  if (!path.startsWith('/auth')) {
    ElMessageBox.confirm(msg || '登录状态已失效，请重新登录', '提示', {
      confirmButtonText: '去登录',
      cancelButtonText: '取消',
      type: 'warning'
    })
      .then(() => {
        window.location.href =
          '/auth?redirect=' +
          encodeURIComponent(window.location.pathname + window.location.search)
      })
      .catch(() => {})
  }
}

// response 拦截器：成功码固定为 A0000
service.interceptors.response.use(
  res => {
    const data = res.data || {}
    const code = data.code

    // C2C 成功
    if (code === 'A0000') {
      return res.data
    }

    const msg = data.msg || '请求失败，请稍后重试'

    // 未登录 / 令牌失效（业务码 A0002）：清理登录态并引导重新登录
    if (code === 'A0002') {
      handleUnauthorized(msg)
      return Promise.reject(new Error(msg))
    }

    ElMessage({ message: msg, type: 'error' })
    return Promise.reject(new Error(msg))
  },
  error => {
    console.log('err' + error)
    // HTTP 401（令牌缺失 / 过期 / 无效）与后端 A0002 同义，直接引导重新登录，
    // 不要再用通用 toast 提示「系统接口401异常」让用户卡在错误页。
    if (error.response && error.response.status === 401) {
      const body = error.response.data || {}
      handleUnauthorized(body.msg || '登录状态已失效，请重新登录')
      return Promise.reject(error)
    }
    let { message } = error
    if (message === 'Network Error') {
      message = '后端接口连接异常'
    } else if (message.includes('timeout')) {
      message = '系统接口请求超时'
    } else if (message.includes('Request failed with status code')) {
      message = '系统接口' + message.slice(-3) + '异常'
    }
    ElMessage({ message: message, type: 'error', duration: 5000 })
    return Promise.reject(error)
  }
)

export default service
