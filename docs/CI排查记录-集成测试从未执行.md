# CI 排查记录:集成测试从未真正执行

**排查时间**:2026-12-08 22:00
**现象**:GitHub Actions 推送后显示 ❌ Failure,`Integration tests (MySQL + Redis)` 步骤失败,
但 `Backend build` 与 `Frontend build` 都通过。

---

## 一、结论先说

**不是你的代码问题,也不是你的环境没开。**

| 关键事实 | 证据 |
|---|---|
| 失败发生在装 MySQL 客户端那一步 | CI job 步骤详情:`❌ Install MySQL client` → `⏭ Import RuoYi base schema` → `⏭ Run integration tests` |
| **集成测试一次都没跑过** | 上面两个 ⏭ 表示被跳过 |
| **这个问题 9 月 28 日就存在了** | CI 历史:9/23 之前 ✅ 全绿,9/28、11/13、11/14、12/8 全 ❌ |
| 与 JWT 密钥改造无关 | 改造前的 9/28、11/13、11/14 三次失败同样卡在这一步 |

---

## 二、根因

**GitHub Actions 的 `ubuntu-latest` 从 22.04 升级到 24.04**,而:

- `mysql-client` 这个元包 2018 年起被 Debian/Ubuntu 标记 deprecated
- **Ubuntu 24.04(noble)把它从源里彻底移除了**
- `apt-get install -y mysql-client` 直接报:
  ```
  E: Unable to locate package mysql-client
  ```
- 这一步失败 → 后续「导入 RuoYi 基础表」和「跑集成测试」被 CI 自动跳过
- 于是 CI 显示 Failure,但**测试其实一次都没跑**

**这是个"静默失效"**:不是测试挂了,是测试根本没启动。

---

## 三、修复

三级兜底,任一可用即可:

```yaml
- name: Ensure MySQL client available
  run: |
    set -e
    if ! command -v mysql >/dev/null 2>&1; then
      echo "mysql client not found, installing..."
      sudo apt-get update
      sudo apt-get install -y default-mysql-client \
        || sudo apt-get install -y mariadb-client \
        || sudo apt-get install -y mysql-client-8.0
    fi
    mysql --version
    mysqladmin --version
```

| 层级 | 说明 |
|---|---|
| ① 优先用预装 | ubuntu-24.04 runner 镜像**自带 MySQL 8.0.46**,含 mysql 客户端 |
| ② `default-mysql-client` | Ubuntu 元包,解析到 mariadb-client,协议兼容 MySQL |
| ③ `mariadb-client` / `mysql-client-8.0` | 显式安装兜底 |

**外加 `mysql --version` / `mysqladmin --version` 存在性校验** ——
以后再出现类似问题会立刻暴露,而不是静默跳过测试。

### 为什么 service 容器的 healthcheck 不用改

```yaml
options: >-
  --health-cmd="mysqladmin ping -h 127.0.0.1 -uroot -p123456"
```

health-cmd **在 mysql:8.0 容器内执行**,容器自带 mysqladmin,
不受宿主机(runner)的包名影响。只有「导入 SQL」那几步在 runner 上跑,才需要客户端。

---

## 四、修复结果(已验证)

**2026-12-08 22:59 推送后 CI 全绿**:

```
job: Backend build                      → ✅ success
job: Integration tests (MySQL + Redis)  → ✅ success
job: Frontend build                     → ✅ success
```

关键步骤执行情况(修复前后对比):

| 步骤 | 修复前 | 修复后 |
|---|---|---|
| Ensure MySQL client available | ❌ 失败 | ✅ 通过 |
| Import RuoYi base schema | ⏭ 跳过 | ✅ 通过 |
| Run integration tests (*FlowIT) | ⏭ **跳过** | ✅ **真的跑了** |

**这是本项目 CI 历史上第一次集成测试真正执行。** 从 2026-09-28 到 2026-12-08,
CI 挂了 4 次,每次都是"客户端没装上 → 测试被跳过"。

---

## 五、怎么验证修好了(方法)

**关键是要确认测试真的执行了,而不只是变绿**:

在 CI 日志里找:
```
✓ Ensure MySQL client available
  mysql  Ver 8.0.xx ...
✓ Import RuoYi base schema into retrade_test
✓ Run integration tests (*FlowIT)
  Tests run: N, Failures: 0, Errors: 0
```

如果看到 `Tests run: 5`(5 个 FlowIT)之类的数字,说明测试真的跑过了。

> 💡 **只看红绿会被骗**:之前 9/28 到今天,CI 一直是红的,说明确实有问题;
> 但反过来,如果只是某个测试断言失败,那才是真的测试挂了。
> **要确认测试被执行,而不是跳过。**

---

## 六、给面试官的说法(如果被问到 CI)

> 「我之前 CI 一直红,排查发现是 GitHub 把 ubuntu-latest 升到 24.04,
> 移除了 mysql-client 这个包名,导致装客户端那步失败,
> **后面的集成测试其实被跳过了,一次都没跑过**。
>
> 我改成三级兜底优先用 runner 预装的客户端,另外在 workflow 里加了
> `mysql --version` 的存在性校验 —— 因为这类'静默跳过'比测试失败更危险,
> 它会让 CI 看起来在跑,实际什么都没测。」

**这个答法很有说服力**,因为它体现:
- 会看 CI 日志而不是只看重绿
- 知道"失败"和"没跑"的区别
- 修复时考虑了向后兼容和静默失效风险

---

## 七、附:本次排查用到的命令

```bash
# 看 CI job 每个步骤的结论(关键:能区分 failed / skipped)
curl -s "https://api.github.com/repos/hunoff/retrade/actions/runs/<run_id>/jobs" \
  | python -c "import json,sys;[print(s['name'], s['conclusion']) for j in json.load(sys.stdin)['jobs'] for s in j['steps']]"

# 看历史上哪些运行成功/失败
curl -s "https://api.github.com/repos/hunoff/retrade/actions/workflows/ci.yml/runs?per_page=20" \
  | python -c "import json,sys;[print(r['created_at'][:10], r['conclusion']) for r in json.load(sys.stdin)['workflow_runs']]"
```

> ⚠️ 下载完整日志需要 admin 权限(`Must have admin rights to Repository.`),
> 但 job 步骤列表的 API 是公开可读的,足够定位问题。
