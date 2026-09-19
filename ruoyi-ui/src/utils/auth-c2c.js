import Cookies from 'js-cookie'

// 闲转 C 端登录态存储：与 RuoYi 后台的 Admin-Token 完全隔离，
// 避免后台 / 前台登录态相互覆盖。
const TokenKey = 'C2c-Token'
// JWT 仅携带 memberId，不含用户名，故把登录名/昵称持久化到 cookie 供导航展示
const UserKey = 'C2c-User'

export function getC2cToken() {
  return Cookies.get(TokenKey)
}

export function setC2cToken(token) {
  return Cookies.set(TokenKey, token, { expires: 7 })
}

export function removeC2cToken() {
  return Cookies.remove(TokenKey)
}

export function getC2cUser() {
  const raw = Cookies.get(UserKey)
  if (!raw) return { account: '', nickname: '' }
  try {
    return JSON.parse(raw)
  } catch {
    return { account: raw, nickname: '' }
  }
}

export function setC2cUser(user) {
  return Cookies.set(UserKey, JSON.stringify(user || {}), { expires: 7 })
}

export function removeC2cUser() {
  return Cookies.remove(UserKey)
}
