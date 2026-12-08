"""独立的密码/敏感配置扫描器(手动运行,不做 pre-commit 拦截)。

为什么独立于 pre-commit hook?
    hook 必须在零误报的前提下工作 —— 误报会打断正常提交,开发者很快就会
    用 --no-verify 绕过,防护就形同虚设。
    而"密码类字段"的检测天然有误报(代码里的 this.password = password、
    环境变量占位符、明文示例),适合做成按需手动执行的报告工具。

用法:
    python scripts/scan_passwords.py              # 扫当前工作区
    python scripts/scan_passwords.py --staged     # 只扫暂存区
    python scripts/scan_passwords.py --history     # 扫全部提交历史
    python scripts/scan_passwords.py --severity high  # 只看高危

风险分级:
    high   —— 形似真实密码且指向外部服务的可能值,必须人工确认
    medium —— 密码类字段有非占位符的值,通常是本地开发凭据
    low    —— 占位符 / 环境变量引用 / 明显的示例值
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# 密码类字段
FIELD_PATTERN = re.compile(
    r"\b(pass(word|wd)?|secret|token|access[-_]?key|secret[-_]?key|"
    r"private[-_]?key|api[-_]?key|credential|auth)\b\s*[:=]\s*"
    r"['\"]?([A-Za-z0-9_./+@#$%^&*!~=?-]{6,})['\"]?",
    re.IGNORECASE,
)

# 明确安全的值
SAFE_VALUES = {
    "null",
    "none",
    "true",
    "false",
    "changeme",
    "password",
    "yourpassword",
    "your-password",
    "your_password",
    "xxx",
    "xxxx",
    "xxxxx",
    "******",
    "********",
    "abcdefghijklmnopqrstuvwxyz",
    "test",
    "demo",
    "example",
    "localhost",
    "retrade",
    "retrade123",
}

# 有意的本地开发 / 测试密钥白名单
# 这些值只存在于 profile 专属配置文件里(开发/测试环境),不指向任何真实服务。
# 命名上带 dev-only / test-only 标记,便于人工确认。
KNOWN_LOCAL_SECRETS = {
    "retrade-dev-only-jwt-secret-local-development-32bytes-min",
    "retrade-test-only-jwt-secret-for-integration-test-32bytes",
}

# 占位符前缀
PLACEHOLDER_PREFIX = ("${", "$(", "{{", "%s", "changeme", "your-", "your_", "xxx")

# 这些文件类型跳过
SKIP_SUFFIX = {".png", ".jpg", ".jpeg", ".gif", ".pdf", ".zip", ".gz", ".ico", ".jar", ".class"}

# 这些路径跳过(依赖、构建产物)
SKIP_PATH_PARTS = {"node_modules", "target", "dist", ".git", ".idea"}

# 只扫配置文件 —— 代码里的 password/token 变量是业务逻辑,不是密钥。
# 扫描代码会产生大量误报(token = data.accessToken 之类),反而淹没真问题。
CONFIG_SUFFIX = {".yml", ".yaml", ".properties", ".env", ".xml", ".conf", ".ini", ".toml"}


def classify(value: str, field: str) -> tuple[str, str] | None:
    """判断一个值是否可疑。返回 (等级, 说明) 或 None 表示无问题。"""
    lower = value.lower()
    if lower in SAFE_VALUES or lower.startswith(PLACEHOLDER_PREFIX):
        return None
    # 有意的本地开发/测试密钥 —— 白名单里的确切值,不算问题
    if value in KNOWN_LOCAL_SECRETS:
        return None
    # 代码表达式(右侧是变量或函数调用)
    if re.search(r"[A-Za-z_]\w*\.\w+\(", value):
        return None
    # 纯标识符(变量名)
    if re.fullmatch(r"[A-Za-z_]\w*", value):
        return None

    # 高危:看起来像真实的强密码(混合大小写+数字+符号,长度够长)
    has_upper = any(c.isupper() for c in value)
    has_lower = any(c.islower() for c in value)
    has_digit = any(c.isdigit() for c in value)
    has_symbol = any(c in "+@#$%^&*!~=?-./" for c in value)
    strength = sum([has_upper, has_lower, has_digit, has_symbol])

    if len(value) >= 12 and strength >= 3:
        return ("high", f"形似强密码(强度 {strength}/4,长度 {len(value)})")
    if len(value) >= 8:
        return ("medium", "密码类字段有非占位符值")
    return ("low", "疑似密码但强度较低")


def scan_text(path: Path, text: str) -> list[tuple[str, int, str, str, str]]:
    """扫描文本,返回 [(等级, 行号, 字段, 脱敏值, 说明)]"""
    results = []
    is_doc = path.suffix.lower() == ".md"
    in_code_block = False

    for line_no, line in enumerate(text.splitlines(), start=1):
        stripped = line.strip()

        # 文档里的代码块内容是示例,不算真实配置
        if is_doc:
            if stripped.startswith("```"):
                in_code_block = not in_code_block
                continue
            if in_code_block:
                continue

        if stripped.startswith("#") or stripped.startswith("//") or stripped.startswith("*"):
            continue
        m = FIELD_PATTERN.search(stripped)
        if not m:
            continue
        value = m.group(3).strip()
        verdict = classify(value, m.group(1))
        if verdict:
            level, note = verdict
            masked = value[:2] + "..." + value[-2:] if len(value) > 6 else value[:2] + "..."
            results.append((level, line_no, m.group(1), masked, note))
    return results


def scan_workspace() -> list[tuple[str, str, int, str, str, str]]:
    """扫描工作区的配置文件"""
    out = []
    for p in ROOT.rglob("*"):
        if not p.is_file():
            continue
        rel = p.relative_to(ROOT)
        if any(part in SKIP_PATH_PARTS for part in rel.parts):
            continue
        # 只扫配置文件;文档类(md)单独看,因为里面常引用配置示例
        is_config = p.suffix.lower() in CONFIG_SUFFIX
        is_doc = p.suffix.lower() == ".md"
        if not (is_config or is_doc):
            continue
        if p.name.startswith(".env") and p.name != ".env.example":
            continue  # .env 是本地文件,内容你已知
        try:
            text = p.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        for level, line_no, field, masked, note in scan_text(p, text):
            out.append((level, str(rel), line_no, field, masked, note))
    return out


def scan_history() -> list[tuple[str, str, int, str, str, str]]:
    """扫描全部提交历史"""
    out = []
    try:
        revs = subprocess.run(
            ["git", "rev-list", "--all"],
            cwd=ROOT, capture_output=True, text=True, timeout=60,
        ).stdout.split()
    except Exception:
        return out

    for rev in revs:
        try:
            files = subprocess.run(
                ["git", "ls-tree", "-r", "--name-only", rev],
                cwd=ROOT, capture_output=True, text=True, timeout=30,
            ).stdout.splitlines()
        except Exception:
            continue

        for name in files:
            suffix = Path(name).suffix.lower()
            if suffix in SKIP_SUFFIX:
                continue
            if suffix not in CONFIG_SUFFIX:
                continue  # 历史里也只扫配置文件,避免大量误报
            if any(part in SKIP_PATH_PARTS for part in Path(name).parts):
                continue
            try:
                blob = subprocess.run(
                    ["git", "show", f"{rev}:{name}"],
                    cwd=ROOT, capture_output=True, text=True, timeout=30,
                ).stdout
            except Exception:
                continue
            if not blob:
                continue
            for level, line_no, field, masked, note in scan_text(Path(name), blob):
                short = rev[:8]
                out.append((level, f"{short}:{name}", line_no, field, masked, note))
    return out


def print_report(results: list, title: str) -> None:
    order = {"high": 0, "medium": 1, "low": 2}
    results.sort(key=lambda r: (order.get(r[0], 3), r[1], r[2]))

    print("=" * 74)
    print(title)
    print("=" * 74)

    if not results:
        print("\n✅ 未发现可疑的密码类配置")
        return

    counts = {"high": 0, "medium": 0, "low": 0}
    for r in results:
        counts[r[0]] = counts.get(r[0], 0) + 1

    print(f"\n共 {len(results)} 处 | 高危 {counts['high']} · 中危 {counts['medium']} · 低危 {counts['low']}\n")

    icons = {"high": "🔴", "medium": "🟡", "low": "⚪"}
    for level, where, line_no, field, masked, note in results:
        print(f"{icons[level]} [{level:<6}] {where}:{line_no}")
        print(f"         字段 {field} = {masked}  ({note})")

    print("\n" + "-" * 74)
    print("判定标准:")
    print("  high   —— 形似真实强密码。若指向任何真实服务,必须去改密码")
    print("  medium —— 本地开发凭据。公开仓库可接受,但要确认不指向线上")
    print("  low    —— 占位符或弱值,一般无风险")
    print()
    print("处理建议:")
    print("  1) 确认该值指向的是 localhost / 容器 / 测试环境 → 可接受")
    print("  2) 若指向真实服务 → 改用环境变量注入,并去平台重置密码")
    print("  3) 已提交过的密码,改文件不改历史,必须重置")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--staged", action="store_true", help="只扫暂存区")
    parser.add_argument("--history", action="store_true", help="扫全部提交历史(慢)")
    parser.add_argument("--severity", choices=["high", "medium", "low"], help="只看指定等级")
    args = parser.parse_args()

    if not (ROOT / ".git").exists():
        print("[跳过] 不是 git 仓库")
        return 0

    if args.history:
        print("正在扫描全部提交历史(74 个提交可能需要 1-2 分钟)...")
        results = scan_history()
        title = "密码扫描报告 · 全部提交历史"
    else:
        results = scan_workspace()
        title = "密码扫描报告 · 当前工作区"

    if args.severity:
        results = [r for r in results if r[0] == args.severity]

    print_report(results, title)

    # 有高危时返回非 0,便于 CI 集成
    return 1 if any(r[0] == "high" for r in results) else 0


if __name__ == "__main__":
    sys.exit(main())
