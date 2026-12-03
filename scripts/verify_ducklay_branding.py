#!/usr/bin/env python3
"""Fail the build if old project branding survives in tracked sources or binaries."""

from __future__ import annotations

import subprocess
import sys
from pathlib import Path

needle = (b"French" + b"ify").lower()
failures: list[str] = []

tracked = subprocess.run(
    ["git", "ls-files", "-z"],
    check=True,
    stdout=subprocess.PIPE,
).stdout.split(b"\0")

for raw_path in tracked:
    if not raw_path:
        continue
    path = Path(raw_path.decode("utf-8", errors="replace"))
    if needle in str(path).encode("utf-8").lower():
        failures.append(f"tracked path: {path}")
        continue
    if path.is_file() and needle in path.read_bytes().lower():
        failures.append(f"tracked content: {path}")

for root in (Path("java_src"), Path("lunar/java_src")):
    if root.exists():
        for path in root.rglob("*"):
            if path.is_file() and needle in path.read_bytes().lower():
                failures.append(f"generated Java/header content: {path}")

for value in sys.argv[1:]:
    path = Path(value)
    if not path.is_file():
        failures.append(f"missing build output: {path}")
    elif needle in path.read_bytes().lower():
        failures.append(f"legacy branding in binary: {path}")

if failures:
    print("Legacy project branding detected:")
    for item in failures:
        print(f" - {item}")
    raise SystemExit(1)

print("Ducklay branding verification passed: no legacy strings found.")
