#!/bin/bash
# =============================================================================
# 闲转 Retrade · k6 全链路压测启动器
#
# 用法：
#   bash scripts/loadtest/run-k6.sh [url] [password]
#   默认 url=http://localhost:8081，password=Test@123456
#
# 示例：
#   bash scripts/loadtest/run-k6.sh http://localhost:8081
#   BASE_URL=https://staging.xxx.com TEST_PASSWORD=xxx bash scripts/loadtest/run-k6.sh
#
# 调强度（本机试跑先小后大）：直接编辑 k6-full-link.js 顶部 options.scenarios
# 的快速验证：k6 run -e K6_QUICK=1 scripts/loadtest/k6-full-link.js
# =============================================================================
set -uo pipefail

URL="${1:-${BASE_URL:-http://localhost:8081}}"
PW="${2:-${TEST_PASSWORD:-Test@123456}}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
SCRIPT="$SCRIPT_DIR/k6-full-link.js"

if ! command -v k6 >/dev/null 2>&1; then
  echo "✗ 未找到 k6，请先安装：https://k6.io/docs/get-started/installation/"
  echo "  macOS: brew install k6   |   Windows: choco install k6   |   Linux: see docs"
  exit 1
fi

echo "▶ 闲转 k6 全链路压测"
echo "  目标: $URL"
echo "  场景: browse(恒定30/s, 5m) + trade(爬坡到10/s, ~7.5m)"
echo "  Ctrl+C 可随时中断"

BASE_URL="$URL" TEST_PASSWORD="$PW" k6 run "$SCRIPT"
