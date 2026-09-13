#!/usr/bin/env python3
# 闲转 M5 步骤3 · 轻量并发时延探针（查询路径）
# 目的：在已灌入代表性数据的 retrade_test 上，对本机 MySQL 跑步骤3 的 10 条高频查询，
#       采集 P50/P95/P99 与吞吐，作为「索引命中后单库查询路径时延」的实测下界。
# 说明：仅测单库查询路径（无应用层 join/序列化），非全链路压测；本地、3000 行/表、可调并发。
import pymysql, random, time, statistics
from concurrent.futures import ThreadPoolExecutor

DB = dict(host="127.0.0.1", port=3306, user="root", password="123456",
          database="retrade_test", autocommit=True,
          cursorclass=pymysql.cursors.Cursor)

# (标签, SQL, 取值函数) —— 对应 sql/perf_explain.sql 的 10 条查询
QUERIES = [
    ("review/by_product",        "SELECT * FROM review WHERE product_id=%s ORDER BY created_at DESC LIMIT 20",            lambda: (random.randint(1,3000),)),
    ("notification/by_member",   "SELECT * FROM notification WHERE member_id=%s ORDER BY created_at DESC LIMIT 20",       lambda: (random.randint(1,200),)),
    ("product/seller_status",    "SELECT * FROM product WHERE seller_id=%s AND status=2 ORDER BY created_at DESC LIMIT 20", lambda: (random.randint(1,50),)),
    ("wallet/by_user",           "SELECT * FROM wallet_transactions WHERE user_id=%s ORDER BY created_at DESC LIMIT 20",  lambda: (random.randint(1,200),)),
    ("orders/by_product",        "SELECT * FROM orders WHERE product_id=%s ORDER BY created_at DESC LIMIT 20",            lambda: (random.randint(1,3000),)),
    ("payment/user_status",      "SELECT * FROM payment WHERE user_id=%s AND status=2",                                  lambda: (random.randint(1,200),)),
    ("after_sale/user_status",   "SELECT * FROM after_sale WHERE user_id=%s AND status=0",                              lambda: (random.randint(1,200),)),
    ("message/by_receiver",      "SELECT * FROM message WHERE receiver_id=%s ORDER BY created_at DESC LIMIT 20",        lambda: (random.randint(1,200),)),
    ("orders/buyer_status",      "SELECT * FROM orders WHERE buyer_id=%s AND status=3",                                lambda: (random.randint(1,200),)),
    ("notification/member_read",  "SELECT * FROM notification WHERE member_id=%s AND is_read=0",                       lambda: (random.randint(1,200),)),
]

THREADS = 20
ITERS_PER_THREAD = 200   # 每个查询共 THREADS*ITERS_PER_THREAD 次执行
WARMUP = 50

def run_one(sql, gen):
    conn = pymysql.connect(**DB)
    try:
        with conn.cursor() as cur:
            for _ in range(WARMUP):
                cur.execute(sql, gen()); cur.fetchall()
            lat = []
            for _ in range(ITERS_PER_THREAD):
                t0 = time.perf_counter()
                cur.execute(sql, gen()); cur.fetchall()
                lat.append((time.perf_counter()-t0)*1000)
            return lat
    finally:
        conn.close()

def pct(data, p):
    data.sort()
    k = max(0, min(len(data)-1, int(round((p/100)*(len(data)-1)))))
    return data[k]

def main():
    print(f"并发 {THREADS} · 每查询执行 {THREADS*ITERS_PER_THREAD} 次（含 {WARMUP} 次预热）· 库 retrade_test")
    print(f"{'查询':<26}{'P50(ms)':>9}{'P95(ms)':>9}{'P99(ms)':>9}{'max(ms)':>9}{'QPS':>9}")
    for label, sql, gen in QUERIES:
        with ThreadPoolExecutor(max_workers=THREADS) as ex:
            t0 = time.perf_counter()
            res = list(ex.map(lambda _: run_one(sql, gen), range(THREADS)))
            wall = time.perf_counter()-t0
        lat = [x for sub in res for x in sub]
        total = len(lat)
        qps = total/wall
        print(f"{label:<26}{pct(lat,50):>9.2f}{pct(lat,95):>9.2f}{pct(lat,99):>9.2f}{max(lat):>9.2f}{qps:>9.0f}")

if __name__ == "__main__":
    main()
