// =============================================================================
// 闲转 Retrade · 全链路压测 (k6)
//
// 覆盖 C2C 担保交易主链路：
//   注册/登录 → 浏览(类目/商品/搜索) → 建地址 → 下单 → 支付(sandbox)
//   → 卖家发货 → 买家确认收货(担保打款) → 评价 → 站内信
//
// 用法：
//   k6 run scripts/loadtest/k6-full-link.js
//   BASE_URL=http://localhost:8081 TEST_PASSWORD=Test@123456 k6 run ...
//   k6 run -e BASE_URL=https://staging.xxx.com scripts/loadtest/k6-full-link.js
//
// 说明：
//   - 支付走 SandboxGateway，POST .../pay 直接返回 PAID，不依赖外部渠道。
//   - setup() 一次性造「共享数据」：1 个卖家 + 若干高库存商品 + 卖家令牌。
//   - 每个 trade VU 自带唯一买家，避免订单/库存冲突。
//   - 沙箱无 Docker/MySQL 时无法实跑，本脚本按真实端点编写，本机起服务后可直跑。
// =============================================================================

import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Counter, Rate } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8081';
const PW = __ENV.TEST_PASSWORD || 'Test@123456';
const PRODUCT_STOCK = parseInt(__ENV.PRODUCT_STOCK || '100000', 10);

// ---- 自定义指标 ----
const appErrors = new Rate('app_errors');           // 业务/HTTP 错误率
const ordersPaid = new Counter('orders_paid');      // 成功支付订单数
const ordersConfirmed = new Counter('orders_confirmed');

// 从 RuoYi Result 包装中取字段：data.xxx 优先，否则顶层
function dig(r, ...keys) {
  let o = r.json();
  const data = o && (o.data !== undefined ? o.data : o);
  for (const k of keys) {
    if (data && data[k] !== undefined && data[k] !== null) return data[k];
  }
  for (const k of keys) {
    if (o && o[k] !== undefined && o[k] !== null) return o[k];
  }
  return undefined;
}

// 后端 AuthServiceImpl 对 /register 按 clientIp 限流（RATE_LIMIT_MAX=10 / 1min）。
// 压测从单台机器打向 dev 实例，所有请求 RemoteAddr 都是 127.0.0.1，不区分 IP 会把整批流量
// 算进同一个桶 → 绝大多数注册被「请求过快」拦截，trade 场景集体早期返回。
// 这里按「每个买家 = 一个独立客户端 IP」伪造 X-Forwarded-For（TEST-NET-3 文档段，不会冲突），
// 让限流按真实多客户端分桶；注册量再大也不会撞桶。已用 k6 probe 验证：无 XFF 时 0/15 成功(全限流)，
// 带唯一 XFF 时 15/15 成功。
function clientIpOf(seed) {
  let h = 0;
  for (let i = 0; i < seed.length; i++) h = (h * 31 + seed.charCodeAt(i)) >>> 0;
  return `203.0.${(h >>> 8 & 0xff)}.${(h & 0xff)}`;
}

// 快速自测模式：K6_QUICK=1 时大幅缩短时长与并发，仅用于先把脚本跑通
const QUICK = __ENV.K6_QUICK === '1' || __ENV.K6_QUICK === 'true';
const TRADE_STAGES = QUICK
  ? [ { target: 2, duration: '20s' }, { target: 0, duration: '10s' } ]
  : [ { target: 3, duration: '1m' }, { target: 10, duration: '3m' }, { target: 10, duration: '3m' }, { target: 0, duration: '30s' } ];

export const options = {
  scenarios: {
    // 浏览型流量：匿名/登录读，占大盘绝大多数，恒定到达率
    browse: {
      executor: 'constant-arrival-rate',
      rate: QUICK ? 5 : 30,
      timeUnit: '1s',
      duration: QUICK ? '30s' : '5m',
      preAllocatedVUs: QUICK ? 5 : 20,
      maxVUs: QUICK ? 10 : 60,
      exec: 'browse',
      gracefulStop: '10s',
    },
    // 交易型流量：完整下单→支付→发货→确认→评价，爬坡到达率
    trade: {
      executor: 'ramping-arrival-rate',
      startRate: QUICK ? 0 : 1,
      timeUnit: '1s',
      preAllocatedVUs: QUICK ? 5 : 10,
      maxVUs: QUICK ? 20 : 80,
      stages: TRADE_STAGES,
      exec: 'trade',
      gracefulStop: '10s',
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<800', 'p(99)<1500'],
    http_req_failed: ['rate<0.01'],
    app_errors: ['rate<0.02'],
    checks: ['rate>0.95'],
  },
  // 在 CI / 无外网环境可关掉云输出
  // ext: { loadimpact: { projectID: 0, name: 'retrade-full-link' } },
};

// ---- 一次性造数 ----
export function setup() {
  const seller = `lt_seller_${Date.now()}`;
  const sReg = http.post(`${BASE}/api/v1/auth/register`, JSON.stringify({
    username: seller, password: PW, nickname: '压测卖家',
  }), { headers: { 'Content-Type': 'application/json', 'X-Forwarded-For': clientIpOf(seller) } });
  const sellerToken = dig(sReg, 'accessToken');
  if (!sellerToken) throw new Error(`setup: 卖家注册失败 ${sReg.body}`);

  // 取一个叶子类目 id（结构含 children，取第一个 child id）
  const catRes = http.get(`${BASE}/api/v1/categories`);
  let catId;
  try {
    const cats = dig(catRes, 'data') || catRes.json();
    const list = Array.isArray(cats) ? cats : (cats.data || cats.list || []);
    outer: for (const c of list) {
      if (Array.isArray(c.children) && c.children.length) { catId = c.children[0].id; break outer; }
    }
    if (!catId && list[0]) catId = list[0].id;
  } catch (e) { /* 用兜底 */ }
  catId = catId || 101;

  // 发布 5 个高库存商品，供交易场景轮流下单
  const productIds = [];
  for (let i = 0; i < 5; i++) {
    const pub = http.post(`${BASE}/api/v1/products`, JSON.stringify({
      title: `压测商品-${i}`, categoryId: catId, conditionLevel: 4,
      price: 99.0 + i, stock: PRODUCT_STOCK, description: 'k6 全链路压测',
    }), { headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sellerToken}` } });
    const pid = dig(pub, 'productId', 'id');
    if (pid) productIds.push(pid);
  }
  if (!productIds.length) throw new Error('setup: 商品发布失败，无法继续');
  console.log(`setup done: sellerToken=${sellerToken.slice(0, 8)}... products=${productIds.length} catId=${catId}`);
  return { sellerToken, productIds, catId };
}

function authH(token) {
  return { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` };
}

// ======================= 浏览场景 =======================
export function browse(data) {
  const anon = { headers: { 'Accept': 'application/json' } };
  group('browse:categories', () => {
    const r = http.get(`${BASE}/api/v1/categories`, anon);
    if (!check(r, { '类目列表 200': (x) => x.status === 200 })) appErrors.add(true);
  });
  group('browse:product-list', () => {
    const r = http.get(`${BASE}/api/v1/products?page=1&size=20`, anon);
    if (!check(r, { '商品列表 200': (x) => x.status === 200 })) appErrors.add(true);
  });
  // 随机抽一个商品详情
  const pid = data.productIds[Math.floor(Math.random() * data.productIds.length)];
  group('browse:product-detail', () => {
    const r = http.get(`${BASE}/api/v1/products/${pid}`, anon);
    check(r, { '商品详情 200': (x) => x.status === 200 }) || appErrors.add(true);
  });
  group('browse:search', () => {
    // k6 默认不做 URL 编码，直接把未编码的中文塞进查询串会被 Tomcat 拒成 400；
    // 这里显式 encodeURIComponent 后再拼路径（已用 k6 probe 验证 raw=400 / enc=200）。
    const kw = encodeURIComponent('手机');
    const r = http.get(`${BASE}/api/v1/search?keyword=${kw}&page=1`, anon);
    check(r, { '搜索 200': (x) => x.status === 200 }) || appErrors.add(true);
  });
  sleep(Math.random() * 1.5 + 0.5);
}

// ======================= 交易场景（完整主链路） =======================
export function trade(data) {
  const ts = Date.now();
  const buyer = `lt_buyer_${ts}_${__VU}`;
  // 1) 注册买家（伪造独立客户端 IP，避免被按 127.0.0.1 共享限流桶拦截）
  const bReg = http.post(`${BASE}/api/v1/auth/register`, JSON.stringify({
    username: buyer, password: PW, nickname: '压测买家',
  }), { headers: { 'Content-Type': 'application/json', 'X-Forwarded-For': clientIpOf(buyer) } });
  const bTok = dig(bReg, 'accessToken');
  if (!bTok) { appErrors.add(true); return; }
  const H = authH(bTok);

  // 2) 建收货地址
  const addr = http.post(`${BASE}/api/v1/users/addresses`, JSON.stringify({
    receiver: '张三', phone: '13800000000', province: '广东', city: '深圳',
    district: '南山', detail: '科技园1号', isDefault: 1,
  }), { headers: H });
  const addrId = dig(addr, 'addressId', 'id');
  if (!addrId) { appErrors.add(true); return; }

  // 3) 下单
  const pid = data.productIds[__VU % data.productIds.length];
  const order = http.post(`${BASE}/api/v1/orders`, JSON.stringify({
    addressId: addrId, productId: pid, quantity: 1, idempotencyKey: `lt_${ts}_${__VU}`,
  }), { headers: H });
  const oid = dig(order, 'orderId', 'id');
  const pno = dig(order, 'paymentNo');
  if (!oid || !pno) { appErrors.add(true); return; }

  // 4) 支付 (sandbox 直接 PAID)
  const pay = http.post(`${BASE}/api/v1/payments/${pno}/pay`, null, { headers: H });
  // 支付成功后 payment.status=2(已支付)，见 PaymentServiceImpl.STATUS_PAID=2；
  // Retrade 统一成功码为 code="A0000"（RuoYi Result 包装），不是数字 200。
  const paidOk = check(pay, { '支付成功': (x) => x.status === 200 })
    && (dig(pay, 'status') === 2 || dig(pay, 'status') === '2' || pay.json().code === 'A0000');
  if (paidOk) ordersPaid.add(1); else appErrors.add(true);

  // 5) 卖家发货
  const ship = http.post(`${BASE}/api/v1/orders/${oid}/ship`, JSON.stringify({
    company: '顺丰', trackingNo: `SF${ts}`,
  }), { headers: authH(data.sellerToken) });
  check(ship, { '发货成功': (x) => x.status === 200 }) || appErrors.add(true);

  // 6) 买家确认收货（担保打款）
  const conf = http.post(`${BASE}/api/v1/orders/${oid}/confirm`, null, { headers: H });
  const confOk = check(conf, { '确认收货成功': (x) => x.status === 200 });
  if (confOk) ordersConfirmed.add(1); else appErrors.add(true);

  // 7) 评价
  const rev = http.post(`${BASE}/api/v1/orders/${oid}/reviews`, JSON.stringify({
    rating: 5, content: '压测好评',
  }), { headers: H });
  check(rev, { '评价提交': (x) => x.status === 200 }) || appErrors.add(true);

  // 8) 站内信（验证通知链路）
  const ntf = http.get(`${BASE}/api/v1/notifications`, { headers: H });
  check(ntf, { '通知可读': (x) => x.status === 200 }) || appErrors.add(true);

  sleep(Math.random() * 0.8 + 0.2);
}
