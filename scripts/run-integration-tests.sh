#!/bin/bash
# =============================================================================
# 闲转(Retrade) M5 步骤2 —— 主链路集成测试「一键运行」脚本
#
# 为什么存在：
#   6 个 *FlowIT 全部依赖 Redis —— RuoYi 的 SysConfigServiceImpl.init()（@PostConstruct）
#   在 Spring 上下文启动阶段就把参数缓存写进 Redis。只要 Redis 不可达，上下文直接加载失败，
#   表现为一堆 `Unable to connect to Redis` + `ApplicationContext failure threshold (1) exceeded`，
#   看起来像代码 bug，实际只是 Docker Desktop 没开。本脚本先自检/拉起依赖，再跑测试。
#
# 用法（Git Bash / CMD 里借 bash 均可）：
#   bash scripts/run-integration-tests.sh                  # 起依赖 + 跑全部 6 个用例
#   bash scripts/run-integration-tests.sh AfterSaleFlowIT  # 只跑指定测试类
#   bash scripts/run-integration-tests.sh --skip-deps      # 跳过依赖检查，直接跑
#   bash scripts/run-integration-tests.sh -Dmaven.test.skip=false   # 其余 mvn 参数原样透传
#
# 前置：Docker Desktop 必须已启动（MySQL 用本机原生 localhost:3306）。
# =============================================================================
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

COMPOSE_FILE="docker-compose.dev.yml"
REDIS_CONTAINER="retrade-redis"
SKIP_DEPS=0
TESTS="*FlowIT,RefundIdempotencyIT"

extra_args=()
for a in "$@"; do
    case "$a" in
        --skip-deps) SKIP_DEPS=1 ;;
        -Dtest=*)    TESTS="${a#-Dtest=}" ;;
        -*)          extra_args+=("$a") ;;
        *)           TESTS="$a" ;;
    esac
done

echo "=============================================="
echo " 闲转 M5 · 主链路集成测试"
echo " 仓库：$REPO_ROOT"
echo " 用例：$TESTS"
echo "=============================================="

if [ "$SKIP_DEPS" -eq 0 ]; then
    # ---------- 1/3 Docker 守护进程 ----------
    echo "[1/3] 检查 Docker 守护进程 ..."
    if ! docker info >/dev/null 2>&1; then
        echo "" >&2
        echo "✗ Docker 未运行 —— 这会让【全部】集成测试失败（Redis 连不上，上下文起不来）。" >&2
        echo "  请先启动 Docker Desktop，等托盘图标就绪后重跑本脚本；" >&2
        echo "  或用 --skip-deps 跳过本检查（需自行保证 Redis 已在 6379 监听）。" >&2
        exit 1
    fi
    echo "  ✓ Docker 正常"

    # ---------- 2/3 Redis 容器 ----------
    echo "[2/3] 确保 $REDIS_CONTAINER 在运行 ..."
    if ! docker ps --format '{{.Names}}' | grep -qx "$REDIS_CONTAINER"; then
        echo "  容器未运行，执行：docker compose -f $COMPOSE_FILE up -d redis"
        docker compose -f "$COMPOSE_FILE" up -d redis
    fi
    ready=0
    for _ in $(seq 1 30); do
        if docker exec "$REDIS_CONTAINER" redis-cli ping 2>/dev/null | grep -q PONG; then
            ready=1
            break
        fi
        sleep 1
    done
    if [ "$ready" -ne 1 ]; then
        echo "✗ $REDIS_CONTAINER 30s 内未就绪，排查：docker logs $REDIS_CONTAINER" >&2
        exit 1
    fi
    echo "  ✓ Redis PONG（本地 6379）"

    # ---------- 3/3 MySQL ----------
    echo "[3/3] 检查 MySQL(localhost:3306) ..."
    if (exec 3<>/dev/tcp/127.0.0.1/3306) >/dev/null 2>&1; then
        echo "  ✓ MySQL 端口可达"
    else
        echo "  ⚠ 3306 不可达：若测试报数据库连接失败，请先启动本机 MySQL 8。" >&2
    fi
else
    echo "[跳过] 依赖检查（--skip-deps）"
fi

echo ""
echo "开始跑测试（首次会编译上游模块，约 2-4 分钟）..."
echo ""

# MVN_HOME 若未设置则传空串，交回 mvn.sh 用其内置默认值
MVN_HOME="${MVN_HOME:-}" bash ./mvn.sh \
    -pl ruoyi-admin -am test \
    -Dtest="$TESTS" \
    -Dsurefire.failIfNoSpecifiedTests=false \
    ${extra_args[@]+"${extra_args[@]}"}

echo ""
echo "报告目录：ruoyi-admin/target/surefire-reports/"
