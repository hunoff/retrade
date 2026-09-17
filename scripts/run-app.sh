#!/bin/bash
# =============================================================================
# 闲转(Retrade) 本地启动脚本 —— 一键：自检依赖 → 打包 → 启动应用 → 校验接口文档
#
# 为什么存在：
#   1) 本机 8080 常被其他 Windows 服务（如 ApplicationWebServer.exe）占用，
#      Spring Boot 绑定失败会报 `Port 8080 was already in use`，本脚本默认改用 8081。
#   2) 应用启动强依赖 Redis（RuoYi SysConfigServiceImpl.init() @PostConstruct 启动期写缓存）
#      与 MySQL，缺任何一个都会 ApplicationContext 加载失败。脚本先自检再启动。
#   3) 启动后自动 curl /v3/api-docs，确认 SpringDoc 真的扫描到了 C2C 接口。
#
# 用法：
#   scripts\run-app.cmd                        # 【Windows 推荐】cmd/PowerShell 下的包装器
#   bash scripts/run-app.sh                    # 默认 8081，先打包再启动
#   bash scripts/run-app.sh 9090               # 指定端口
#   bash scripts/run-app.sh --skip-deps        # 跳过依赖自检
#   bash scripts/run-app.sh --no-build         # 跳过打包，直接跑已有 jar（改代码后别用）
#   bash scripts/run-app.sh --verify-only      # 不启动，只校验已在运行的应用
#
# ⚠ Windows 上别直接在 cmd.exe 里敲 `bash scripts/run-app.sh`！
#   cmd 中的 `bash` 很可能解析到 WSL 启动器
#   (%LOCALAPPDATA%\Microsoft\WindowsApps\bash.exe)，若未启用
#   “适用于 Linux 的 Windows 子系统”会直接报：
#       Bash/Service/0x8007274c
#   此时本脚本一行都不会执行（错误发生在脚本启动之前），极易被误判成脚本 bug。
#   正确姿势二选一：
#     1) 仓库根目录执行： scripts\run-app.cmd 8081      ← 包装器会自动定位 Git Bash
#     2) 显式指定 Git Bash：
#        "C:\Program Files\Git\bin\bash.exe" scripts/run-app.sh 8081
#     3) 或者直接打开 Git Bash，再 `bash scripts/run-app.sh 8081`
#
# 停止：前台运行，Ctrl+C 即可。
# =============================================================================
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

COMPOSE_FILE="docker-compose.dev.yml"
JAR="ruoyi-admin/target/ruoyi-admin.jar"
PORT=8081
DO_BUILD=1
DO_DEPS=1
VERIFY_ONLY=0

for a in "$@"; do
    case "$a" in
        --skip-deps)   DO_DEPS=0 ;;
        --no-build)    DO_BUILD=0 ;;
        --verify-only) VERIFY_ONLY=1 ;;
        ''|*[!0-9]*)   echo "未知参数：$a" >&2; exit 2 ;;
        *)             PORT="$a" ;;
    esac
done

# ---------- 通用：端口探测（优先用 bash 内建 /dev/tcp，无需 nc） ----------
port_open() { (exec 3<>/dev/tcp/127.0.0.1/"$1") >/dev/null 2>&1; }

verify_docs() {
    # 注意：不要把响应写到 /tmp —— 本沙箱 /tmp 不可写，curl 会以 exit 23
    #      （Failed writing body）收场，表现为 HTTP 200 但 size=0，极易误判成接口没输出。
    #      这里直接读进变量，既避免落盘又不受目录权限影响。
    local port="$1" tries="${2:-1}"
    local i code body size
    for ((i = 1; i <= tries; i++)); do
        body="$(curl -s --max-time 20 "http://localhost:${port}/v3/api-docs" 2>/dev/null || true)"
        code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 20 "http://localhost:${port}/v3/api-docs" 2>/dev/null || true)"
        if [ "$code" = "200" ] && [ -n "$body" ]; then
            size=${#body}
            local title paths
            title="$(printf '%s' "$body" | grep -o '"title":"[^"]*"' | head -1 | cut -d'"' -f4)"
            paths="$(printf '%s' "$body" | grep -o '"/api/v1/[^"]*"' | sort -u | wc -l | tr -d ' ')"
            echo ""
            echo "=============================================="
            echo " ✓ SpringDoc 校验通过"
            echo "   OpenAPI 标题 : ${title:-（未取到）}"
            echo "   JSON 大小    : ${size} 字节"
            echo "   /api/v1 路径 : ${paths} 个"
            echo ""
            echo "   Swagger UI   : http://localhost:${port}/swagger-ui.html"
            echo "   OpenAPI JSON : http://localhost:${port}/v3/api-docs"
            echo "   分组文档     : http://localhost:${port}/v3/api-docs/default"
            echo "=============================================="
            echo " C2C 接口样例（前 12 条）："
            printf '%s' "$body" | grep -o '"/api/v1/[^"]*"' | sort -u | head -12 | sed 's/^/   /'
            echo "=============================================="
            return 0
        fi
        sleep 2
    done
    echo "✗ /v3/api-docs 返回 ${code:-无响应}，接口文档未就绪" >&2
    return 1
}

if [ "$VERIFY_ONLY" -eq 1 ]; then
    echo "== 只校验模式，端口 ${PORT} =="
    verify_docs "$PORT" 1
    exit $?
fi

echo "=============================================="
echo " 闲转 Retrade · 本地启动"
echo " 仓库：$REPO_ROOT"
echo " 端口：$PORT    打包：$([ "$DO_BUILD" -eq 1 ] && echo 是 || echo 否)"
echo "=============================================="

# ---------- 1/4 依赖自检 ----------
if [ "$DO_DEPS" -eq 1 ]; then
    echo "[1/4] 检查依赖（Docker / Redis / MySQL / MinIO）..."
    if ! docker info >/dev/null 2>&1; then
        echo "✗ Docker 未运行 —— 请先启动 Docker Desktop，等托盘图标就绪后重跑。" >&2
        echo "  （Redis 不可达 → Spring 上下文在启动阶段就会失败，报 Unable to connect to Redis）" >&2
        exit 1
    fi
    if ! docker ps --format '{{.Names}}' | grep -qx retrade-redis; then
        echo "  retrade-redis 未运行，执行：docker compose -f $COMPOSE_FILE up -d"
        docker compose -f "$COMPOSE_FILE" up -d
    fi
    ok=0
    for _ in $(seq 1 30); do
        if docker exec retrade-redis redis-cli ping 2>/dev/null | grep -q PONG; then ok=1; break; fi
        sleep 1
    done
    [ "$ok" -eq 1 ] && echo "  ✓ Redis(6379) PONG" || { echo "✗ Redis 30s 内未就绪" >&2; exit 1; }

    port_open 3306 && echo "  ✓ MySQL(3306) 可达" || { echo "✗ MySQL 3306 不可达，请启动本机 MySQL 8" >&2; exit 1; }
    port_open 9000 && echo "  ✓ MinIO(9000) 可达" || echo "  ⚠ MinIO 9000 不可达（仅图片上传相关接口受影响）"
else
    echo "[跳过] 依赖自检（--skip-deps）"
fi

# ---------- 2/4 端口占用检查 ----------
echo "[2/4] 检查端口 $PORT ..."
if port_open "$PORT"; then
    echo "✗ 端口 $PORT 已被占用。换个端口： bash scripts/run-app.sh 8082" >&2
    echo "  查占用进程（PowerShell）： Get-NetTCPConnection -LocalPort $PORT -State Listen | ForEach-Object { Get-Process -Id \$_.OwningProcess }" >&2
    exit 1
fi
echo "  ✓ $PORT 空闲"

# ---------- 3/4 打包 ----------
if [ "$DO_BUILD" -eq 1 ]; then
    echo "[3/4] 打包（首次或改动后约 1-4 分钟）..."
    MVN_HOME="${MVN_HOME:-}" bash ./mvn.sh -q -pl ruoyi-admin -am -DskipTests package
    echo "  ✓ 打包完成：$JAR"
else
    echo "[3/4] 跳过打包（--no-build）"
fi
[ -f "$JAR" ] || { echo "✗ 找不到 $JAR，请去掉 --no-build 重新打包" >&2; exit 1; }

# ---------- 4/4 启动 ----------
echo "[4/4] 启动应用（Ctrl+C 停止）..."
echo ""
java -jar "$JAR" --server.port="$PORT" &
APP_PID=$!
trap 'echo ""; echo "正在停止应用（PID $APP_PID）..."; kill "$APP_PID" 2>/dev/null || true' INT TERM EXIT

# 等端口起来（最多 120s）
ready=0
for _ in $(seq 1 60); do
    port_open "$PORT" && { ready=1; break; }
    kill -0 "$APP_PID" 2>/dev/null || { echo "✗ 进程已退出，请看上方日志" >&2; exit 1; }
    sleep 2
done
[ "$ready" -eq 1 ] || { echo "✗ 120s 内端口未监听" >&2; exit 1; }

verify_docs "$PORT" 15
echo ""
echo "应用仍在运行（PID $APP_PID）。按 Ctrl+C 停止。"
wait "$APP_PID"
