# RuoYi 模块映射与 M0 骨架规划

> 版本：v1.0 · 日期：2026-08-27 · 目的：将 RuoYi-Vue3 默认结构映射为「闲转」规划的 9 子模块模块化单体，作为 M0 工程落地蓝图
> 配套文档：《开源方案分析报告.md》《二手交易平台概要设计说明书.md》《二手交易平台数据库设计说明书.md》

---

## 1. RuoYi-Vue3 默认结构（现状）

RuoYi-Vue3 是「聚合 Web 层 + 通用模块」的 Maven 多模块结构：

| 原模块 | 职责 | 对闲转的价值 |
|---|---|---|
| `ruoyi-admin` | 启动入口 + 所有 controller 聚合 + 配置 | controller 聚合模式可参考，但需拆到各业务模块 |
| `ruoyi-common` | 通用工具：core / annotation / enums / exception / utils / xss / log | ✅ 直接复用 → 并入 `common` |
| `ruoyi-framework` | 框架整合：security / web / config / 线程池 | ✅ 安全与配置基础 → 并入 `common`（安全子包） |
| `ruoyi-system` | 系统管理：用户/角色/菜单/部门/字典 CRUD | ⚠️ 部分复用：sys_user/role/menu 抽进 `user` 与 `admin` |
| `ruoyi-generator` | 代码生成器 | ✅ 保留为开发期工具（不进运行时依赖） |
| `ruoyi-quartz` | 定时任务 | ⚠️ 订单超时关闭等场景 → 并入 `notify` 或独立 |

---

## 2. 目标结构：9 子模块模块化单体

```
retrade (parent · pom)
├── retrade-common        # 通用基建（吸收 ruoyi-common + ruoyi-framework）
├── retrade-user          # 用户/账户/认证/实名/收货地址
├── retrade-product       # 商品/类目/审核/收藏
├── retrade-search        # 检索（MySQL like 起步，ES 预留）
├── retrade-message       # 站内信/咨询/IM（WebSocket）
├── retrade-trade         # 订单/购物车/状态机 BR2
├── retrade-payment       # PaymentGateway 适配层 + 担保支付沙箱
├── retrade-notify        # 通知/短信/邮件 + 定时任务
└── retrade-admin         # 运营后台聚合（审核/统计/公告/权限）
```

**硬约束（来自概要设计）**：模块化单体，禁止跨模块直访 DB；模块间只通过 `service` 接口或 MQ 事件通信；`common` 不依赖任何业务模块，业务模块可依赖 `common`。

---

## 3. 模块映射表（RuoYi → 闲转）

| RuoYi 来源 | 闲转目标模块 | 复用方式 |
|---|---|---|
| `ruoyi-common` + `ruoyi-framework` | `common` | 整体吸收：安全基础、Redis 封装、全局异常、工具、XSS、日志 |
| `ruoyi-system`：sys_user / sys_role / sys_menu / sys_dict | `user` + `admin` | 抽取用户/角色/菜单/字典做基座，扩展用户资料/实名/地址 |
| `ruoyi-admin` 聚合模式 | 各业务模块自有 controller + `admin` 聚合 | 弃用单一 admin 聚合，改为每模块独立 controller |
| `ruoyi-generator` | 开发期工具 | 保留，用于 M0 批量生成基础 CRUD |
| `ruoyi-quartz` | `notify`（定时任务子包） | 订单超时关闭、未支付提醒 |

**不可直接复用、需自研的模块**：product / search / message / trade / payment —— RuoYi 中无对应业务，全部新建。

---

## 4. 各模块职责与改造点

### 4.1 common（吸收 RuoYi 基建）
- **复用**：Spring Security6 配置骨架、JWT 工具、Redis 封装、全局异常 `GlobalExceptionHandler`、统一返回 `Result<T>`、XSS/防重/限流注解、操作日志。
- **改造**：JWT 改为**双令牌**（access + refresh，见概要设计）；统一返回码对齐《P0 接口契约》错误码表。

### 4.2 user（吸收 sys_user/role/menu 并扩展）
- **复用**：用户/角色/菜单/字典基础表与 CRUD。
- **自研**：用户资料、实名认证、收货地址、登录态（双令牌）、权限点扩展。

### 4.3 product（自研）
- 商品发布/编辑、类目树、商品审核（状态：草稿/审核中/已上架/已下架/违规）、收藏/浏览历史。
- 复用 `common` 的文件上传 → 接 MinIO。

### 4.4 search（自研，预留 ES）
- MVP 阶段：MySQL `LIKE` + 索引优化。
- 预留：Elasticsearch 客户端封装（接口先行，实现后置），与 product 通过事件同步索引。

### 4.5 message（自研）
- P0：商品异步咨询（留言式，非实时）。
- P1：WebSocket 实时 IM（参考 weapp-fangxianyu 的 IM 网关思路，不落地其代码）。

### 4.6 trade（自研，核心）
- 购物车、下单、订单状态机（BR2：待支付→待发货→待收货→已完成/已取消）。
- 调用 `payment` 担保支付，接收支付结果事件。

### 4.7 payment（自研，核心）
- `PaymentGateway` 适配层（多态：沙箱/未来真实渠道）。
- 担保交易：买家付款入担保账户 → 确认收货 → 打款卖家；退款/仲裁流程。

### 4.8 notify（吸收 quartz + 自研）
- 站内信、短信、邮件（复用 RuoYi 通知工具）。
- 定时任务：订单超时关闭、未支付提醒、统计报表。

### 4.9 admin（自研聚合 + 复用 RuoYi Vue3 admin）
- 运营后台：商品审核、用户管理、交易对账、公告、统计看板。
- 前端直接复用 RuoYi 的 Vue3 admin 框架 + 权限，仅补业务页面。

---

## 5. M0 工程落地清单（设计侧已完成 / 工程侧待做）

### 设计侧（已由设计助手完成，单一事实来源 = Ardot 画板 `718429886689069`）
- ✅ 设计系统：12 颜色 / 5 字阶 / 间距 / 圆角 Token 面板（节点 `19:1`）
- ✅ 组件库：GlobalNav / FormField / ProductCard / Button×8 / Tag×9（节点 `19:104`–`19:171`）
- ✅ 空状态页 ⑧⑨⑩⑪（正式 SVG 插画）
- ✅ 《设计-代码对照清单.md》《前端开发标注与切图规范.md》

### 工程侧（属研发编码，由开发者接手，不在设计助手职责内）
- ⬜ Maven 父工程 `retrade` + 9 子模块骨架（按本文第 2 节结构）
- ⬜ Docker Compose（MySQL 8 / Redis 7 / RabbitMQ / MinIO）
- ⬜ Flyway 21 张表迁移 SQL（对齐《数据库设计说明书》）
- ⬜ 统一 `Result<T>` / 全局异常 / JWT 双令牌工具类（吸收 RuoYi，按 4.1 改造）
- ⬜ GitHub Actions CI（按分支策略 main/develop/feature/*）

---

## 6. 分支与协作
- 后端基座改造在 `feature/ruoyi-base` 分支进行，验证后合入 `develop`。
- 9 模块各自 `feature/<module>` 分支，互不直接改对方 DB。
- 设计变更先改 Ardot → 同步《设计-代码对照清单》→ 再改代码，保证单一事实来源。
