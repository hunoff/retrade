import request from '@/utils/request-c2c'

// 闲转 C 端登录 / 注册 / 登出（/api/v1/auth/*）

export function c2cLogin(account, password) {
  return request({
    url: '/api/v1/auth/login',
    method: 'post',
    headers: { isToken: false },
    data: { account, password }
  })
}

export function c2cRegister(data) {
  return request({
    url: '/api/v1/auth/register',
    method: 'post',
    headers: { isToken: false },
    data
  })
}

export function c2cLogout() {
  return request({
    url: '/api/v1/auth/logout',
    method: 'post'
  })
}
