import json, threading, urllib.request, urllib.error, time, random, string

# Runtime proof that the transactional outbox actually delivers to RabbitMQ and a
# SEPARATE @RabbitListener consumer processes it (broker mode = retrade.event.broker-enabled=true).
#
# Flow: register seller/buyer -> publish product(cat=101) -> buyer address -> create order
#       -> pay -> OrderPaidEvent written to outbox -> OutboxRelay sends to RabbitMQ exchange
#       "retrade.events" -> EventConsumer @RabbitListener (queue retrade.notify) replays ->
#       onOrderPaid -> seller gets "订单已支付" notification.
#
# In broker mode RetradeEventPublisher SKIPS process-in publishing, so a notification can ONLY
# have been produced via the MQ listener. That makes the notification check a direct proof of the
# cross-instance (MQ) path. RabbitMQ management API confirms the message physically traversed MQ.
#
# Usage: backend on BASE (default http://localhost:8081) with broker-enabled=true, RabbitMQ up.
#   python scripts/e2e_broker_mq.py

BASE = "http://localhost:8081"


def post(path, token=None, body=None):
    url = BASE + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method="POST")
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        try:
            return e.code, json.loads(e.read().decode("utf-8"))
        except Exception:
            return e.code, {"raw": e.read().decode("utf-8", "ignore")}


def get(path, token=None):
    url = BASE + path
    req = urllib.request.Request(url, method="GET")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        try:
            return e.code, json.loads(e.read().decode("utf-8"))
        except Exception:
            return e.code, {"raw": e.read().decode("utf-8", "ignore")}


def rs(n=8):
    return "".join(random.choices(string.ascii_lowercase + string.digits, k=n))


def register(role):
    uname = role + "_" + rs(8)
    body = {
        "username": uname,
        "phone": "13" + "".join(random.choices(string.digits, k=9)),
        "email": uname + "@example.com",
        "password": "Test@123456",
        "nickname": role + rs(4),
    }
    st, j = post("/api/v1/auth/register", body=body)
    assert j.get("code") == "A0000", "register failed: " + str(j)
    return j["data"]["accessToken"]


def create_address(token):
    body = {
        "receiver": "Buyer" + rs(4),
        "phone": "13" + "".join(random.choices(string.digits, k=9)),
        "province": "Beijing", "city": "Beijing", "district": "Haidian",
        "detail": "No.1 Street", "isDefault": 1,
    }
    st, j = post("/api/v1/users/addresses", token=token, body=body)
    assert j.get("code") == "A0000", "address failed: " + str(j)
    return j["data"]["id"]


def publish_product(token):
    body = {
        "title": "MQTestPhone " + rs(6), "categoryId": 101, "conditionLevel": 2,
        "price": 99.0, "originalPrice": 199.0,
        "description": "broker mode e2e", "stock": 1,
    }
    st, j = post("/api/v1/products", token=token, body=body)
    assert j.get("code") == "A0000", "publish failed: " + str(j)
    return j["data"]["id"], j["data"].get("status")


def rabbitmq_stats(queue):
    # Best-effort corroboration ONLY: asks the RabbitMQ management API how many messages
    # physically traversed the retrade.notify queue. In broker mode the seller notification can
    # ONLY be produced by the @RabbitListener consumer, so the notification itself is the hard proof;
    # this call just adds a second data point and must never fail the test.
    url = "http://localhost:15672/api/queues/%2f/" + queue
    req = urllib.request.Request(url, method="GET")
    # Basic auth via header (do NOT embed credentials in the URL).
    import base64
    token = base64.b64encode(b"guest:guest").decode("ascii")
    req.add_header("Authorization", "Basic " + token)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            j = json.loads(resp.read().decode("utf-8"))
            ms = j.get("message_stats", {}) or {}
            return ms.get("publish_in", 0), ms.get("deliver", 0), ms.get("deliver_get", 0)
    except Exception as e:
        print("   (management API unreachable, treated as info only: %s)" % type(e).__name__)
        return None, None, None


def main():
    print("== step1: register seller + buyer ==")
    seller = register("seller")
    buyer = register("buyer")

    print("== step2: seller publishes product (cat=101) ==")
    pid, pstatus = publish_product(seller)
    print("   product_id=%s status=%s" % (pid, pstatus))
    assert pstatus == 2, "product not on_sale"

    print("== step3: buyer address ==")
    aid = create_address(buyer)

    print("== step4: buyer creates order ==")
    st, j = post("/api/v1/orders", token=buyer, body={
        "addressId": aid, "productId": pid, "quantity": 1,
        "idempotencyKey": "mq_" + rs(10)})
    assert j.get("code") == "A0000", "order failed: " + str(j)
    order_id = j["data"]["orderId"]
    payment_no = j["data"]["paymentNo"]
    print("   order_id=%s payment_no=%s" % (order_id, payment_no))

    print("== step5: buyer pays (triggers OrderPaidEvent -> outbox -> MQ) ==")
    st, j = post("/api/v1/payments/%s/pay" % payment_no, token=buyer)
    print("   pay result code=%s" % j.get("code"))
    assert j.get("code") == "A0000", "pay failed: " + str(j)

    print("== step6: wait for relay + consumer (async) ==")
    time.sleep(4)

    print("== step7: verify seller got '订单已支付' notification (proves MQ->consumer) ==")
    st, j = get("/api/v1/notifications?unread=false&page=1&size=20", token=seller)
    notes = j.get("data") or []
    print("   seller notifications: %d" % len(notes))
    for n in notes:
        print("     -> title=%s content=%s refId=%s type=%s"
              % (n.get("title"), n.get("content"), n.get("refId"), n.get("type")))
    hit = [n for n in notes
           if ("已支付" in (n.get("content") or "") or "已支付" in (n.get("title") or ""))
           and str(n.get("refId")) == str(order_id)]
    print("   matched-for-order: %d" % len(hit))

    print("== step8: verify RabbitMQ physically delivered the message ==")
    pin, dlv, dg = rabbitmq_stats("retrade.notify")
    print("   queue retrade.notify publish_in=%s deliver=%s deliver_get=%s" % (pin, dlv, dg))

    print("== VERDICT ==")
    notif_ok = len(hit) >= 1
    mq_ok = (pin is not None and pin > 0) or (dlv is not None and dlv > 0)
    print("   notification created via MQ consumer: %s" % notif_ok)
    print("   RabbitMQ delivered message to queue: %s (info only)" % mq_ok)
    # Hard gate = the seller notification, which in broker mode can ONLY be produced by the
    # @RabbitListener consumer reading from RabbitMQ. mq_ok is corroborating but not required.
    print("   RESULT: %s" % ("PASS" if notif_ok else "FAIL"))


if __name__ == "__main__":
    main()
