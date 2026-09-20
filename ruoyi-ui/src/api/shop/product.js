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
