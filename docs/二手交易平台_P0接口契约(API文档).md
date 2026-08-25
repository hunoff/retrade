# 二手交易平台 · P0 接口契约（API 文档）

> 版本：v1.0 ｜ 状态：评审稿 ｜ 最后更新：2026-08-25
> 范围：**仅 P0 必做接口**（认证/用户、商品、交易/订单、支付）
> 配套文档：SRS v1.3（§7.2 接口清单）· 数据库设计说明书 v1.0（字段/枚举）· PRD v1.0（功能 I/O/异常）
> 用途：后端可据此直接编码 DTO / Controller / Service；前端可据此对接。P1 接口见后续文档。

---

## 1. 通用约定

### 1.1 基础信息
- **Base URL**：`https://{host}/api/v1`
- **协议**：HTTPS；请求/响应体均为 `application/json`（文件上传接口用 `multipart/form-data`）。
- **时间格式**：所有时间字段返回 ISO-8601 字符串（如 `2026-08-25T17:30:00.000+08:00`），对应 DB 的 `DATETIME(3)`。
- **金额**：单位为「元」，字符串/数字均用 `DECIMAL(10,2)` 精度的 JSON number（如 `199.00`），**前端展示与提交均不带货币符号**。

### 1.2 统一响应结构 `Result<T>`
```json
{
  "code": "A0000",      // 字符串错误码，A0000 表示成功
  "msg": "success",     // 人类可读信息；失败时给出原因
  "data": { }           // 业务数据；列表/分页用 data 承载
}
```
> 成功一律 `code="A0000"`。失败时不抛 HTTP 500（除真正的服务端异常），统一返回对应 `code` + `msg`，HTTP 状态码仍可由网关映射（如 401/403/429）。

### 1.3 鉴权
- 登录接口返回 `accessToken`（短期，如 2h）与 `refreshToken`（长期，如 7d）。
- 受保护接口在 `Authorization: Bearer {accessToken}` 头携带。
- 令牌失效用 `POST /auth/refresh` 换取新令牌对（刷新接口本身用 `refreshToken` 鉴权）。
- 标注「公开」的接口无需令牌。

### 1.4 分页约定
- 请求：`page`（默认 1）、`size`（默认 20，最大 50）。
- 响应 `data` 为分页对象：
```json
{
  "list": [ ... ],
  "page": 1,
  "size": 20,
  "total": 135,
  "pages": 7
}
```

### 1.5 公共错误码
| code | HTTP | 含义 | 处理建议 |
|---|---|---|---|
| A0000 | 200 | 成功 | — |
| A0001 | 400 | 参数校验失败 | 提示具体字段 |
| A0002 | 401 | 未登录 / 令牌失效 | 跳转登录或刷新令牌 |
| A0003 | 403 | 无权限（RBAC） | 提示无权限 |
| A0004 | 404 | 资源不存在 | 提示不存在 |
| A0005 | 409 | 状态冲突（如重复操作） | 提示当前状态不可执行 |
| A0006 | 422 | 业务规则拒绝（BR 类） | 按 msg 提示规则 |
| A0007 | 429 | 请求过快 / 限流 | 稍后重试 |
| A0500 | 500 | 服务器内部错误 | 联系运维 / 重试 |

### 1.6 状态枚举速查（详见数据库设计 §5）
| 枚举 | 取值 |
|---|---|
| 商品状态 `product.status` | 0 草稿 / 1 待审核 / 2 已上架 / 3 已下架 / 4 已售罄 / 5 违规封禁 |
| 订单状态 `orders.status` | 0 待付款 / 1 待发货 / 2 待收货 / 3 已完成 / 4 已取消 / 5 退款中 / 6 退款完成 |
| 支付状态 `payment.status` | 0 待支付 / 1 支付中 / 2 已支付 / 3 失败 / 4 已退款 |
| 成色 `condition_level` | 1 全新 / 2 几乎全新 / 3 轻微使用 / 4 明显使用 / 5 报废 |
| 用户角色 `role` | 0 普通用户 / 1 管理员 |

---

## 2. 公共 DTO 定义

### 2.1 UserVO（用户概要）
| 字段 | 类型 | 说明 |
|---|---|---|
| id | long | 用户 id |
| nickname | string | 昵称 |
| avatar | string? | 头像 URL（MinIO/CDN） |
| creditScore | int | 信用分（默认 100，BR5） |
| role | int | 0 普通 / 1 管理员 |
| status | int | 0 禁用 / 1 正常 |
| createdAt | string | 注册时间 |

### 2.2 ProductListVO（商品卡片，用于列表/推荐/卖家在售）
| 字段 | 类型 | 说明 |
|---|---|---|
| id | long | 商品 id |
| title | string | 标题 |
| coverImage | string? | 封面图 URL |
| price | decimal | 售价 |
| conditionLevel | int | 成色（1–5） |
| conditionText | string | 成色文案（如「几乎全新」） |
| status | int | 商品状态 |
| favCount | int | 收藏数 |
| viewCount | int | 浏览量 |
| seller | object{id,nickname,avatar,creditScore} | 卖家概要 |
| createdAt | string | 发布时间 |

### 2.3 OrderListVO / OrderDetailVO
列表项含 `orderNo, product(标题/封面), amount, status, statusText, createdAt`；详情额外含 `addressSnapshot, logistics, payment, logs`。

### 2.4 PaymentVO
| 字段 | 类型 | 说明 |
|---|---|---|
| id | long | 支付单 id |
| paymentNo | string | 支付流水号（幂等键） |
| orderNo | string | 关联订单号 |
| channel | string | sandbox / alipay / wechat（本期 sandbox） |
| amount | decimal | 金额 |
| status | int | 支付状态 |
| statusText | string | 状态文案 |
| paidAt | string? | 支付时间 |

---

## 3. 认证与用户模块（retrade-user）｜P0

### 3.1 POST /auth/register ｜公开
**功能**：注册（手机号/邮箱 + 密码，BCrypt 加密）。

请求体：
| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| phone | string? | 二选一 | 手机号（与 email 至少其一） |
| email | string? | 二选一 | 邮箱 |
| password | string | 是 | 8–20 位，含字母数字；BCrypt 存储 |
| verifyCode | string? | 否 | 验证码（沙箱可关闭校验；生产开启防刷） |

响应 `data`：
```json
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ...",
  "expiresIn": 7200,
  "user": { "id": 1001, "nickname": "用户1001", "avatar": null, "creditScore": 100, "role": 0, "status": 1 }
}
```
**错误码**：A1001 用户名/手机已存在 ｜ A1002 验证码错误/过期 ｜ A0001 参数非法。
**规则**：BR 无；唯一性校验 username/phone/email（见 `sys_user` 唯一索引）。

### 3.2 POST /auth/login ｜公开
请求体：`{ "account": "138... | a@b.com | 用户名", "password": "***", "captcha": "可选" }`
响应 `data`：同 3.1（令牌对 + user）。
**错误码**：A1005 账号或密码错误 ｜ A0003 账号被禁用（status=0）。

### 3.3 POST /auth/refresh ｜公开(Refresh)
请求体：`{ "refreshToken": "eyJ..." }`
响应 `data`：`{ "accessToken", "refreshToken", "expiresIn" }`
**错误码**：A1006 刷新令牌无效/过期。

### 3.4 POST /auth/logout ｜登录
请求体：空。响应 `data: null`。（服务端可将 refreshToken 加入黑名单，可选。）

### 3.5 GET /users/me ｜登录
响应 `data`：`UserVO`（含完整字段）。

### 3.6 PATCH /users/me ｜登录
请求体（均可选，只改传入字段）：`{ "nickname"?,"bio"?,"avatar"? }`
响应 `data`：`UserVO`。**错误码**：A0001 昵称超长。

### 3.7 POST /users/avatar ｜登录（multipart/form-data）
字段：`file`（图片，≤5MB，类型 jpg/png/webp）。响应 `data: { "url": "https://cdn/.../avatar.png" }`（MinIO + CDN）。
**错误码**：A0001 文件类型/大小不合规。

### 3.8 收货地址 CRUD ｜登录
| 方法 | 路径 | 请求 | 响应 |
|---|---|---|---|
| GET | /users/addresses | — | `List<AddressVO>` |
| POST | /users/addresses | `{receiver, phone, province, city, district, detail, isDefault?}` | `AddressVO` |
| PUT | /users/addresses/{id} | 同上（部分字段） | `AddressVO` |
| DELETE | /users/addresses/{id} | — | `null` |

`AddressVO`：`{ id, receiver, phone, province, city, district, detail, isDefault, createdAt }`
**错误码**：A1007 地址不存在或非本人 ｜ A0001 必填缺失/手机号格式错。

### 3.9 GET /users/credit ｜登录
响应 `data`：`{ "creditScore": 100, "level": "良好", "recentLogs": [ {reason, change, balance, createdAt} ] }`。
**规则**：BR5（初始 100，违规扣减、好评回升）。

---

## 4. 商品模块（retrade-product）｜P0

### 4.1 GET /products ｜公开（列表/筛选/排序）
查询参数：
| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| page,size | int | 否 | 分页，默认 1/20 |
| categoryId | long | 否 | 二级类目 |
| keyword | string | 否 | 标题/描述模糊 |
| minPrice,maxPrice | decimal | 否 | 价格区间 |
| conditionLevel | int | 否 | 成色筛选 |
| sellerId | long | 否 | 某卖家（配合 4.9） |
| sort | string | 否 | `newest`(默认) / `price_asc` / `price_desc` / `credit`（综合=信用+新鲜度） |

响应 `data`：`分页<ProductListVO>`（仅返回 `status=2 已上架`，BR4）。
**错误码**：A0001 参数非法（价格区间反向）。

### 4.2 GET /products/{id} ｜公开（详情）
响应 `data`：`ProductDetailVO`
```json
{
  "id": 2001, "title": "iPhone 13 128G 白色", "description": "...",
  "price": 2399.00, "originalPrice": 5999.00,
  "conditionLevel": 2, "conditionText": "几乎全新",
  "status": 2, "viewCount": 120, "favCount": 8,
  "images": [ "https://cdn/.../1.png", "..." ],   // ≤9 张
  "category": { "id": 12, "name": "手机", "parentName": "数码" },
  "seller": { "id": 1001, "nickname": "小转", "avatar": null, "creditScore": 98 },
  "related": [ /* ProductListVO[] 同类推荐 */ ]
}
```
**错误码**：A2001 商品不存在 ｜ A2002 商品已下架/封禁（对买家不可见详情，返回 A2002）。

### 4.3 POST /products ｜登录（发布）
请求体：
| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| title | string | 是 | 1–100 字，敏感词过滤（BR4） |
| categoryId | long | 是 | 二级类目 id |
| conditionLevel | int | 是 | 1–5 |
| price | decimal | 是 | >0 |
| originalPrice | decimal? | 否 | ≥ price |
| description | string? | 否 | ≤2000 字 |
| stock | int? | 否 | 默认 1（二手多为 1，BR3） |

响应 `data`：`{ "id": 2001, "status": 1, "message": "已进入待审核" }`（审核开关决定 1 待审核 或 2 已上架，BR4）。
**错误码**：A2005 类目不存在 ｜ A2006 标题/价格不合规（敏感词/≤0）｜ A0001 必填缺失。

### 4.4 POST /products/{id}/images ｜登录（multipart，多文件）
字段：`files`（最多 9 张，单张 ≤5MB）。响应 `data: { "urls": ["...","..."] }`。
**错误码**：A2004 图片超过 9 张 ｜ A2002 非本人商品 ｜ A2003 已售罄不可改图。

### 4.5 PUT /products/{id} ｜登录（编辑，仅本人）
请求体：同 4.3（仅传需改字段）。响应 `data: ProductListVO`。
**错误码**：A2002 非本人 ｜ A2003 已售商品不可编辑（status=4）。

### 4.6 DELETE /products/{id} ｜登录
响应 `data: null`。逻辑：已售罄（status=4）→ 不可删，转 A2003；其余 → 下架（status=3，软删除标记可选）。
**错误码**：A2002 / A2003。

### 4.7 收藏 ｜登录
- `POST /products/{id}/favorite` → `null`（已收藏幂等，重复返回成功）。
- `DELETE /products/{id}/favorite` → `null`。
**规则**：`product_favorite` 唯一键 (user_id, product_id)。

### 4.8 GET /products/{id}/related ｜公开
响应 `data: List<ProductListVO>`（同卖家/同类目在售，≤6 条）。

### 4.9 GET /users/{id}/products ｜公开
查询参数同 4.1（复用）。响应 `data: 分页<ProductListVO>`（该卖家在售）。

### 4.10 GET /categories ｜公开（类目树）
响应 `data: List<CategoryNodeVO>`
```json
[ { "id": 1, "name": "数码", "level": 1, "children": [ {"id":12,"name":"手机","level":2,"children":[]} ] } ]
```
**错误码**：无（空树返回空数组）。

---

## 5. 交易/订单模块（retrade-trade）｜P0

### 5.1 POST /cart/items ｜登录（购物车/心愿单）
请求体：`{ "productId": 2001, "quantity": 1 }`。响应 `data: CartItemVO { id, productId, quantity }`。
**错误码**：A2001 商品不存在 ｜ A2002 商品未上架（不可加购）。

### 5.2 DELETE /cart/items/{id} ｜登录
响应 `data: null`。**错误码**：A3001 购物车项不存在/非本人。

### 5.3 POST /orders ｜登录（下单，幂等）
请求体：
| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| productId | long | 是 | 商品 id |
| quantity | int? | 否 | 默认 1 |
| addressId | long | 是 | 收货地址 id |
| idempotentKey | string | 是 | 客户端生成的幂等键（UUID），防止重复提交（BR7） |

响应 `data`：
```json
{ "orderId": 3001, "orderNo": "20260825173000123", "amount": 2399.00, "status": 0, "expireAt": "2026-08-25T18:00:00.000+08:00" }
```
**业务流程**：校验商品上架且库存充足 → Redis `SET NX` 锁定库存 → 生成订单(待支付) + 订单明细快照 + 支付单 → 返回。
**错误码**：
- A3007 地址缺失/非本人 ｜ A2007 库存不足/已售罄 ｜ A3006 重复下单（同 idempotentKey 已存在，返回原订单）｜ A2002 商品未上架。

### 5.4 GET /orders ｜登录（我的订单）
查询：`status`（0–6 可选，对应 Tab）、`page,size`。响应 `data: 分页<OrderListVO>`。
**说明**：买家看 `buyer_id=当前用户`；卖家视角由管理后台/另接口提供（P1）。

### 5.5 GET /orders/{id} ｜登录
响应 `data: OrderDetailVO`
```json
{
  "orderNo": "20260825173000123", "amount": 2399.00, "status": 1, "statusText": "待发货",
  "product": { "id":2001, "title":"iPhone 13", "cover":"..." },
  "addressSnapshot": { "receiver":"张三","phone":"138...","detail":"..." },
  "logistics": { "company":null, "trackingNo":null, "status":0 },
  "payment": { "paymentNo":"...", "channel":"sandbox", "status":2, "statusText":"已支付" },
  "createdAt": "2026-08-25T17:30:00", "expireAt": "...", "finishedAt": null
}
```
**错误码**：A3001 订单不存在 ｜ A3002 非本人订单（买家/卖家均不可见他人单）。

### 5.6 GET /orders/{id}/logs ｜登录
响应 `data: List<OrderStatusLogVO> { fromStatus, toStatus, operator, remark, createdAt }`（状态机留痕，BR2）。

### 5.7 POST /orders/{id}/cancel ｜登录（取消，仅买家/待支付）
请求体：可选 `{ "reason": "不想要了" }`。响应 `data: null`。
**业务**：仅 `status=0 待付款` 可取消 → 置 `4 已取消` + 释放库存（BR3）+ 写状态日志。
**错误码**：A3003 状态非法（非待付款不可取消）。

### 5.8 POST /orders/{id}/ship ｜登录（发货，仅卖家）
请求体：`{ "company": "顺丰", "trackingNo": "SF123456" }`。响应 `data: null`。
**业务**：`status=1 待发货` → `2 待收货` + 写 `order_logistics` + 状态日志。
**错误码**：A3003 状态非法（非待发货）｜ A3002 非卖家。

### 5.9 POST /orders/{id}/confirm-receive ｜登录（确认收货，仅买家）
请求体：空。响应 `data: null`。
**业务**：`status=2 待收货` → `3 已完成` + **触发打款**（订单服务调支付服务结算给卖家，BR1）+ 状态日志 + 开放评价（BR2）。
**错误码**：A3003 状态非法 ｜ A3002 非买家。

### 5.10 POST /orders/{id}/refund ｜登录（申请售后/退款）
请求体：`{ "type": 1|2, "reason": "与描述不符", "amount"?: 2399.00 }`。
响应 `data: { "afterSaleId": 4001, "afterNo": "AS2026..." }`。
**业务**：仅 `status=2 待收货` 或 `3 已完成` 可申请 → 订单置 `5 退款中` + 生成 `after_sale` 单（BR2：待收货才可售后）。
**错误码**：A3003 状态非法（未收货不可售后）｜ A0006 金额超订单金额。

---

## 6. 支付模块（retrade-payment）｜P0（沙箱）

> 本期 `channel=sandbox`：支付适配层 `PaymentGateway` 先返回"成功"，不接真实渠道。接口契约保持不变，真实渠道仅替换实现。

### 6.1 POST /payments/prepay ｜登录
请求体：`{ "orderId": 3001 }`。响应 `data: { "paymentNo": "PAY2026...", "payUrl": "https://sandbox/...", "amount": 2399.00 }`。
**业务**：校验订单(待支付)+金额 → 创建/复用支付单（`payment_no` 幂等，同 order 仅一笔）→ 返回沙箱支付页参数。
**错误码**：A3001 订单不存在 ｜ A3003 订单非待支付 ｜ A4001 支付单创建失败。

### 6.2 POST /payments/{id}/pay ｜登录（沙箱模拟支付）
请求体：可选 `{ "mockResult": "success" }`。响应 `data: PaymentVO`（status=2 已支付）。
**业务**：调 `PaymentGateway.pay()` → 资金进入**托管态** → 回调订单服务（同 6.3）→ 订单 `0→1 待发货`。

### 6.3 POST /payments/callback ｜内部/签名（异步回调，幂等）
请求体：`{ "paymentNo": "PAY...", "tradeStatus": "SUCCESS", "sign": "...", "raw": "..." }`。
响应：`{ "code": "A0000", "msg": "received" }`（无论成功与否都返回 200 让渠道不再重发）。
**业务（BR7 幂等）**：
1. 校验签名；
2. 以 `payment_no` 幂等键查重，已处理则直接返回成功（不重复打款）；
3. 更新支付单 `status=2 已支付`，存 `callback_body`；
4. 调订单服务：订单 `0→1`、写状态日志、释放 Redis 锁（库存已占用转成交）。
**错误码**：A4003 回调签名错误（返回非 200 让渠道重试）｜ A4004 重复回调已处理（返回成功）｜ A4002 支付失败（tradeStatus≠SUCCESS）。

### 6.4 GET /payments/{id} ｜登录
响应 `data: PaymentVO`。

### 6.5 GET /wallet/transactions ｜登录（虚拟账户流水）
查询：`page,size`。响应 `data: 分页<WalletTxnVO> { id, orderNo, type(支付/打款/退款), amount, balance, createdAt }`。
**规则**：平台虚拟账户/钱包流水（本期不向用户暴露余额，仅流水记录，BR7 资金安全）。

---

## 7. P0 业务错误码汇总
| code | 含义 | 归属 |
|---|---|---|
| A1001 | 用户名/手机/邮箱已存在 | 用户 |
| A1002 | 验证码错误/过期 | 用户 |
| A1005 | 账号或密码错误 | 用户 |
| A1006 | 刷新令牌无效 | 用户 |
| A1007 | 地址不存在/非本人 | 用户 |
| A2001 | 商品不存在 | 商品 |
| A2002 | 非本人/商品未上架不可操作 | 商品 |
| A2003 | 已售商品不可编辑/删除 | 商品 |
| A2004 | 图片超过 9 张 | 商品 |
| A2005 | 类目不存在 | 商品 |
| A2006 | 标题/价格不合规（敏感词/≤0） | 商品 |
| A2007 | 库存不足/已售罄 | 商品/订单 |
| A3001 | 订单不存在 | 订单 |
| A3002 | 非本人订单 | 订单 |
| A3003 | 订单状态非法（不可执行该操作） | 订单 |
| A3006 | 重复下单（幂等拦截） | 订单 |
| A3007 | 收货地址缺失/非本人 | 订单 |
| A4001 | 支付单创建失败 | 支付 |
| A4002 | 支付失败 | 支付 |
| A4003 | 回调签名错误 | 支付 |
| A4004 | 重复回调已处理（幂等） | 支付 |

---

*本契约为 P0 范围；P1 接口（搜索/IM/通知/评价/后台）将在后续契约文档中补全，结构与此一致。前端对接以 `Result<T>` + 上述字段为准；字段命名采用 camelCase（JSON）对应 DB snake_case。*
