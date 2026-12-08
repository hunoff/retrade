// k6 读链路缓存收益量化脚本
// 用法（缓存 ON）:
//   k6 run -e BASE_URL=http://localhost:8081 -e RUN=on --summary-export=/tmp/k6-on.json scripts/k6-product-cache.js
// 用法（缓存 OFF，需后端以 RETRADE_CACHE_PRODUCT_*_ENABLED=false 启动）:
//   k6 run -e BASE_URL=http://localhost:8081 -e RUN=off --summary-export=/tmp/k6-off.json scripts/k6-product-cache.js
//
// 设计说明：
//   - 80% 流量打在固定一组上架商品详情 /api/v1/products/{id}（命中 cache-aside 后绕开 VO 组装 + 相关推荐查询）
//   - 20% 流量打在固定列表查询 /api/v1/products?...（命中列表缓存）
//   - 固定 key 集合 => 稳态下几乎全为缓存命中，最能体现 cache-aside 对 DB 的卸载收益
//   - 注意：detail 接口每次仍自增 viewCount（DB UPDATE），故缓存节省的是更重的 VO 组装 + related 查询，并非全部 DB 压力

import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8081';
const RUN = __ENV.RUN || 'on';

// 观测到的上架商品 id（status=2）
const DETAIL_IDS = [1, 42, 43, 44, 45, 46, 47, 48, 49, 50];
const LIST_Q = 'pageNum=1&pageSize=20&sort=latest';

export const options = {
  scenarios: {
    read_mix: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 200 }, // 爬坡
        { duration: '90s', target: 200 }, // 稳态高压（缓存命中）
        { duration: '10s', target: 0 },   // 退坡
      ],
      exec: 'readMix',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.02'],
  },
  tags: { run: RUN },
};

export function readMix() {
  const r = Math.random();
  let res;
  if (r < 0.8) {
    const id = DETAIL_IDS[Math.floor(Math.random() * DETAIL_IDS.length)];
    res = http.get(`${BASE}/api/v1/products/${id}`);
  } else {
    res = http.get(`${BASE}/api/v1/products?${LIST_Q}`);
  }
  check(res, { 'status 200': (r) => r.status === 200 });
}
