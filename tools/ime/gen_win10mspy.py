#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把 VMD 词表导出为 Windows 微软拼音「用户定义的短语」导入文件（mschxudp .dat）。

格式来源：imewlconverter 的 MsChxUdpExporterBase（0x40 字节头 + uint32 偏移表 + 记录区），
可在「设置 → 时间和语言 → 语言和区域 → 中文 选项 → 微软拼音 选项 →
词库和自学习 → 用户定义的短语 → 添加或编辑自定义短语 → 导入」直接导入。

用法（需要 pypinyin）：
    tools/ime/.venv/Scripts/python.exe -X utf8 tools/ime/gen_win10mspy.py
"""

from __future__ import annotations

import argparse
import struct
import sys
import time
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_TSV = "build/ime/vmd_words_pinyin.tsv"
DEFAULT_OUT = "build/ime"

MAX_ENTRIES = 20000
MAX_CODE_LEN = 32
MAX_WORD_LEN = 64
MAX_POSITION = 255
EPOCH_2000 = 946684800


def die(msg: str) -> None:
    print(f"错误：{msg}", file=sys.stderr)
    raise SystemExit(1)


def code_from_term(term: str) -> str:
    """只用词条里的汉字生成拼音编码（装饰符号、数字、字母不参与编码）。"""
    from pypinyin import Style, lazy_pinyin

    han = "".join(ch for ch in term if "\u4e00" <= ch <= "\u9fff")
    syllables = lazy_pinyin(han, style=Style.NORMAL, errors=lambda x: [x])
    return "".join(syllables)


def load_words(tsv: Path) -> list[str]:
    words: list[str] = []
    seen: set[str] = set()
    for line in tsv.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line:
            continue
        word = line.split("\t")[0].strip()
        if word and word not in seen:
            seen.add(word)
            words.append(word)
    return words


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="生成微软拼音自定义短语导入文件（mschxudp .dat）")
    parser.add_argument("--tsv", default=DEFAULT_TSV, help="拼音词表（相对仓库根）")
    parser.add_argument("--out", default=DEFAULT_OUT, help="输出目录（相对仓库根）")
    parser.add_argument("--max-code", type=int, default=MAX_CODE_LEN, help="编码最大长度")
    parser.add_argument("--max-word", type=int, default=MAX_WORD_LEN, help="词条最大长度")
    args = parser.parse_args(argv)

    try:
        import pypinyin  # noqa: F401
    except ImportError:
        die("未安装 pypinyin；请用 tools/ime/.venv/Scripts/python.exe 运行，或先 pip install pypinyin")

    tsv = Path(args.tsv)
    if not tsv.is_absolute():
        tsv = ROOT / tsv
    out_dir = Path(args.out)
    if not out_dir.is_absolute():
        out_dir = ROOT / out_dir
    if not tsv.is_file():
        die(f"找不到拼音词表：{tsv}（先运行 vmd_ime_dict.py 生成）")

    words = load_words(tsv)
    skipped_code = 0
    skipped_word = 0
    pairs: list[tuple[str, str]] = []
    seen_pairs: set[tuple[str, str]] = set()
    for word in words:
        if len(word) > args.max_word:
            skipped_word += 1
            continue
        code = code_from_term(word)
        if not code or len(code) > args.max_code or any(not ("a" <= c <= "z") for c in code):
            skipped_code += 1
            continue
        if (code, word) in seen_pairs:
            continue
        seen_pairs.add((code, word))
        pairs.append((code, word))
    if len(pairs) > MAX_ENTRIES:
        pairs = pairs[:MAX_ENTRIES]

    # 同编码候选序号（1 起，上限 255）
    counters: dict[str, int] = {}
    final: list[tuple[str, str, int]] = []
    for code, word in pairs:
        pos = counters.get(code, 0) + 1
        counters[code] = pos
        if pos > MAX_POSITION:
            continue
        final.append((code, word, pos))

    now = int(time.time())
    record_ts = max(0, now - EPOCH_2000)
    offsets: list[int] = []
    body = bytearray()
    for code, word, pos in final:
        offsets.append(len(body))
        code_b = code.encode("utf-16-le")
        word_b = word.encode("utf-16-le")
        body += struct.pack("<I", 0x00100010)          # record magic
        body += struct.pack("<h", 16 + len(code_b) + 2)  # 词区偏移
        body += struct.pack("<B", pos)                  # 同编码候选序号
        body += b"\x06"                                 # unknown
        body += struct.pack("<I", 0)                    # unknown
        body += struct.pack("<I", record_ts)            # 2000-01-01 纪元秒
        body += code_b + b"\x00\x00"
        body += word_b + b"\x00\x00"

    header = bytearray()
    header += b"mschxudp"
    header += struct.pack("<I", 0x00600002)
    header += struct.pack("<I", 1)
    header += struct.pack("<I", 0x40)
    header += struct.pack("<I", 0x40 + 4 * len(final))
    header += struct.pack("<I", 0)
    header += struct.pack("<I", len(final))
    header += struct.pack("<I", now & 0xFFFFFFFF)
    header += b"\x00" * 28
    table = b"".join(struct.pack("<I", off) for off in offsets)
    total = len(header) + len(table) + len(body)
    header[0x18:0x1C] = struct.pack("<I", total)

    out_dir.mkdir(parents=True, exist_ok=True)
    dat_path = out_dir / "vmd_win10mspy.dat"
    dat_path.write_bytes(bytes(header) + table + bytes(body))

    txt_path = out_dir / "vmd_win10mspy.txt"
    txt_path.write_text("".join(f"{c}\t{w}\n" for c, w, _ in final), encoding="utf-8", newline="\n")

    # 如果已经有分发包，把 dat 一并塞进去，方便连同其它词表一起发出去
    for zip_path in sorted(out_dir.glob("vmd-ime-dict-*.zip")):
        try:
            with zipfile.ZipFile(zip_path, "a") as archive:
                if "vmd_win10mspy.dat" not in archive.namelist():
                    archive.write(dat_path, "vmd_win10mspy.dat")
                    print(f"已追加进分发包: {zip_path.relative_to(ROOT).as_posix()}")
        except (OSError, zipfile.BadZipFile) as exc:
            print(f"警告：更新 {zip_path.name} 失败：{exc}", file=sys.stderr)

    print(f"源词条: {len(words)}")
    print(f"编码超长({args.max_code})/非法跳过: {skipped_code}")
    print(f"词条超长({args.max_word})跳过: {skipped_word}")
    print(f"最终条数: {len(final)}（不同编码 {len(counters)} 个）")
    print(f"输出: {dat_path.relative_to(ROOT).as_posix()}（{dat_path.stat().st_size} 字节）")
    print(f"预览: {txt_path.relative_to(ROOT).as_posix()}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
