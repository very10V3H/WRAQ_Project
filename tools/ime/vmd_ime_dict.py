#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把 VMD 模组的中文名词导出成输入法词库。

数据源：src/main/resources/assets/vmd/lang/zh_cn.json 的 value（物品/效果/按键/方块/实体名），
以及 Java 源码中的怪物名（mobName 字段与 super(...Te.s("...")) 构造参数）。
产物：纯词表、搜狗细胞词库严格版（UTF-8/GBK）、拼音 TSV、Rime 词典、清单、README 副本与 zip。

用法示例（在任意目录均可运行）：
    tools/ime/.venv/Scripts/python.exe -X utf8 tools/ime/vmd_ime_dict.py
    python tools/ime/vmd_ime_dict.py --pinyin off --out build/ime
    python tools/ime/vmd_ime_dict.py --no-java          # 只收语言文件与手工补充词

仅用标准库；pypinyin 为可选依赖（缺失时自动跳过拼音产物并给出警告）。
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import zipfile
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
TOOLS_IME = ROOT / "tools" / "ime"

DEFAULT_LANG = "src/main/resources/assets/vmd/lang/zh_cn.json"
DEFAULT_OUT = "build/ime"
DEFAULT_JAVA_ROOT = "src/main/java/fun/wraq"
DEFAULT_MIN_LEN = 2
DEFAULT_MAX_LEN = 20
MAX_SOGOU_LEN = 10
SOGOU_MIN_LEN = 2

EXTRA_TERMS_PATH = TOOLS_IME / "extra_terms.txt"
README_SRC_PATH = TOOLS_IME / "README.md"
BUILD_GRADLE_PATH = ROOT / "build.gradle"

HAN_RE = re.compile(r"[\u4e00-\u9fff]")
ASCII_RE = re.compile(r"[A-Za-z0-9]")
VERSION_RE = re.compile(r"(?m)^\s*version\s*=\s*['\"]([^'\"]+)['\"]\s*$")

# Java 怪物名：mobName 字段；以及怪物控制类超类构造里的第一个 Te.s("...") 字面量。
MOB_NAME_RE = re.compile(r'String\s+mobName\s*=\s*"([^"]*)"')
MOB_CLASS_RE = re.compile(
    r"\bclass\s+\w+\s+extends\s+(?:MobSpawnController|NoTeamInstance|NewTeamInstance)\b"
)
SUPER_MOB_NAME_RE = re.compile(r'super\([^;]{0,400}?Te\.s\(\s*"([^"]*)"', re.S)

# 句子标点 + 格式化/控制字符：这些不是「名词」，一律丢弃。
BAD_CHARS = set("。！？；：，、…%§\n\r")


class VmdError(Exception):
    """可预期的用户侧错误（缺文件、参数非法等），由 main 转成中文提示 + exit 1。"""


class ImeArgumentParser(argparse.ArgumentParser):
    """让 argparse 的参数错误也走中文错误 + exit 1。"""

    def error(self, message: str):  # noqa: D401 - argparse 约定
        raise VmdError(f"参数错误：{message}")


def die(message: str) -> None:
    raise VmdError(message)


def resolve_from_root(value: str) -> Path:
    """相对路径按仓库根解析，绝对路径原样使用。"""
    path = Path(value)
    return path if path.is_absolute() else ROOT / path


def rel(path: Path) -> str:
    """输出用：仓库内路径显示为 posix 相对路径。"""
    try:
        return path.resolve().relative_to(ROOT).as_posix()
    except ValueError:
        return str(path)


def read_version() -> str:
    try:
        text = BUILD_GRADLE_PATH.read_text(encoding="utf-8")
    except OSError as exc:
        die(f"读取 build.gradle 失败：{BUILD_GRADLE_PATH}（{exc}）")
    match = VERSION_RE.search(text)
    if not match:
        die("未能从 build.gradle 解析 version（期望形如 version = '3.0.0'）")
    return match.group(1)


def load_lang(path: Path) -> dict[str, str]:
    if not path.is_file():
        die(f"语言文件不存在：{rel(path)}")
    try:
        raw = json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        die(f"语言文件不是合法 JSON：{rel(path)}（{exc}）")
    except OSError as exc:
        die(f"读取语言文件失败：{rel(path)}（{exc}）")
    if not isinstance(raw, dict):
        die(f"语言文件顶层应为 JSON 对象：{rel(path)}")
    return {str(k): str(v) for k, v in raw.items()}


def parse_categories(value: str | None, available: set[str]) -> set[str]:
    if not value:
        return set(available)
    wanted = {part.strip() for part in value.split(",") if part.strip()}
    if not wanted:
        die("--categories 为空；不传该参数表示全部类别")
    unknown = sorted(wanted - available)
    if unknown:
        die(
            "--categories 含未知类别："
            + "、".join(unknown)
            + "；可用类别："
            + "、".join(sorted(available))
        )
    return wanted


def classify(term: str, min_len: int, max_len: int, drop_ascii: bool) -> str | None:
    """返回丢弃原因；None 表示保留。顺序与 README 的过滤规则一致。"""
    if not HAN_RE.search(term):
        return "无汉字"
    if any(ch in BAD_CHARS for ch in term):
        return "含非法字符（% § 换行或句读标点）"
    if not (min_len <= len(term) <= max_len):
        return f"长度不在 [{min_len}, {max_len}] 内"
    if drop_ascii and ASCII_RE.search(term):
        return "含 ASCII 字母/数字（--drop-ascii）"
    return None


def is_pure_han(term: str) -> bool:
    return bool(term) and all("\u4e00" <= ch <= "\u9fff" for ch in term)


def load_extra_terms() -> list[str]:
    if not EXTRA_TERMS_PATH.is_file():
        return []
    terms: list[str] = []
    seen: set[str] = set()
    for line in EXTRA_TERMS_PATH.read_text(encoding="utf-8").splitlines():
        term = line.strip()
        if not term or term.startswith("#") or term in seen:
            continue
        seen.add(term)
        terms.append(term)
    return terms


@dataclass
class JavaMobScan:
    """Java 源码怪物名的扫描结果（统计 + 待并入的名字）。"""

    root: Path
    files: int
    files_with_mob_name: int
    files_with_mob_class: int
    mob_name_hits: int
    super_hits: int
    names: list[str]  # 已按源码顺序去重
    filter_counts: dict[str, int] = field(default_factory=dict)
    skipped_seen: list[str] = field(default_factory=list)
    added: list[str] = field(default_factory=list)


def scan_java_mob_names(java_root: Path) -> JavaMobScan:
    """遍历 Java 源码抽取怪物名，按源码顺序去重。

    两条规则：
    1. 所有 `String mobName = "..."` 的字面量；
    2. `extends MobSpawnController|NoTeamInstance|NewTeamInstance` 的类里，
       超类构造 `super(...)` 中第一个 `Te.s("...")` 的字面量。
    """
    if not java_root.is_dir():
        die(
            f"Java 源码目录不存在：{rel(java_root)}"
            "（可用 --java-root 指定，或 --no-java 关闭怪物名抽取）"
        )
    files = sorted(java_root.rglob("*.java"))
    if not files:
        die(f"Java 源码目录下没有 .java 文件：{rel(java_root)}")

    names: list[str] = []
    seen: set[str] = set()
    mob_name_hits = 0
    super_hits = 0
    files_with_mob_name = 0
    files_with_mob_class = 0
    for path in files:
        try:
            text = path.read_text(encoding="utf-8", errors="replace")
        except OSError as exc:
            die(f"读取 Java 源码失败：{rel(path)}（{exc}）")
        hits = MOB_NAME_RE.findall(text)
        if hits:
            files_with_mob_name += 1
            mob_name_hits += len(hits)
        candidates = list(hits)
        if MOB_CLASS_RE.search(text):
            files_with_mob_class += 1
            match = SUPER_MOB_NAME_RE.search(text)
            if match:
                candidates.append(match.group(1))
                super_hits += 1
        for raw in candidates:
            term = raw.strip()
            if not term or term in seen:
                continue
            seen.add(term)
            names.append(term)
    return JavaMobScan(
        root=java_root,
        files=len(files),
        files_with_mob_name=files_with_mob_name,
        files_with_mob_class=files_with_mob_class,
        mob_name_hits=mob_name_hits,
        super_hits=super_hits,
        names=names,
    )


def load_pypinyin(mode: str):
    """返回 pypinyin 模块或 None；auto/on 缺失时都只警告，不中断。"""
    if mode == "off":
        return None
    try:
        import pypinyin  # type: ignore
    except ImportError:
        print(
            "警告：未检测到 pypinyin，已跳过拼音相关产物"
            "（vmd_words_pinyin.tsv、rime/vmd.dict.yaml）；纯词表仍正常生成。\n"
            "      需要拼音产物时请用带 pypinyin 的 venv："
            "tools\\ime\\.venv\\Scripts\\python.exe -m pip install pypinyin",
            file=sys.stderr,
        )
        return None
    return pypinyin


def pinyin_code(pypinyin, term: str) -> str:
    syllables = pypinyin.lazy_pinyin(
        term,
        style=pypinyin.Style.NORMAL,
        errors=lambda chunk: [chunk],
    )
    return " ".join(syllables)


def clean_outputs(out_dir: Path) -> None:
    """删除本脚本已知的旧产物，避免 --pinyin off 时残留上一次的拼音文件。"""
    names = [
        "vmd_words.txt",
        "vmd_sogou_cell.txt",
        "vmd_sogou_cell_gbk.txt",
        "vmd_words_pinyin.tsv",
        "MANIFEST.txt",
        "README.md",
        "rime/vmd.dict.yaml",
    ]
    for name in names:
        target = out_dir / name
        if target.is_file():
            target.unlink()
    for stale_zip in out_dir.glob("vmd-ime-dict-*.zip"):
        if stale_zip.is_file():
            stale_zip.unlink()


def write_utf8_lines(path: Path, lines: list[str]) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("".join(line + "\n" for line in lines), encoding="utf-8", newline="\n")
    return len(lines)


def write_gbk_lines(path: Path, lines: list[str]) -> tuple[int, list[str]]:
    """GBK 写词表；无法用 GBK 表示的条目跳过并返回。"""
    path.parent.mkdir(parents=True, exist_ok=True)
    written: list[str] = []
    skipped: list[str] = []
    for line in lines:
        try:
            line.encode("gbk")
        except UnicodeEncodeError:
            skipped.append(line)
            continue
        written.append(line)
    path.write_text(
        "".join(line + "\n" for line in written), encoding="gbk", newline="\n"
    )
    return len(written), skipped


def write_zip(zip_path: Path, members: list[tuple[str, Path]]) -> None:
    """固定时间戳，保证同样的输入得到同样字节的 zip。"""
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as archive:
        for arcname, path in members:
            info = zipfile.ZipInfo(arcname, date_time=(1980, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o100644 << 16
            archive.writestr(info, path.read_bytes())


def build_manifest(
    *,
    version: str,
    now: str,
    lang_path: Path,
    total_keys: int,
    selected_categories: set[str],
    category_dropped: int,
    duplicate_values: int,
    filter_counts: dict[str, int],
    word_count: int,
    extra_terms: list[str],
    extra_skipped: dict[str, int],
    mob_scan: JavaMobScan | None,
    mob_added: list[str],
    min_len: int,
    max_len: int,
    drop_ascii: bool,
    pinyin_mode: str,
    pinyin_available: bool,
    outputs: list[tuple[str, str]],
) -> str:
    pinyin_state = (
        "已关闭（--pinyin off）"
        if pinyin_mode == "off"
        else ("可用" if pinyin_available else "不可用，已跳过拼音产物")
    )
    lines: list[str] = [
        "VMD 输入法词库生成清单",
        "=" * 52,
        f"生成时间: {now}",
        f"模组版本: {version}",
        f"数据源: {rel(lang_path)}",
        f"源 key 总数: {total_keys}",
        f"选中类别: {', '.join(sorted(selected_categories)) or '(无)'}",
        f"长度范围: {min_len}..{max_len}",
        f"--drop-ascii: {'是' if drop_ascii else '否'}",
        f"--pinyin: {pinyin_mode}（pypinyin {pinyin_state}）",
        f"手工补充词: 新增 {len(extra_terms)} 条（{rel(EXTRA_TERMS_PATH)}）",
    ]
    if mob_scan is not None:
        lines.append(
            f"Java 怪物名: 扫描 {mob_scan.files} 个 .java，抽出 {len(mob_scan.names)} 个不重复名字"
            f"（mobName 字段 {mob_scan.mob_name_hits} 处 / 构造器 {mob_scan.super_hits} 处），"
            f"并入 {len(mob_added)} 条，过滤 {sum(mob_scan.filter_counts.values())} 条"
        )
    lines.extend(
        [
        "",
        "条目过滤统计",
        "-" * 52,
        f"按类别过滤丢弃: {category_dropped}",
        f"重复 value 丢弃: {duplicate_values}",
        ]
    )
    for reason, count in filter_counts.items():
        lines.append(f"过滤「{reason}」: {count}")
    if extra_skipped:
        lines.append(
            "手工补充词丢弃: "
            + "，".join(f"{reason}={count}" for reason, count in extra_skipped.items())
        )
    lines.extend(
        [
            f"最终词表: {word_count}",
            "",
            "产物条数",
            "-" * 52,
        ]
    )
    for name, line in outputs:
        lines.append(f"{name}: {line}")
    lines.append("")
    lines.append("说明：vmd_sogou_cell*.txt 为搜狗细胞词库严格版（纯汉字、2..10 字）。")
    return "\n".join(lines) + "\n"


def run(args: argparse.Namespace) -> int:
    lang_path = resolve_from_root(args.lang)
    out_dir = resolve_from_root(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    version = args.version or read_version()
    if args.min_len < 1:
        die("--min-len 必须 >= 1")
    if args.max_len < args.min_len:
        die("--max-len 不能小于 --min-len")

    lang = load_lang(lang_path)
    total_keys = len(lang)
    prefixes = {key.split(".", 1)[0] for key in lang}
    selected_categories = parse_categories(args.categories, prefixes)

    # 1) 抽 value：按源顺序去重
    values: list[str] = []
    seen: set[str] = set()
    category_dropped = 0
    duplicate_values = 0
    for key, value in lang.items():
        if key.split(".", 1)[0] not in selected_categories:
            category_dropped += 1
            continue
        term = value.strip()
        if term in seen:
            duplicate_values += 1
            continue
        seen.add(term)
        values.append(term)

    # 2) 过滤规则 2~5
    filter_counts: dict[str, int] = {}
    words: list[str] = []
    for term in values:
        reason = classify(term, args.min_len, args.max_len, args.drop_ascii)
        if reason is None:
            words.append(term)
        else:
            filter_counts[reason] = filter_counts.get(reason, 0) + 1

    # 3) 合并手工补充词（同样过滤；已存在则不重复）
    extra_skipped: dict[str, int] = {}
    extra_added: list[str] = []
    for term in load_extra_terms():
        if term in seen:
            continue
        seen.add(term)
        reason = classify(term, args.min_len, args.max_len, args.drop_ascii)
        if reason is None:
            words.append(term)
            extra_added.append(term)
        else:
            extra_skipped[reason] = extra_skipped.get(reason, 0) + 1

    # 3.5) 合并 Java 源码中的怪物名（同样过滤；已存在则不重复）
    mob_scan: JavaMobScan | None = None
    mob_added: list[str] = []
    if args.java:
        mob_scan = scan_java_mob_names(resolve_from_root(args.java_root))
        for term in mob_scan.names:
            if term in seen:
                continue
            seen.add(term)
            reason = classify(term, args.min_len, args.max_len, args.drop_ascii)
            if reason is None:
                words.append(term)
                mob_added.append(term)
            else:
                mob_scan.filter_counts[reason] = mob_scan.filter_counts.get(reason, 0) + 1

    pure_han_words = [term for term in words if is_pure_han(term)]
    strict_words = [
        term
        for term in pure_han_words
        if SOGOU_MIN_LEN <= len(term) <= MAX_SOGOU_LEN
    ]

    # 4) 拼音产物
    pypinyin = load_pypinyin(args.pinyin)
    pinyin_tsv: list[str] = []
    rime_entries: list[str] = []
    rime_bad = 0
    tsv_bad = 0
    if pypinyin is not None:
        for term in pure_han_words:
            code = pinyin_code(pypinyin, term)
            if len(code.split()) != len(term):
                tsv_bad += 1
                rime_bad += 1
                continue
            pinyin_tsv.append(f"{term}\t{code}")
            rime_entries.append(f"{term}\t{code}")

    # 5) 清理旧产物后写文件
    clean_outputs(out_dir)
    now = datetime.now().astimezone().isoformat(timespec="seconds")

    word_count = len(words)
    outputs: list[tuple[str, str]] = []
    zip_members: list[tuple[str, Path]] = []

    words_path = out_dir / "vmd_words.txt"
    if args.encoding == "gbk":
        gbk_count, gbk_skipped = write_gbk_lines(words_path, words)
        outputs.append(
            (
                "vmd_words.txt",
                f"{gbk_count} 条（GBK 编码"
                + (f"，{len(gbk_skipped)} 条无法用 GBK 表示已跳过" if gbk_skipped else "")
                + "）",
            )
        )
    else:
        gbk_count = write_utf8_lines(words_path, words)
        outputs.append(("vmd_words.txt", f"{gbk_count} 条（UTF-8）"))
    zip_members.append(("vmd_words.txt", words_path))

    sogou_path = out_dir / "vmd_sogou_cell.txt"
    write_utf8_lines(sogou_path, strict_words)
    outputs.append(("vmd_sogou_cell.txt", f"{len(strict_words)} 条"))
    zip_members.append(("vmd_sogou_cell.txt", sogou_path))

    sogou_gbk_path = out_dir / "vmd_sogou_cell_gbk.txt"
    sogou_gbk_count, sogou_gbk_skipped = write_gbk_lines(sogou_gbk_path, strict_words)
    outputs.append(
        (
            "vmd_sogou_cell_gbk.txt",
            f"{sogou_gbk_count} 条（GBK"
            + (f"，{len(sogou_gbk_skipped)} 条跳过" if sogou_gbk_skipped else "")
            + "）",
        )
    )
    zip_members.append(("vmd_sogou_cell_gbk.txt", sogou_gbk_path))

    if pypinyin is not None:
        tsv_path = out_dir / "vmd_words_pinyin.tsv"
        write_utf8_lines(tsv_path, pinyin_tsv)
        outputs.append(("vmd_words_pinyin.tsv", f"{len(pinyin_tsv)} 条"))
        zip_members.append(("vmd_words_pinyin.tsv", tsv_path))

        rime_path = out_dir / "rime" / "vmd.dict.yaml"
        rime_path.parent.mkdir(parents=True, exist_ok=True)
        rime_header = [
            "# Rime dictionary",
            "# generated by tools/ime/vmd_ime_dict.py",
            "---",
            "name: vmd",
            f'version: "{version}"',
            "sort: original",
            "columns:",
            "  - text",
            "  - code",
            "...",
        ]
        write_utf8_lines(rime_path, rime_header + rime_entries)
        outputs.append(
            (
                "rime/vmd.dict.yaml",
                f"{len(rime_entries)} 条"
                + (f"（{rime_bad} 条拼音音节数不匹配已跳过）" if rime_bad else ""),
            )
        )
        zip_members.append(("rime/vmd.dict.yaml", rime_path))

    manifest_text = build_manifest(
        version=version,
        now=now,
        lang_path=lang_path,
        total_keys=total_keys,
        selected_categories=selected_categories,
        category_dropped=category_dropped,
        duplicate_values=duplicate_values,
        filter_counts=filter_counts,
        word_count=word_count,
        extra_terms=extra_added,
        extra_skipped=extra_skipped,
        mob_scan=mob_scan,
        mob_added=mob_added,
        min_len=args.min_len,
        max_len=args.max_len,
        drop_ascii=args.drop_ascii,
        pinyin_mode=args.pinyin,
        pinyin_available=pypinyin is not None,
        outputs=outputs,
    )
    manifest_path = out_dir / "MANIFEST.txt"
    manifest_path.write_text(manifest_text, encoding="utf-8", newline="\n")
    outputs.append(("MANIFEST.txt", "已生成"))
    zip_members.append(("MANIFEST.txt", manifest_path))

    if README_SRC_PATH.is_file():
        readme_dst = out_dir / "README.md"
        readme_dst.write_bytes(README_SRC_PATH.read_bytes())
        outputs.append(("README.md", "已复制自 tools/ime/README.md"))
        zip_members.append(("README.md", readme_dst))
    else:
        print(
            f"警告：未找到 {rel(README_SRC_PATH)}，zip 中不包含 README.md",
            file=sys.stderr,
        )

    zip_path = out_dir / f"vmd-ime-dict-{version}.zip"
    write_zip(zip_path, zip_members)

    # 6) stdout 汇总
    print(f"源数据: {rel(lang_path)}（{total_keys} 个 key）")
    print(
        f"过滤: 去重丢弃 {duplicate_values}，类别丢弃 {category_dropped}，"
        f"其余过滤 {sum(filter_counts.values())}，最终 {word_count} 条"
    )
    if mob_scan is not None:
        print(
            f"怪物名: Java 抽取 {len(mob_scan.names)} 个不重复名字，并入 {len(mob_added)} 条"
        )
    if pypinyin is None:
        if args.pinyin == "off":
            print("提示: 已按 --pinyin off 跳过拼音相关产物。")
        else:
            print("提示: pypinyin 不可用，已跳过拼音相关产物。")
    print("产物:")
    for name, line in outputs:
        print(f"  {rel(out_dir / name):<44} {line}")
    print(f"  {rel(zip_path):<44} {len(zip_members)} 个文件")
    return 0


def parse_args(argv: list[str] | None) -> argparse.Namespace:
    parser = ImeArgumentParser(
        description="把 VMD 模组中文名词导出成输入法词库（搜狗/Rime/微软拼音等）。",
        formatter_class=argparse.ArgumentDefaultsHelpFormatter,
    )
    parser.add_argument("--lang", default=DEFAULT_LANG, help="语言文件路径（相对仓库根）")
    parser.add_argument("--out", default=DEFAULT_OUT, help="输出目录（相对仓库根）")
    parser.add_argument("--version", default=None, help="模组版本号（默认从 build.gradle 解析）")
    parser.add_argument("--max-len", type=int, default=DEFAULT_MAX_LEN, help="词条最大字符数")
    parser.add_argument("--min-len", type=int, default=DEFAULT_MIN_LEN, help="词条最小字符数")
    parser.add_argument(
        "--categories",
        default=None,
        help="按 key 前缀过滤，逗号分隔，如 item,effect；默认全部",
    )
    parser.add_argument(
        "--drop-ascii",
        action="store_true",
        help="丢弃含 ASCII 字母或数字的词条（如圣光之刃III）",
    )
    parser.add_argument(
        "--no-java",
        action="store_false",
        dest="java",
        help="不扫描 Java 源码中的怪物名（默认扫描）",
    )
    parser.add_argument(
        "--java-root",
        default=DEFAULT_JAVA_ROOT,
        help="Java 源码根目录（相对仓库根）",
    )
    parser.add_argument(
        "--pinyin",
        choices=("auto", "on", "off"),
        default="auto",
        help="是否生成拼音产物：auto/on 在缺少 pypinyin 时降级并警告",
    )
    parser.add_argument(
        "--encoding",
        choices=("utf-8", "gbk"),
        default="utf-8",
        help="vmd_words.txt 的编码（其它文件固定编码）",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    try:
        args = parse_args(argv)
        return run(args)
    except VmdError as exc:
        print(f"错误：{exc}", file=sys.stderr)
        return 1
    except OSError as exc:
        print(f"错误：文件读写失败：{exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
