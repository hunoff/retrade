#!/bin/bash
# =============================================================================
# 闲转(Retrade) 本地一键启动（C 端全栈）—— 中间件 + 后端 + 前端，一条命令拉起
#
# 与 run-app.sh 的关系：
#   run-app.sh 只起「后端」（8081）。本脚本在其基础上再补上「前端 Vite（8088）」，
#   组成完整的 C 端开发环境：浏览器开 http://localhost:8088/ 即可看二手网站界面，
#   点「登录/注册」→「免费发布」走完整链路。依赖自检/打包/探活逻辑与 run-app.sh 一致。
#
# 端口约定（不要改，见仓库高频坑）：
#   后端 8081 —— 本机 8080 被 ApplicationWebServer.exe 占用，Spring Boot 绑 8080 会失败。
#   前端 8088 —— Vite 配置里 server.port 是 80（需管理员），这里用 --port 8088 覆盖。
#   vite.config.js 的 baseUrl 已指向 8081，/dev-api 代理到后端，无需改动。
#
# 用法：
#   scripts\run-c2c-dev.cmd                      # 【Windows 推荐】cmd/PowerShell 包装器
#   bash scripts/run-c2c-dev.sh                  # 默认 后端8081 + 前端8088，先打包再启动
#   bash scripts/run-c2c-dev.sh 8081             # 数字参数 = 后端端口（前端默认 8088）
#   bash scripts/run-c2c-dev.sh --be-port=8081 --fe-port=8088
#   bash scripts/run-c2c-dev.sh --skip-deps      # 跳过 Docker/Redis/MySQL/MinIO 自检
#   bash scripts/run-c2c-dev.sh --no-build       # 跳过打包，直接跑已有 jar
#   bash scripts/run-c2c-dev.sh --no-frontend    # 只起后端（等价于 run-app.sh）
#   bash scripts/run-c2c-dev.sh --verify-only    # 不启动，只校验已在运行的后端+前端
#
# ⚠ Windows 上别直接在 cmd.exe 里敲 `bash scripts/run-c2c-dev.sh`！
#   cmd 中的 `bash` 很可能解析到 WSL 启动器
#   (%LOCALAPPDATA%\Microsoft\WindowsApps\bash.exe)，未启用 WSL 会报
#       Bash/Service/0x8007274c
#   正确姿势二选一：
#     1) 仓库根目录执行： scripts\run-c2c-dev.cmd
#     2) 显式指定 Git Bash：
#        "C:\Program Files\Git\bin\bash.exe" scripts/run-c2c-dev.sh
#
# 停止：前台运行，Ctrl+C 同时停掉后端与前端。
# =============================================================================
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

COMPOSE_FILE="docker-compose.dev.yml"
JAR="ruoyi-admin/target/ruoyi-admin.jar"
BE_PORT=8081
FE_PORT=8088
DO_BUILD=1
DO_DEPS=1
NO_FE=0
VERIFY_ONLY=0

for a in "$@"; do
    case "$a" in
        --skip-deps)   DO_DEPS=0 ;;
        --no-build)    DO_BUILD=0 ;;
        --no-frontend) NO_FE=1 ;;
        --verify-only) VERIFY_ONLY=1 ;;
        --be-port=*)   BE_PORT="${a#*=}" ;;
        --fe-port=*)   FE_PORT="${a#*=}" ;;
        ''|*[!0-9]*)   echo "未知参数：$a" >&2; echo "用法见脚本头部注释" >&2; exit 2 ;;
        *)             BE_PORT="$a" ;;
    esac
done

# ---------- 通用：端口探测（bash 内建 /dev/tcp，无需 nc） ----------
port_open() { (exec 3<>/dev/tcp/127.0.0.1/"$1") >/dev/null 2>&1; }

verify_docs() {
    # 注意：不要把响应写到 /tmp —— 本沙箱 /tmp 不可写，curl 会以 exit 23
    #      （Failed writing body）收场，表现为 HTTP 200 但 size=0。这里读进变量。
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
            echo " ✓ 后端 SpringDoc 校验通过"
            echo "   OpenAPI 标题 : ${title:-（未取到）}"
            echo "   JSON 大小    : ${size} 字节"
            echo "   /api/v1 路径 : ${paths} 个"
            echo ""
            echo "   Swagger UI   : http://localhost:${port}/swagger-ui.html"
            echo "   OpenAPI JSON : http://localhost:${port}/v3/api-docs"
            echo "=============================================="
            return 0
        fi
        sleep 2
    done
    echo "✗ 后端 /v3/api-docs 返回 ${code:-无响应}，接口文档未就绪" >&2
    return 1
}

verify_frontend() {
    local port="$1" tries="${2:-1}"
    local i code
    for ((i = 1; i <= tries; i++)); do
        code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "http://localhost:${port}/" 2>/dev/null || true)"
        if [ "$code" = "200" ]; then
            echo ""
            echo "=============================================="
            echo " ✓ 前端已就绪"
            echo "   C 端站点 : http://localhost:${port}/"
            echo "   登录/注册 : http://localhost:${port}/auth"
            echo "   发布商品 : http://localhost:${port}/publish"
            echo "=============================================="
            return 0
        fi
        sleep 2
    done
    echo "✗ 前端 http://localhost:${port}/ 未就绪（HTTP ${code:-无响应}）" >&2
    return 1
}

# ============================ 只校验模式 ============================
if [ "$VERIFY_ONLY" -eq 1 ]; then
    echo "== 只校验模式：后端 $BE_PORT / 前端 $FE_PORT =="
    vb=0; vf=0
    verify_docs "$BE_PORT" 1 && vb=1
    if [ "$NO_FE" -eq 0 ]; then verify_frontend "$FE_PORT" 1 && vf=1; else vf=1; fi
    [ "$vb" -eq 1 ] && [ "$vf" -eq 1 ]; exit $?
fi

echo "=============================================="
echo " 闲转 Retrade · 本地一键启动（C 端全栈）"
echo " 仓库      ：$REPO_ROOT"
echo " 后端端口  ：$BE_PORT"
echo " 前端端口  ：$FE_PORT"
echo " 打包      ：$([ "$DO_BUILD" -eq 1 ] && echo 是 || echo 否)"
echo " 含前端    ： $([ "$NO_FE" -eq 0 ] && echo 是 || echo 否)"
echo "=============================================="

# ---------- 1/5 依赖自检（Docker / Redis / MySQL / MinIO） ----------
if [ "$DO_DEPS" -eq 1 ]; then
    echo "[1/5] 检查依赖（Docker / Redis / MySQL / MinIO）..."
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

# ---------- 2/5 后端端口占用检查 ----------
echo "[2/5] 检查后端端口 $BE_PORT ..."
if port_open "$BE_PORT"; then
    echo "✗ 端口 $BE_PORT 已被占用。换端口： bash scripts/run-c2c-dev.sh 8082" >&2
    echo "  查占用进程（PowerShell）： Get-NetTCPConnection -LocalPort $BE_PORT -State Listen | ForEach-Object { Get-Process -Id \$_.OwningProcess }" >&2
    exit 1
fi
echo "  ✓ $BE_PORT 空闲"

# ---------- 3/5 打包后端 ----------
if [ "$DO_BUILD" -eq 1 ]; then
    echo "[3/5] 打包后端（首次或改动后约 1-4 分钟）..."
    MVN_HOME="${MVN_HOME:-}" bash ./mvn.sh -q -pl ruoyi-admin -am -DskipTests package
    echo "  ✓ 打包完成：$JAR"
else
    echo "[3/5] 跳过打包（--no-build）"
fi
[ -f "$JAR" ] || { echo "✗ 找不到 $JAR，请去掉 --no-build 重新打包" >&2; exit 1; }

# ---------- 4/5 启动后端 ----------
echo "[4/5] 启动后端（Ctrl+C 停止全部）..."
java -jar "$JAR" --server.port="$BE_PORT" &
BE_PID=$!

cleanup() {
    echo ""
    echo "正在停止服务..."
    [ -n "${BE_PID:-}" ] && kill "$BE_PID" 2>/dev/null || true
    [ -n "${FE_PID:-}" ] && kill "$FE_PID" 2>/dev/null || true
}
trap cleanup INT TERM EXIT

ready=0
for _ in $(seq 1 60); do
    port_open "$BE_PORT" && { ready=1; break; }
    kill -0 "$BE_PID" 2>/dev/null || { echo "✗ 后端进程已退出，请看上方日志" >&2; exit 1; }
    sleep 2
done
[ "$ready" -eq 1 ] || { echo "✗ 后端 120s 内端口未监听" >&2; exit 1; }
verify_docs "$BE_PORT" 15

# ---------- 5/5 启动前端（可选） ----------
if [ "$NO_FE" -eq 0 ]; then
    echo "[5/5] 启动前端 Vite on $FE_PORT ..."
    NODE_BIN="$(command -v node || true)"
    if [ -z "$NODE_BIN" ]; then
        for p in "/c/Program Files/nodejs/node.exe" "/c/Program Files (x86)/nodejs/node.exe"; do
            [ -x "$p" ] && NODE_BIN="$p" && break
        done
    fi
    [ -n "$NODE_BIN" ] || { echo "✗ 找不到 node，请安装 Node.js 18+ 并加入 PATH" >&2; exit 1; }

    VITE_JS="ruoyi-ui/node_modules/vite/bin/vite.js"
    if [ ! -f "$VITE_JS" ]; then
        if command -v npm >/dev/null 2>&1; then
            echo "  ⚠ 未找到 $VITE_JS，尝试 cd ruoyi-ui && npm install（首次较慢）..."
            (cd ruoyi-ui && npm install)
        else
            echo "✗ 未找到 $VITE_JS 且 npm 不可用，请先 cd ruoyi-ui && npm install" >&2
            exit 1
        fi
    fi
    if [ ! -f "$VITE_JS" ]; then
        echo "✗ $VITE_JS 仍不存在，npm install 可能失败，请手动检查" >&2
        exit 1
    fi

    (cd ruoyi-ui && exec "$NODE_BIN" node_modules/vite/bin/vite.js --port "$FE_PORT" --host) &
    FE_PID=$!

    fe_ready=0
    for _ in $(seq 1 45); do
        if port_open "$FE_PORT"; then
            code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 "http://localhost:${FE_PORT}/" 2>/dev/null || true)"
            [ "$code" = "200" ] && { fe_ready=1; break; }
        fi
        kill -0 "$FE_PID" 2>/dev/null || { echo "✗ 前端进程已退出，请看上方日志" >&2; exit 1; }
        sleep 2
    done
    [ "$fe_ready" -eq 1 ] || { echo "✗ 前端 90s 内未就绪（Vite 首次预编译依赖约 30-60s）" >&2; exit 1; }
    verify_frontend "$FE_PORT" 1
fi

echo ""
echo "全部就绪。按 Ctrl+C 停止（后端 PID $BE_PID${FE_PID:+ / 前端 PID $FE_PID}）。"
wait
