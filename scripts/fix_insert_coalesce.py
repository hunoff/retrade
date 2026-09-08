#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
fix_insert_coalesce.py
======================
统一的 MyBatis 注解式 @Insert 修复脚本（M5 步骤2 辅助）。

问题根因
--------
业务 Mapper 用注解式 `@Insert("INSERT INTO t (col1, col2, ...) VALUES (#{a}, #{b}, ...)"
（Java 多行 `+ "..."` 拼接）。当 Service 不显式给「有 DB 默认值的列」赋值时，
MyBatis 会把实体字段的 null 作为 NULL 显式写入，覆盖掉 DB 默认值，
从而触发 `Column 'xxx' cannot be null` / NOT NULL 约束异常（生产同款 bug，
集成测试正确捕获）。

修复策略
--------
对每一个 @Insert 中「在 defaulted_full.txt 里登记了默认值的列」，将其对应的值
包裹为 `COALESCE(#{field}, <默认值>)`：
  - 字段非 null  → 原值，行为不变
  - 字段为 null  → 退回 DB 默认值，不再报约束异常
这是纯增量、零语义变更的安全修复。

实现要点（修正此前脚本的三个 bug）
-----------------------------------
1. 正确解析 Java 字符串拼接：扫描 `@Insert(` 后的字符，跟踪引号状态，
   把所有 `"..."` 片段拼接成干净 SQL（不再把 `+ "deleted` 误认成列名）。
2. 支持 `INSERT IGNORE INTO`（正则捕获 IGNORE 关键字并原样保留）。
3. 跳过 `<script>` 动态 SQL 与不匹配 `INSERT ... VALUES` 形式的注解（不改坏）。
4. 反向逐处替换，避免同一文件多 @Insert 时索引错位。

用法
----
    python3 scripts/fix_insert_coalesce.py            # 实际改写
    python3 scripts/fix_insert_coalesce.py --dry-run   # 仅打印将要做的改动
"""
import os
import re
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULTS_FILE = os.path.join(REPO_ROOT, "defaulted_full.txt")


def load_defaults(path):
    """defaulted_full.txt: 表名\\t列名\\t默认值\\t类型  ->  {table: {col: default}}"""
    table_defaults = {}
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line.strip():
                continue
            parts = line.split("\t")
            if len(parts) < 3:
                continue
            table, col, default = parts[0].strip(), parts[1].strip(), parts[2].strip()
            table_defaults.setdefault(table, {})[col] = default
    return table_defaults


INSERT_ANNOT_RE = re.compile(r'@Insert\s*\(')


def find_insert_spans(text):
    """返回 [(start, end, raw_sql), ...]，正确跳过 Java 字符串拼接里的引号与括号。"""
    spans = []
    i = 0
    n = len(text)
    while True:
        m = INSERT_ANNOT_RE.search(text, i)
        if not m:
            break
        p = m.end()  # 指向 '(' 之后
        depth = 1
        in_str = False
        esc = False
        fragments = []
        cur = []
        j = p
        while j < n:
            c = text[j]
            if in_str:
                if esc:
                    cur.append(c)
                    esc = False
                elif c == '\\':
                    cur.append(c)
                    esc = True
                elif c == '"':
                    in_str = False
                    fragments.append(''.join(cur))
                    cur = []
                else:
                    cur.append(c)
            else:
                if c == '"':
                    in_str = True
                elif c == '(':
                    depth += 1
                elif c == ')':
                    depth -= 1
                    if depth == 0:
                        j += 1
                        break
            j += 1
        raw = ''.join(fragments)
        spans.append((m.start(), j, raw))
        i = j
    return spans


def parse_insert(raw):
    """解析干净 SQL，返回 (ignore:bool, table, [cols], [vals]) 或 None。"""
    m = re.match(
        r'\s*INSERT\s+(IGNORE\s+)?INTO\s+`?(\w+)`?\s*\((.+?)\)\s+VALUES\s*\((.+)\)\s*;?\s*$',
        raw, re.IGNORECASE | re.DOTALL)
    if not m:
        return None
    ignore = m.group(1) is not None
    table = m.group(2)
    cols = [c.strip() for c in m.group(3).split(',')]
    vals = [v.strip() for v in m.group(4).split(',')]
    if len(cols) != len(vals):
        return None
    return ignore, table, cols, vals


def build_new_sql(ignore, table, cols, vals, defaults):
    """对默认列包裹 COALESCE；若没有任何改动返回 None。"""
    table_def = defaults.get(table)
    if not table_def:
        return None
    new_vals = list(vals)
    changed = False
    for idx, col in enumerate(cols):
        if col in table_def and vals[idx].startswith("#{"):
            # 仅包裹「绑定到实体字段、可能为 null」的值；
            # 若原 SQL 已硬编码具体值/函数（如 0、NOW(3)），无 null 风险，保持原样。
            default = table_def[col]
            new_vals[idx] = "COALESCE(%s, %s)" % (vals[idx], default)
            changed = True
    if not changed:
        return None
    prefix = "IGNORE " if ignore else ""
    head = "INSERT %sINTO %s (%s)" % (prefix, table, ", ".join(cols))
    tail = "VALUES (%s)" % ", ".join(new_vals)
    return head + " " + tail


def emit_annotation(original_indent, new_sql):
    """把新 SQL 还原成两片段 Java 字符串字面量（列子句一行，VALUES 一行）。"""
    head, _, tail = new_sql.partition(" VALUES ")
    part1 = head + " "          # "INSERT ...INTO t (cols) "
    part2 = "VALUES " + tail    # "VALUES (vals)"
    cont = original_indent + "        "  # 续行缩进（原 8 空格）
    return '@Insert("%s"\n%s+ "%s")' % (part1, cont, part2)


def process_file(path, defaults, dry_run, log):
    with open(path, "r", encoding="utf-8") as f:
        text = f.read()
    spans = find_insert_spans(text)
    if not spans:
        return False
    replacements = []  # (start, end, new_annotation)
    for start, end, raw in spans:
        parsed = parse_insert(raw)
        if not parsed:
            continue
        ignore, table, cols, vals = parsed
        new_sql = build_new_sql(ignore, table, cols, vals, defaults)
        if not new_sql:
            continue
        # 计算 @Insert 所在行的缩进
        line_start = text.rfind('\n', 0, start) + 1
        indent = text[line_start:start]
        new_annotation = emit_annotation(indent, new_sql)
        replacements.append((start, end, new_annotation))
        log.append((path, table, cols, vals, new_sql))
    if not replacements:
        return False
    if dry_run:
        return True
    # 反向替换，避免索引错位
    new_text = text
    for start, end, new_annotation in sorted(replacements, key=lambda r: r[0], reverse=True):
        new_text = new_text[:start] + new_annotation + new_text[end:]
    with open(path, "w", encoding="utf-8") as f:
        f.write(new_text)
    return True


def main():
    dry_run = "--dry-run" in sys.argv
    defaults = load_defaults(DEFAULTS_FILE)
    print("defaults loaded: %d tables" % len(defaults))
    print("mode: %s" % ("DRY-RUN (no writes)" if dry_run else "APPLY"))

    mapper_files = []
    for root, _, files in os.walk(REPO_ROOT):
        if "target" in root.split(os.sep):
            continue
        for fn in files:
            if fn.endswith("Mapper.java") and "/retrade-" in ("/" + os.path.relpath(root, REPO_ROOT).replace("\\", "/") + "/"):
                mapper_files.append(os.path.join(root, fn))
    mapper_files.sort()

    changed_files = 0
    log = []
    for path in mapper_files:
        rel = os.path.relpath(path, REPO_ROOT)
        if process_file(path, defaults, dry_run, log):
            changed_files += 1
            print("  [CHANGED] %s" % rel)
        else:
            print("  [skip]    %s" % rel)

    print("\n=== COALESCE changes (%d files) ===" % changed_files)
    for path, table, cols, vals, new_sql in log:
        print("\n* %s  (table=%s)" % (os.path.relpath(path, REPO_ROOT), table))
        print("    %s" % new_sql)

    if dry_run:
        print("\nDRY-RUN done. Re-run without --dry-run to apply.")


if __name__ == "__main__":
    main()
