# 闲转 Retrade · 全链路压测

本目录提供 **k6**（主方案，推荐）与 **JMeter**（兼容方案）两套全链路压测资产，覆盖 C2C 担保交易主链路：

```
注册/登录 → 浏览(类目/商品/搜索) → 建地址 → 下单 → 支付(sandbox)
→ 卖家发货 → 买家确认收货(担保打款) → 评价 → 站内信
```

> 支付走 `SandboxGateway`，`POST /api/v1/payments/{paymentNo}/pay` 直接返回 PAID，不依赖外部支付渠道，压测无需真实商户号。

---

## 1. k6（推荐）

### 安装
- macOS：`brew install k6`
- Windows：`choco install k6`
- Linux / 其他：https://k6.io/docs/get-started/installation/

### 运行
先起好后端（MySQL/Redis 中间件用 Docker：`docker-compose.dev.yml`），默认端口 8081：

```bash
# 本机快速验证（端口 8081，密码 Test@123456）
bash scripts/loadtest/run-k6.sh http://localhost:8081

# 指定密码 / 对预发环境
BASE_URL=https://staging.example.com TEST_PASSWORD=xxx bash scripts/loadtest/run-k6.sh

# 不想用启动器，直接跑
BASE_URL=http://localhost:8081 k6 run scripts/loadtest/k6-full-link.js

# 快速自测（~40s，仅验证脚本能不能跑通，不要据此下压测结论）
K6_QUICK=1 BASE_URL=http://localhost:8081 k6 run scripts/loadtest/k6-full-link.js
```

### 场景设计（`k6-full-link.js`）
| 场景 | 执行器 | 流量 | 含义 |
|------|--------|------|------|
| `browse` | constant-arrival-rate | 恒定 30 请求/秒，5 分钟 | 匿名/登录读：类目、商品列表、商品详情、搜索 |
| `trade`  | ramping-arrival-rate | 1 → 10 单/秒 爬坡 + plateau，约 7.5 分钟 | 完整交易主链路（每 VU 自带唯一买家） |

- `setup()` 一次性造数：1 个卖家 + 5 个高库存商品（`PRODUCT_STOCK` 可配，默认 100000）+ 卖家令牌。
- 每个 `trade` VU 自带唯一买家，循环 下单→支付→(卖家)发货→确认→评价→站内信，避免库存/订单冲突。
- 自定义指标：`orders_paid`、`orders_confirmed`、`app_errors`（业务/HTTP 错误率）。
- 阈值（thresholds）：P95 < 800ms、P99 < 1500ms、HTTP 失败率 < 1%、业务错误率 < 2%、checks 通过率 > 95%。可按 SLO 调整。

### 调强度
编辑 `k6-full-link.js` 顶部 `options.scenarios`：
- `browse.rate` / `trade.stages[].target`：目标吞吐。
- `preAllocatedVUs` / `maxVUs`：并发上限。
- 快速自测：用更小的 `duration`（如 `'30s'`）或临时 `K6_QUICK=1` 配合脚本内裁剪。

### 指标解读
- `http_req_duration`：端到端 HTTP 时延（含应用+DB）。对照 M5 步骤3 的 SQL 层 P95 18–107ms，全链路应显著更高（多了序列化、安全链、事务）。
- `orders_paid` / `orders_confirmed`：成功闭环的担保交易笔数，是「有效吞吐」的直接体现。
- `app_errors`：注册/下单/支付等非 2xx 或业务码非 200 的比例，压测中发现异常的首要信号。

---

## 2. JMeter（`retrade-full-link.jmx`）

适合已用 JMeter 做性能平台的团队。由 `gen_jmeter.py` 生成（保证合法 XML 结构）。

### 运行
- GUI 打开 `retrade-full-link.jmx` 调参，或命令行：
  ```bash
  jmeter -n -t scripts/loadtest/retrade-full-link.jmx \
         -JbaseUrl=http://localhost:8081 -Jthreads=20 -Jrampup=60 -Jloop=10 \
         -l scripts/loadtest/result.jtl -e -o scripts/loadtest/report
  ```
- 通过 `-J` 覆盖：`-JbaseUrl` / `-Jpassword` / `-Jthreads` / `-Jrampup` / `-Jloop`。

### 计划结构
- **Thread Group**：买家并发线程，含 setUp 线程组（卖家造数）。
- **HTTP Request Defaults**：统一定义 `baseUrl`。
- **注册/登录 → JSON Extractor** 取 `accessToken` 存入 `${token}`。
- **下单 → JSON Extractor** 取 `orderId`/`paymentNo`。
- **支付 / 发货 / 确认 / 评价 / 站内信** 串联，断言响应码 200。
- **View Results Tree / Summary Report**：结果查看（GUI）；命令行用 `-l` + `-e -o` 出 HTML 报告。

> JMeter 为 XML，难审；若团队统一用 k6，可只保留 k6 方案。

---

## 3. 与 CI 集成（可选）
- k6 可接入 GitHub Actions（自带 `k6io/actions` 或 `grafana/k6-action`），对 `staging` 跑定时/合并压测，失败（超阈值）即阻断。
- 注意：全链路压测需真实中间件（MySQL/Redis），CI 可复用 `.github/workflows/ci.yml` 的 `services:` 起 mysql/redis，再追加 k6 步骤（或独立 `loadtest.yml`）。本仓库未默认开启，按需接入。

---

## 4. 本机未实跑说明
沙箱环境无 Docker / 本机 MySQL / Redis，且 8080/8081 端口受限，**压测脚本按真实端点编写但未在沙箱实跑**。请在本机起服务后按上面命令验证；若某端点路径/字段与预期不符，按 smoke 脚本（`scripts/smoke-api.sh`）核对后微调即可。
