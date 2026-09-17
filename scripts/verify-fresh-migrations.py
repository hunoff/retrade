#!/usr/bin/env python
"""在「全新隔离库」上校验 Flyway 迁移能否干净执行。

—— 为什么需要这个脚本 ——
本机 retrade_test 的 flyway_schema_history 早已写满（baseline + V1.00–V1.07），
且 application-test.yml 里 validate-on-migrate: false。于是：
  * 本机跑测试时 Flyway 是 **no-op**，迁移脚本根本不重跑；
  * checksum 也从不校验。
后果：某个迁移在「首次成功执行之后」被修改（或 V1.00 里加了 V1.07 也会加的索引），
本机永远发现不了，而 CI 每次都在**全新库**上从头执行 → CI 红、本机绿，且极难定位。

本脚本在隔离库上复刻 CI 的建库流程，把这类问题在本地就暴露出来。

—— 用法 ——
    <managed python> scripts/verify-fresh-migrations.py
    <managed python> scripts/verify-fresh-migrations.py --drop   # 清理探针库

—— 说明 ——
* 只创建/操作探针库 retrade_probe，**绝不动 retrade_test / retrade**。
* 默认连接 -h127.0.0.1 -uroot -p123456；如需改动，改下方常量即可。
"""
import os
import subprocess
import sys

MYSQL = r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
BASE = ["-h127.0.0.1", "-uroot", "-p123456", "--default-character-set=utf8mb4"]
DB = "retrade_probe"
BASE_SCHEMA = ["sql/ry_20260417.sql", "sql/quartz.sql"]
MIGRATION_DIR = "ruoyi-admin/src/main/resources/db/migration"


def run(sql, db=DB):
    """执行 SQL。sql 可为 str 或 bytes（迁移文件直接读 bytes 以免编码问题）。"""
    if isinstance(sql, str):
        sql = sql.encode("utf-8")
    p = subprocess.run([MYSQL] + BASE + ([db] if db else []),
                       input=sql, capture_output=True)
    err = p.stderr.decode("utf-8", "replace")
    err = "\n".join(l for l in err.splitlines() if "Using a password" not in l).strip()
    return p.returncode, err


def main():
    if "--drop" in sys.argv:
        rc, e = run(f"DROP DATABASE IF EXISTS {DB};", db=None)
        print(f"dropped {DB}: rc={rc} {e[:200]}")
        return 0

    rc, e = run(f"DROP DATABASE IF EXISTS {DB}; CREATE DATABASE {DB} CHARACTER SET utf8mb4;",
                db=None)
    print(f"[1] create virgin db {DB}: rc={rc} {e[:200]}")
    if rc != 0:
        return 1

    print("[2] import base schema (same as CI)")
    for f in BASE_SCHEMA:
        rc, e = run(open(f, "rb").read())
        print(f"    {f:26s} rc={rc} {'OK' if rc == 0 else '*** FAIL ***'}")
        if e:
            print("       >> " + e[:600].replace("\n", "\n       >> "))

    print("[3] apply migrations in order on the virgin db")
    failures = []
    for f in sorted(os.listdir(MIGRATION_DIR)):
        if not f.endswith(".sql"):
            continue
        rc, e = run(open(os.path.join(MIGRATION_DIR, f), "rb").read())
        print(f"    {f:46s} rc={rc} {'OK' if rc == 0 else '*** FAIL ***'}")
        if e:
            print("       >> " + e[:900].replace("\n", "\n       >> "))
        if rc != 0:
            failures.append(f)

    print()
    if failures:
        print("RESULT: FAIL on virgin db -> " + ", ".join(failures))
        print(f"        (probe db kept for inspection; clean up: --drop)")
        return 1
    print("RESULT: all migrations apply cleanly on a virgin db")
    return 0


if __name__ == "__main__":
    sys.exit(main())
