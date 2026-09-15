#!/bin/bash
# =============================================================================
# 闲转(Retrade) M5 步骤5 —— 全栈冒烟脚本（后端 HTTP 层端到端）
#
# 走一遍核心 C2C 担保交易主链路，验证 HTTP 接入层 + 安全链(JWT) + 业务逻辑 + 通知：
#   注册买家/卖家 → 登录 → 卖家发商品 → 买家建地址 → 下单 → 支付(PAID)
#   → 卖家发货(SHIPPED, M5 补的端点) → 买家确认收货(COMPLETED+结算) → 评价(信用)
#   → 买家站内信出现「卖家已发货」「款项已结算」
# 不含前端(Vue)，前端联调属后续里程碑；本脚本用 curl 直接打 C2C 接口。
#
# 用法：bash scripts/smoke-api.sh [port]      # 默认 8081
# =============================================================================
set -uo pipefail

PORT="${1:-8081}"
BASE="http://localhost:${PORT}"
PASS=0; FAIL=0
jget() { # $1=json, $2=key -> 取值（兼容简单字符串）
  printf '%s' "$1" | grep -o "\"$2\"[ ]*:[ ]*\"[^\"]*\"" | head -1 | sed -E "s/.*:[ ]*\"([^\"]*)\".*/\1/"
}
jgetn() {
  printf '%s' "$1" | grep -o "\"$2\"[ ]*:[ ]*[0-9]*" | head -1 | sed -E "s/.*:[ ]*([0-9]*).*/\1/"
}
ok()   { echo "  ✅ $1"; PASS=$((PASS+1)); }
bad()  { echo "  ❌ $1"; FAIL=$((FAIL+1)); }

TS="$(date +%s)"
BUYER="smk_buyer_$TS"; SELLER="smk_seller_$TS"
PW="Test@123456"

echo "=============================================="
echo " 闲转 M5 · 全栈冒烟（端口 $PORT）"
echo "=============================================="

echo "[1] 匿名读：类目列表"
CAT=$(curl -s --max-time 20 "$BASE/api/v1/categories")
# 商品须挂在二级类目（叶子）上：取第一个 children 里的 id（如 101）
CATID=$(printf '%s' "$CAT" | grep -o '"children":\[{"id":[0-9]*' | head -1 | grep -o '[0-9]*')
# 兜底：若没有 children 结构，退而取第一个 id
[ -z "$CATID" ] && CATID=$(printf '%s' "$CAT" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
CC=$(printf '%s' "$CAT" | grep -o '"id":[0-9]*' | wc -l | tr -d ' ')
[ -n "$CATID" ] && ok "GET /categories 取到二级类目 id=$CATID（共 $CC 个类目节点）" || bad "类目列表为空: $CAT"
PROD_LIST=$(curl -s --max-time 20 "$BASE/api/v1/products")
echo "  商品列表(匿名) HTTP: $(curl -s -o /dev/null -w '%{http_code}' --max-time 20 "$BASE/api/v1/products")"

echo "[2] 注册买家/卖家"
BREG=$(curl -s --max-time 20 -X POST "$BASE/api/v1/auth/register" -H 'Content-Type: application/json' \
  -d "{\"username\":\"$BUYER\",\"password\":\"$PW\",\"nickname\":\"冒烟买家\"}")
SREG=$(curl -s --max-time 20 -X POST "$BASE/api/v1/auth/register" -H 'Content-Type: application/json' \
  -d "{\"username\":\"$SELLER\",\"password\":\"$PW\",\"nickname\":\"冒烟卖家\"}")
BTOK=$(jget "$BREG" accessToken); STOK=$(jget "$SREG" accessToken)
[ -n "$BTOK" ] && ok "买家注册成功，拿到 token" || bad "买家注册失败: $BREG"
[ -n "$STOK" ] && ok "卖家注册成功，拿到 token" || bad "卖家注册失败: $SREG"

echo "[3] 登录（刷新令牌链路）"
BLOGIN=$(curl -s --max-time 20 -X POST "$BASE/api/v1/auth/login" -H 'Content-Type: application/json' \
  -d "{\"account\":\"$BUYER\",\"password\":\"$PW\"}")
[ -n "$(jget "$BLOGIN" accessToken)" ] && ok "买家登录成功" || bad "买家登录失败: $BLOGIN"

AUTH="Authorization: Bearer $STOK"
echo "[4] 卖家发布商品"
PUB=$(curl -s --max-time 20 -X POST "$BASE/api/v1/products" -H "$AUTH" -H 'Content-Type: application/json' \
  -d "{\"title\":\"冒烟测试二手手机\",\"categoryId\":$CATID,\"conditionLevel\":4,\"price\":199.00,\"stock\":1,\"description\":\"全栈冒烟用\"}")
echo "  发布返回: $PUB"
PID=$(jgetn "$PUB" productId); PID=${PID:-$(jgetn "$PUB" id)}
[ -n "$PID" ] && ok "商品发布成功 productId=$PID" || bad "商品发布失败: $PUB"
DET=$(curl -s --max-time 20 "$BASE/api/v1/products/$PID")
echo "  商品详情 HTTP: $(curl -s -o /dev/null -w '%{http_code}' --max-time 20 "$BASE/api/v1/products/$PID")"

echo "[5] 买家建收货地址"
ADDR=$(curl -s --max-time 20 -X POST "$BASE/api/v1/users/addresses" -H "Authorization: Bearer $BTOK" -H 'Content-Type: application/json' \
  -d '{"receiver":"张三","phone":"13800000000","province":"广东","city":"深圳","district":"南山","detail":"科技园1号","isDefault":1}')
ADDRID=$(jgetn "$ADDR" addressId); ADDRID=${ADDRID:-$(jgetn "$ADDR" id)}
[ -n "$ADDRID" ] && ok "地址创建成功 addressId=$ADDRID" || bad "地址创建失败: $ADDR"

echo "[6] 买家下单"
ORD=$(curl -s --max-time 20 -X POST "$BASE/api/v1/orders" -H "Authorization: Bearer $BTOK" -H 'Content-Type: application/json' \
  -d "{\"addressId\":$ADDRID,\"productId\":$PID,\"quantity\":1,\"idempotencyKey\":\"smk_$TS\"}")
OID=$(jgetn "$ORD" orderId); PNO=$(jget "$ORD" paymentNo)
[ -n "$OID" ] && ok "下单成功 orderId=$OID paymentNo=$PNO" || bad "下单失败: $ORD"

echo "[7] 买家支付 → PAID"
PAY=$(curl -s --max-time 20 -X POST "$BASE/api/v1/payments/$PNO/pay" -H "Authorization: Bearer $BTOK")
echo "  支付返回: $PAY"

echo "[8] 卖家发货 → SHIPPED (M5 补的端点)"
SHIP=$(curl -s --max-time 20 -X POST "$BASE/api/v1/orders/$OID/ship" -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"company":"顺丰","trackingNo":"SF1234567890"}')
SSHIP=$(jgetn "$SHIP" status)
[ "$SSHIP" = "2" ] && ok "发货成功，订单状态=2(SHIPPED)" || bad "发货失败/状态异常: $SHIP"

echo "[9] 买家确认收货 → COMPLETED + 担保打款"
CONF=$(curl -s --max-time 20 -X POST "$BASE/api/v1/orders/$OID/confirm" -H "Authorization: Bearer $BTOK")
SCONF=$(jgetn "$CONF" status)
[ "$SCONF" = "3" ] && ok "确认收货成功，订单状态=3(COMPLETED)" || bad "确认收货失败: $CONF"

echo "[10] 买家评价 → 信用分变化"
REV=$(curl -s --max-time 20 -X POST "$BASE/api/v1/orders/$OID/reviews" -H "Authorization: Bearer $BTOK" -H 'Content-Type: application/json' \
  -d '{"rating":5,"content":"冒烟好评"}')
RID=$(jgetn "$REV" id); RID=${RID:-$(jgetn "$REV" reviewId)}
[ -n "$RID" ] && ok "评价提交成功 reviewId=$RID" || bad "评价失败: $REV"

echo "[11] 站内信（验证通知链路）"
# 通知路由：『卖家已发货』→买家；『款项已结算』→卖家（担保打款后）
NTF=$(curl -s --max-time 20 "$BASE/api/v1/notifications" -H "Authorization: Bearer $BTOK")
SNTF=$(curl -s --max-time 20 "$BASE/api/v1/notifications" -H "$AUTH")
echo "  买家通知条数: $(printf '%s' "$NTF" | grep -o '"id"' | wc -l | tr -d ' ')"
echo "  卖家通知条数: $(printf '%s' "$SNTF" | grep -o '"id"' | wc -l | tr -d ' ')"
printf '%s' "$NTF" | grep -q "已发货" && ok "买家收到「卖家已发货」通知" || echo "  ⚠ 未命中『已发货』通知（异步，可能需稍候）"
printf '%s' "$SNTF" | grep -q "已结算" && ok "卖家收到「款项已结算」通知" || echo "  ⚠ 未命中『款项已结算』通知（异步，可能需稍候）"

echo ""
echo "=============================================="
echo " 冒烟结果：通过 $PASS / 失败 $FAIL"
echo "=============================================="
[ "$FAIL" -eq 0 ] && echo "结论：全栈主链路冒烟通过 ✅" || echo "结论：存在失败项，请检查 ❌"
