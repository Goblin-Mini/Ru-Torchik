#!/usr/bin/env python3
"""Hardcoded user-visible string ratchet for Rutorushka (Java port of the owntv idea).

Mechanical job: extract every Java string literal from app/src/main/java, keep the ones
containing Cyrillic letters (i.e. potential user-visible copy that must live in
strings.xml), and compare that inventory with the reviewed baseline.

* ``hardcoded_baseline.txt`` — existing debt; the set may only shrink. New literals not in
  the baseline fail the build, stale entries (literal no longer exists) fail too so the
  baseline never rots.

Usage:
    python3 tools/i18n/check_hardcoded_strings.py generate   # rewrite baseline from sources
    python3 tools/i18n/check_hardcoded_strings.py verify     # build-time gate
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC_ROOT = ROOT / "app" / "src" / "main" / "java"
BASELINE = Path(__file__).resolve().parent / "hardcoded_baseline.txt"

CYRILLIC = re.compile(r"[\u0400-\u04FF]")


def scan_source(text: str) -> list[str]:
    """String literal contents of one Java source, comments and char literals skipped."""
    literals: list[str] = []
    buf: list[str] = []
    i, n = 0, len(text)
    in_str = False
    esc = False
    while i < n:
        c = text[i]
        if in_str:
            buf.append(c)
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
                literals.append("".join(buf)[1:-1])
                buf = []
            i += 1
            continue
        if c == '"':
            in_str = True
            buf = ['"']
        elif c == "/" and i + 1 < n and text[i + 1] == "/":
            while i < n and text[i] != "\n":
                i += 1
            continue
        elif c == "/" and i + 1 < n and text[i + 1] == "*":
            end = text.find("*/", i + 2)
            if end == -1:
                break
            i = end + 1
            continue
        elif c == "'":
            # Skip char literals so '\'' does not confuse the string scanner.
            j = i + 1
            while j < n:
                if text[j] == "\\":
                    j += 2
                    continue
                if text[j] == "'":
                    break
                j += 1
            i = j
        i += 1
    return literals


def inventory() -> list[str]:
    entries: list[str] = []
    for path in sorted(SRC_ROOT.rglob("*.java")):
        rel = path.relative_to(ROOT).as_posix()
        for literal in scan_source(path.read_text(encoding="utf-8")):
            if CYRILLIC.search(literal):
                entries.append(f"{rel}: {literal}")
    return sorted(set(entries))


def main() -> int:
    mode = sys.argv[1] if len(sys.argv) > 1 else "verify"
    current = inventory()
    if mode == "generate":
        BASELINE.write_text(
            "\n".join(current) + ("\n" if current else ""), encoding="utf-8")
        print(f"check_hardcoded_strings: baseline updated, {len(current)} literals")
        return 0
    if mode != "verify":
        print(f"unknown mode: {mode}", file=sys.stderr)
        return 2
    known = set(BASELINE.read_text(encoding="utf-8").splitlines()) if BASELINE.exists() else set()
    current_set = set(current)
    new_entries = sorted(current_set - known)
    stale_entries = sorted(known - current_set)
    if new_entries or stale_entries:
        for entry in new_entries:
            print(f"HARDCODED STRING: {entry}", file=sys.stderr)
        for entry in stale_entries:
            print(f"STALE BASELINE: {entry}", file=sys.stderr)
        hint = (
            "перенеси строки в strings.xml (все три локали), либо обнови baseline:"
            " python tools/i18n/check_hardcoded_strings.py generate"
        )
        print("check_hardcoded_strings failed. " + hint, file=sys.stderr)
        return 1
    print(f"check_hardcoded_strings: ok, {len(current)} baseline literals")
    return 0


if __name__ == "__main__":
    sys.exit(main())
