import request from '@/utils/request-c2c'

// 闲转 C 端用户资料（/api/v1/users）

// 当前用户资料 GET /api/v1/users/me（含 nickname/avatar/intro/creditScore/role/createdAt）
export function getProfile() {
  return request({
    url: '/api/v1/users/me',
    method: 'get'
  })
}

// 更新资料 PATCH /api/v1/users/me  body: { nickname?, intro?, avatar? }
export function updateProfile(data) {
  return request({
    url: '/api/v1/users/me',
    method: 'patch',
    data
  })
}

// 上传头像 POST /api/v1/users/avatar（form-data，字段名 file）
export function uploadAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/api/v1/users/avatar',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 收货地址列表 GET /api/v1/users/addresses
export function listAddresses() {
  return request({
    url: '/api/v1/users/addresses',
    method: 'get'
  })
}

// 新增收货地址 POST /api/v1/users/addresses
// body: { receiver, phone, province, city, district, detail, isDefault? }
export function createAddress(data) {
  return request({
    url: '/api/v1/users/addresses',
    method: 'post',
    data
  })
}
