import json, threading, urllib.request, urllib.error, socket, time, random, string

# Runtime anti-oversell proof for the C2C order path.
#   - publishes a product with STOCK units (cat=101 = second-level 手机)
#   - fires LAYERS concurrent orders from one buyer
#   - asserts exactly STOCK succeed and the Redis gate reflects real stock
# The Redis gate check is the direct proof of StockLockManager.releaseLock:
# the OLD unlock() would incrby the gate back up after each success (drift),
# the NEW releaseLock() only deletes the occupancy mark, so the gate stays accurate.
#
# Usage: backend must be up on BASE (default http://localhost:8081),
#        Redis reachable on 127.0.0.1:6379. Then:
#   python scripts/e2e_concurrent_stock.py

BASE = "http://localhost:8081"
LAYERS = 10  # concurrent buyers
STOCK = 3    # product stock
_product_id = None
_address_id = None
_buyer_token = None

_results = []
_rlock = threading.Lock()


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
        "province": "Beijing",
        "city": "Beijing",
        "district": "Haidian",
        "detail": "No.1 Street",
        "isDefault": 1,
    }
    st, j = post("/api/v1/users/addresses", token=token, body=body)
    assert j.get("code") == "A0000", "address failed: " + str(j)
    return j["data"]["id"]


def publish_product(token):
    body = {
        "title": "ConcTestPhone " + rs(6),
        "categoryId": 101,
        "conditionLevel": 2,
        "price": 99.0,
        "originalPrice": 199.0,
        "description": "concurrency anti-oversell test",
        "stock": STOCK,
    }
    st, j = post("/api/v1/products", token=token, body=body)
    assert j.get("code") == "A0000", "publish failed: " + str(j)
    return j["data"]["id"], j["data"].get("status")


def order_one(idx):
    body = {
        "addressId": _address_id,
        "productId": _product_id,
        "quantity": 1,
        "idempotencyKey": "conc_" + rs(10) + "_" + str(idx),
    }
    st, j = post("/api/v1/orders", token=_buyer_token, body=body)
    with _rlock:
        _results.append((idx, st, j.get("code"), j.get("msg")))


def redis_get(key):
    s = socket.create_connection(("127.0.0.1", 6379), timeout=5)
    try:
        cmd = "*2\r\n$3\r\nGET\r\n$%d\r\n%s\r\n" % (len(key), key)
        s.sendall(cmd.encode())
        buf = b""
        while b"\r\n" not in buf:
            chunk = s.recv(4096)
            if not chunk:
                break
            buf += chunk
        line, rest = buf.split(b"\r\n", 1)
        if line == b"$-1":
            return None
        if line.startswith(b"$"):
            length = int(line[1:])
            data = rest
            while len(data) < length + 2:
                data += s.recv(4096)
            return data[:length].decode()
        return "ERR:" + line.decode("utf-8", "ignore")
    finally:
        s.close()


def main():
    global _product_id, _address_id, _buyer_token
    print("== step1: register seller ==")
    seller_token = register("seller")
    print("== step2: publish product (stock=%d, cat=101) ==" % STOCK)
    _product_id, pstatus = publish_product(seller_token)
    print("   product_id=%s publish_status=%s (2=on_sale)" % (_product_id, pstatus))
    assert pstatus == 2, "product not on_sale, orders would not deduct stock"

    print("== step3: register buyer + address ==")
    _buyer_token = register("buyer")
    _address_id = create_address(_buyer_token)
    print("   address_id=%s" % _address_id)

    gate_before = redis_get("retrade:stock:%s" % _product_id)
    print("== gate retrade:stock:%s BEFORE = %s ==" % (_product_id, gate_before))

    print("== step4: fire %d concurrent orders ==" % LAYERS)
    threads = [threading.Thread(target=order_one, args=(i,)) for i in range(LAYERS)]
    t0 = time.time()
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    dt = time.time() - t0

    succ = [r for r in _results if r[2] == "A0000"]
    fail = [r for r in _results if r[2] != "A0000"]
    print("   wall time = %.2fs" % dt)
    print("   SUCCESS orders = %d (expect %d)" % (len(succ), STOCK))
    for r in succ:
        print("     ok  #%d http=%s code=%s" % (r[0], r[1], r[2]))
    for r in fail:
        print("     NO  #%d http=%s code=%s msg=%s" % (r[0], r[1], r[2], r[3]))

    print("== step5: verify stock (DB via detail) ==")
    st, j = get("/api/v1/products/%s" % _product_id)
    db_stock = j.get("data", {}).get("stock")
    db_status = j.get("data", {}).get("status")
    print("   DB stock=%s status=%s" % (db_stock, db_status))

    print("== step6: verify Redis gate (the fix) ==")
    gate_after = redis_get("retrade:stock:%s" % _product_id)
    print("   gate retrade:stock:%s AFTER = %s" % (_product_id, gate_after))

    print("== VERDICT ==")
    ok = (len(succ) == STOCK) and (db_stock == 0) and (gate_after == "0")
    print("   no-oversell (success==stock==%d): %s" % (STOCK, len(succ) == STOCK))
    print("   DB stock==0: %s" % (db_stock == 0))
    print("   Redis gate accurate (==0, not drifted): %s" % (gate_after == "0"))
    print("   RESULT: %s" % ("PASS" if ok else "FAIL"))


if __name__ == "__main__":
    main()
