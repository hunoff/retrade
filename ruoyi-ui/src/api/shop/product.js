import request from '@/utils/request-c2c'

// 闲转 C 端商品相关接口（/api/v1/products、/api/v1/categories）

// 一二级类目树（公开）
export function listCategories() {
  return request({
    url: '/api/v1/categories',
    method: 'get',
    headers: { isToken: false }
  })
}

// 商品列表 + 筛选 + 排序（公开，仅返回已上架 status=2）
// params: { page, size, categoryId?, keyword?, minPrice?, maxPrice?, conditionLevel?, sellerId?, sort? }
// sort: newest(默认) / price_asc / price_desc / credit
export function listProducts(params) {
  return request({
    url: '/api/v1/products',
    method: 'get',
    params,
    headers: { isToken: false }
  })
}

// 发布商品
export function publishProduct(data) {
  return request({
    url: '/api/v1/products',
    method: 'post',
    data
  })
}

// 追加商品图片（multipart，param name = files，单张 ≤5MB，累计 ≤9 张）
export function uploadProductImages(id, files) {
  const formData = new FormData()
  files.forEach(f => formData.append('files', f))
  return request({
    url: `/api/v1/products/${id}/images`,
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 商品详情（公开，累加浏览量）GET /api/v1/products/{id}
export function getProduct(id) {
  return request({
    url: `/api/v1/products/${id}`,
    method: 'get',
    headers: { isToken: false }
  })
}

// 同类推荐（公开）GET /api/v1/products/{id}/related
export function getRelated(id) {
  return request({
    url: `/api/v1/products/${id}/related`,
    method: 'get',
    headers: { isToken: false }
  })
}

// 商品咨询列表（公开）GET /api/v1/products/{productId}/inquiries
export function listInquiries(productId) {
  return request({
    url: `/api/v1/products/${productId}/inquiries`,
    method: 'get',
    headers: { isToken: false }
  })
}

// 收藏商品（登录，幂等）POST /api/v1/products/{id}/favorite
export function favoriteProduct(id) {
  return request({
    url: `/api/v1/products/${id}/favorite`,
    method: 'post'
  })
}

// 取消收藏（登录，幂等）DELETE /api/v1/products/{id}/favorite
export function unfavoriteProduct(id) {
  return request({
    url: `/api/v1/products/${id}/favorite`,
    method: 'delete'
  })
}

// 发布商品咨询（登录）POST /api/v1/products/{productId}/inquiries  body: { content, parentId? }
export function postInquiry(productId, content, parentId) {
  return request({
    url: `/api/v1/products/${productId}/inquiries`,
    method: 'post',
    data: { content, parentId }
  })
}

// 卖家中心：我发布的商品（登录）GET /api/v1/products/mine  params: { page, size, status? }
// status: 0草稿/1待审核/2上架/3下架/4售罄/5封禁
export function myProducts(params) {
  return request({
    url: '/api/v1/products/mine',
    method: 'get',
    params
  })
}

// 编辑商品（仅本人）PUT /api/v1/products/{id}  data: ProductUpdateRequest（字段均可选）
export function updateProduct(id, data) {
  return request({
    url: `/api/v1/products/${id}`,
    method: 'put',
    data
  })
}

// 下架商品（仅本人）DELETE /api/v1/products/{id}
export function offShelfProduct(id) {
  return request({
    url: `/api/v1/products/${id}`,
    method: 'delete'
  })
}

// 重新上架（仅本人，仅已下架）PATCH /api/v1/products/{id}/relist
export function relistProduct(id) {
  return request({
    url: `/api/v1/products/${id}/relist`,
    method: 'patch'
  })
}
