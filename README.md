# Retrade · 闲转二手交易平台（企业级 Java 全栈）

品牌名：**闲转**（Retrade）—— C2C 个人二手交易，担保交易 + 站内沟通 + 信用评价。

## 技术栈

- **后端**：Java 21 / Spring Boot 4.1.0 / Spring Security 6.2（JWT）/ MyBatis / Druid 多数据源 / Flyway 12.4
- **中间件**：MySQL 8.0.44（本机原生 3306）/ Redis 7（Docker `retrade-redis` 6379）/ MinIO（Docker 9000-9001）/ RabbitMQ（Docker 5672,15672，预留）
- **架构**：模块化单体（Maven 多模块，基于 RuoYi-Vue 改；预留微服务拆分）
- **前端**：Vue3 + TS + Vite + Element Plus（独立仓库/目录）
- **质量**：JUnit5 + Mockito + JaCoCo（Service 层覆盖率 85.6%）、SpringDoc / Swagger UI、Flyway 迁移

## 分支策略

- `main`：稳定、可发布分支
- `develop`：日常集成分支，M0–M5 功能在此汇总（**已 push 同步**；每次 push/PR 自动跑 CI 集成测试）
- `feature/*`：从 develop 切出，完成后合回 develop

## 模块结构（Maven）

| 模块 | 职责 |
|------|------|
| `retrade-common` | 跨模块三件套（幂等 `IdempotentManager` / 状态机 `OrderStateMachine`+`ProductStateMachine` / 库存锁 `StockLockManager`）、统一响应 `Result<T>`/`ErrorCode`、共享 JWT、领域事件、API 契约 |
| `retrade-user` | 用户/C2C 安全链（`RetradeUserSecurityConfig` + `JwtAuthFilter`）、会员、地址、认证 |
| `retrade-product` | 商品、类目、收藏、图片、审核 |
| `retrade-trade` | 订单、购物车、售后、物流（含 M5 补的「卖家发货」端点） |
| `retrade-payment` | 担保支付、退款幂等（BR7）、虚拟账户账本 |
| `retrade-notify` | 站内信 + 领域事件消费（`@TransactionalEventListener(AFTER_COMMIT)`） |
| `retrade-search` / `retrade-im` | 搜索 / 即时通讯 |
| `retrade-admin` | 后台管理（RuoYi 上下文入口）+ SpringDoc 文档入口 + 集成测试宿主 |

## 本地开发环境

### 1. 依赖（Docker Desktop 需先启动）

```bash
docker compose -f docker-compose.dev.yml up -d      # 拉起 redis / minio / rabbitmq
docker exec retrade-redis redis-cli ping            # 期望 PONG
```

> Redis 是**必需项**：Spring 上下文启动阶段就把 RuoYi 参数缓存写入 Redis，未起则应用启动失败。
> MySQL 用本机原生实例（`localhost:3306`，库 `retrade`），需把 MySQL 的 `bin` 加入 PATH。

### 2. 数据库初始化

应用通过 Flyway 自动执行 `V1.00`–`V1.07` 迁移建表。首次只需建空库并导入 RuoYi 基础表：

```bash
mysql -uroot -p123456 -e "CREATE DATABASE IF NOT EXISTS retrade DEFAULT CHARSET utf8mb4;"
mysql -uroot -p123456 retrade --default-character-set=utf8mb4 < sql/ry_20260417.sql
mysql -uroot -p123456 retrade --default-character-set=utf8mb4 < sql/quartz.sql
```

> 应用启动后 Flyway 自动补齐 retrade 业务表；**勿手动建 retrade 业务表**。

### 3. 构建与启动

```bash
# 构建（JDK 21 + Maven 3.9.x；mvn.sh 默认 JAVA_HOME/MVN_HOME 见脚本头部）
./mvn.sh -pl ruoyi-admin -am package

# 一键启动 + Swagger 自检（默认端口 8081，因本机 8080 被占用）
bash scripts/run-app.sh
```

> **Windows 用户注意**：不要在 `cmd.exe` 里直接敲 `bash scripts/run-app.sh`。
> cmd 中的 `bash` 常解析到 WSL 启动器（`WindowsApps\bash.exe`），若未启用 WSL 会直接报
> `Bash/Service/0x8007274c`，脚本根本不会执行。请改用下面任一方式：
>
> ```bat
> scripts\run-app.cmd 8081
> ```
>
> ```bash
> # Git Bash 内执行，或显式指定 bash 路径
> "C:\Program Files\Git\bin\bash.exe" scripts/run-app.sh 8081
> ```

启动后访问：

- **Swagger UI**：`http://localhost:8081/swagger-ui.html`（C2C 接口文档，45 条 `/api/v1` 路径）
- **API JSON**：`http://localhost:8081/v3/api-docs`

### 4. 前端（Vue3）

独立前端工程，标准 `npm install && npm run dev` 后对接 `http://localhost:8081/api/v1`。

## 质量与验收（M5）

| 维度 | 结果 |
|------|------|
| 单元测试 | Service 层覆盖率 **85.6%**（1044/1220），全绿 |
| 集成测试 | 主链路 **6/6 全绿**（BR1/BR2/BR5/BR6/BR7 + 仲裁） |
| 性能 | 索引命中 10/10；P95 探针 **18–107ms**（门槛 读 300 / 写 500） |
| API 文档 | SpringDoc 覆盖 45 条 `/api/v1` 接口，实测可访问 |
| 全栈冒烟 | `bash scripts/smoke-api.sh 8081` → **12/12 通过**（BR1–BR7） |

一键验证：

```bash
bash scripts/run-integration-tests.sh     # 集成测试（需 retrade_test + Redis）
bash scripts/smoke-api.sh 8081           # 全栈冒烟
```

## 持续集成（GitHub Actions）

`.github/workflows/ci.yml` 在 `push` / `pull_request` 到 `main` / `develop` 时自动运行：

- **backend**：JDK 21 + Maven 3.9.16（仓库无 Maven Wrapper，CI 显式安装）`mvn clean package -DskipTests`，产出 `ruoyi-admin.jar`。
- **integration-tests**：起 `mysql:8.0` + `redis:7` 服务容器，导入 RuoYi 基础表（`ry_20260417.sql` / `quartz.sql`）+ Flyway 建业务表，跑 `mvn -pl ruoyi-admin -am test -Dtest='*FlowIT'` —— 即 6 个主链路集成用例（BR1/BR2/BR5/BR6/BR7 + 仲裁）。等价于本机 `bash scripts/run-integration-tests.sh`。
- **frontend**：`ruoyi-ui` 装依赖 + `npm run build:prod`。

> 支付保持 **sandbox**（`SandboxGateway` 默认激活），真实渠道接入不在本期范围。

> ⚠️ **注意「静默跳过」**：CI 里某个步骤失败会导致后续步骤被**跳过**而不是继续 ——
> 表面看是 Failure，实际可能一次测试都没跑。
> 本项目曾因 `ubuntu-latest` 升级到 24.04 后 `mysql-client` 包名消失，
> 导致装客户端那步失败、集成测试被整体跳过，CI 连续 4 次红而测试从未执行。
> 修复后已在 workflow 里加 `mysql --version` 存在性校验，让这类问题立刻暴露。
> 完整排查过程见 `docs/CI排查记录-集成测试从未执行.md`。

## 关键约定

- **统一响应**：所有接口返回 `Result<T>`（`code`/`msg`/`data`），错误码见 `docs/闲转统一错误码表.md`（33 码）。
- **C2C 安全链**：`/api/v1/**` 由 `JwtAuthFilter` 校验 `Authorization: Bearer <token>`，匿名可读路径（`/api/v1/categories`、`/api/v1/products`、`/api/v1/auth/*` 等）在 SecurityConfig 显式 `permitAll`。
- **订单状态机**：0待付款→1待发货(PAID)→2待收货(SHIPPED)→3已完成(COMPLETED)→4已取消/5退款中/6关闭。
- **担保打款（BR1）**：确认收货后 `PaymentApi.settle` 将款项结算至卖家虚拟账户（`wallet_transactions` 账本留痕）。
- **退款幂等（BR7）**：`IdempotentManager` + `PaymentService.refund` 保证重复退款不重复落地。

## 文档索引（`docs/`）

- `闲转开发实现路线图.md` —— 里程碑总纲（M0–M5）
- `闲转M5质量与压测总报告.md` —— **M5 验收总报告**
- `闲转M5质量与压测工作与步骤梳理.md` —— 步骤化进度
- `闲转M5步骤3性能验证报告.md` —— 性能明细
- `闲转统一错误码表.md` —— 33 码单一事实来源
- `M3接口联调说明.md` / `M4接口联调说明.md` —— 联调定稿
- `二手交易平台_*.md`（PRD / 数据库设计 / 概要设计 / 需求规格 / API 契约）—— 需求与架构基线
- `密钥与配置注入说明.md` —— 各类密钥的来源分层与注入方式（生产走环境变量，本地/测试各用 profile 专属值）
- `密钥扫描报告.md` —— 全历史密钥扫描结果与风险分级
- `CI排查记录-集成测试从未执行.md` —— 一次"CI 显示失败、测试其实从未运行"的排查记录
