#!/usr/bin/env python3
"""Scan src/ and emit config/CLASS_DEOBF.json — vanilla obf → MCP for hardcoded Lunar edits.

Usage:
  python scripts/generate_class_deobf.py
  python scripts/generate_class_deobf.py --src lunar/src --out config/CLASS_DEOBF_LUNAR.json

Output: structured JSON with classes, fields, methods used in Frenchify + deobfuscated names.
"""

from __future__ import annotations

import argparse
import json
import re
from collections import defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_SRC = ROOT / "src"
DEFAULT_OUT = ROOT / "config" / "CLASS_DEOBF.json"
DEFAULT_MD = ROOT / "config" / "CLASS_DEOBF.md"

CLASS_OBF_TO_MCP: dict[str, str] = {}
FIELD_OBF_TO_MCP: dict[tuple[str, str], str] = {}
METHOD_OBF_TO_MCP: dict[tuple[str, str, str], str] = {}
SRG_FIELD_TO_NAME: dict[str, str] = {}
SRG_METHOD_TO_NAME: dict[str, str] = {}

KNOWN_VAR_OWNER: dict[str, str] = {
    "mcClass": "ave",
    "aveClass": "ave",
    "g_mcClassGlobal": "ave",
    "clsMinecraft": "ave",
    "localMc": "ave",
    "guiChatClass": "awv",
    "guiChestClass": "ayr",
    "guiContainerClass": "ayl",
    "scorePlayerTeamClass": "aul",
    "serClass": "eu$a",
    "localScaled": "avr",
    "localGui": "avp",
    "localGuiIngame": "avo",
    "localTabOverlay": "awh",
    "localIChatComponent": "eu",
    "localFr": "avn",
    "localTm": "bmj",
    "localNhp": "bcy",
    "localNpi": "bdc",
    "clsPlayerSp": "bew",
    "clsScaledResolution": "avr",
    "clsGui": "avp",
    "clsGuiIngame": "avo",
    "clsPlayerTabOverlay": "awh",
    "clsIChatComponent": "eu",
    "clsFontRenderer": "avn",
    "clsTextureManager": "bmj",
    "clsNetHandlerPlayClient": "bcy",
    "clsNetworkPlayerInfo": "bdc",
    "aabbClass": "aug",
    "rmClass": "biu",
    "entityBase": "pk",
    "pkClass": "pk",
    "baseEntityClass": "pk",
    "entityBaseClass": "pk",
    "livingClass": "pr",
    "dwClass": "pz",
    "playerClass": "bew",
    "clientPlayerClass": "bet",
    "clsEntityPlayer": "wn",
    "clsAbstractClient": "bet",
    "smClass": "bnp",
    "cctClass": "fa",
    "fmtClass": "a",
    "enumClass": "a",
    "ezClass": "ez",
    "euClass": "eu",
    "chatClass": "eu",
    "textClass": "fa",
    "styleClass": "ez",
    "ingameGuiClass": "avo",
    "chatGuiClass": "avt",
    "chatGuiClass2": "avt",
    "guiTextFieldClass": "avw",
    "scoreboardClass": "auo",
    "objectiveClass": "auk",
    "chatLineClass": "awd",
    "componentClass": "eu",
    "worldClass": "adm",
    "bbClass": "aug",
    "entityClass": "pk",
    "selfClass": "bew",
    "stackClass": "zx",
    "invClass": "xi",
    "slotClass": "yg",
    "containerClass": "xi",
    "pcClass": "bda",
    "nhClass": "bcy",
    "infoClass": "bdc",
    "sbClass": "auo",
    "teamClass": "aul",
    "compClass": "eu",
    "cc": "eu",
    "scoreClass": "aum",
    "timerClass": "avl",
    "shClass": "bpz",
    "mcObj": "ave",
    "playerClass": "bew",
    "playerObj": "bew",
    "ingameGuiClass": "avo",
    "chatGuiClass": "avt",
    "chatGuiClass2": "avt",
    "guiTextFieldClass": "avw",
    "chatLineClass": "awd",
    "listClass": "java/util/List",
    "iteratorClass": "java/util/Iterator",
    "collectionClass": "java/util/Collection",
    "scoreboardClass": "auo",
    "objectiveClass": "auk",
    "scoreClass": "aum",
    "customGuiClass": "FrenchifyGui4",
}


def load_mappings(mcp_root: Path) -> None:
    fields_csv = mcp_root / "mcp_csv" / "fields.csv"
    methods_csv = mcp_root / "mcp_csv" / "methods.csv"
    srg = mcp_root / "mcp" / "joined.srg"

    with open(fields_csv, encoding="utf-8") as f:
        next(f)
        for line in f:
            parts = line.strip().split(",", 3)
            if len(parts) >= 2:
                SRG_FIELD_TO_NAME[parts[0]] = parts[1]

    with open(methods_csv, encoding="utf-8") as f:
        next(f)
        for line in f:
            parts = line.strip().split(",", 3)
            if len(parts) >= 2:
                SRG_METHOD_TO_NAME[parts[0]] = parts[1]

    with open(srg, encoding="utf-8") as f:
        for raw in f:
            line = raw.strip()
            if line.startswith("CL: "):
                _, obf, mcp = line.split(" ", 2)
                CLASS_OBF_TO_MCP[obf] = mcp
            elif line.startswith("FD: "):
                _, key, srg_path = line.split(" ", 2)
                owner, member = key.split("/", 1)
                srg_name = srg_path.rsplit("/", 1)[-1]
                human = SRG_FIELD_TO_NAME.get(srg_name, member)
                FIELD_OBF_TO_MCP[(owner, member)] = human
            elif line.startswith("MD: "):
                parts = line.split(" ")
                if len(parts) >= 4:
                    owner_member = parts[1]
                    sig = parts[2]
                    srg_name = parts[3].rsplit("/", 1)[-1]
                    owner, member = owner_member.split("/", 1)
                    human = SRG_METHOD_TO_NAME.get(srg_name, member)
                    METHOD_OBF_TO_MCP[(owner, member, sig)] = human


def mcp_dot(mcp: str) -> str:
    return mcp.replace("/", ".")


def mcp_slash(mcp: str) -> str:
    return mcp.replace(".", "/")


def translate_sig(sig: str) -> str:
    def repl(m: re.Match[str]) -> str:
        obf = m.group(1)
        if obf in CLASS_OBF_TO_MCP:
            return "L" + mcp_slash(CLASS_OBF_TO_MCP[obf]) + ";"
        return m.group(0)

    return re.sub(r"L([^;]+);", repl, sig)


def lookup_field(owner: str | None, obf: str) -> str | None:
    if owner:
        hit = FIELD_OBF_TO_MCP.get((owner, obf))
        if hit:
            return hit
    matches = {v for (o, n), v in FIELD_OBF_TO_MCP.items() if n == obf}
    if len(matches) == 1:
        return next(iter(matches))
    return None


def lookup_method(owner: str | None, obf: str, sig: str) -> str | None:
    if owner:
        hit = METHOD_OBF_TO_MCP.get((owner, obf, sig))
        if hit:
            return hit
    matches = {v for (o, n, s), v in METHOD_OBF_TO_MCP.items() if n == obf and s == sig}
    if len(matches) == 1:
        return next(iter(matches))
    return None


def owner_mcp_name(owner_obf: str | None) -> str:
    if not owner_obf:
        return "?"
    if owner_obf in CLASS_OBF_TO_MCP:
        return mcp_dot(CLASS_OBF_TO_MCP[owner_obf])
    return owner_obf


def track_owner(line: str, owners: dict[str, str]) -> None:
    m = re.search(r'jclass\s+(\w+)\s*=\s*(?:\(jclass\)\s*)?(?:env->(?:FindClass|DefineClass|CallObjectMethod)|McFindClass|LunarFindClass)\([^)]*"([^"]+)"', line)
    if m:
        var, path = m.group(1), m.group(2)
        if path in CLASS_OBF_TO_MCP:
            owners[var] = path
        elif "/" in path and not path.startswith("java/"):
            owners[var] = path.replace("/", ".")
    m2 = re.search(r'jclass\s+(\w+)\s*=\s*env->FindClass\("([^"]+)"\)', line)
    if m2:
        var, obf = m2.group(1), m2.group(2)
        if obf in CLASS_OBF_TO_MCP:
            owners[var] = obf


def resolve_owner(var: str, owners: dict[str, str]) -> str | None:
    return owners.get(var) or KNOWN_VAR_OWNER.get(var)


def collect(src_dir: Path) -> tuple[dict, list, list, list]:
    classes_used: dict[str, set[str]] = defaultdict(set)
    fields_rows: dict[tuple, dict] = {}
    methods_rows: dict[tuple, dict] = {}

    field_re = re.compile(r'Get(Static)?FieldID\((\w+),\s*"([^"]+)",\s*"([^"]+)"\)')
    method_re = re.compile(r'Get(Static)?MethodID\((\w+),\s*"([^"]+)",\s*"([^"]+)"\)')

    for path in sorted(src_dir.glob("*.cpp")) + sorted(src_dir.glob("*.h")):
        owners = dict(KNOWN_VAR_OWNER)
        for line in path.read_text(encoding="utf-8", errors="ignore").splitlines():
            track_owner(line, owners)

            for obf in re.findall(r'FindClass\("([^"]+)"\)', line):
                if obf in CLASS_OBF_TO_MCP:
                    classes_used[obf].add(path.name)
            for m in re.finditer(r'(?:McFindClass|LunarFindClass)\(env,\s*"([^"]+)"\)', line):
                slash = m.group(1)
                for obf, mcp in CLASS_OBF_TO_MCP.items():
                    if mcp_slash(mcp) == slash:
                        classes_used[obf].add(path.name)
                        break

            for m in field_re.finditer(line):
                is_static = m.group(1) is not None
                var, obf_name, sig_obf = m.group(2), m.group(3), m.group(4)
                owner_obf = resolve_owner(var, owners)
                mcp_name = lookup_field(owner_obf if owner_obf in CLASS_OBF_TO_MCP else None, obf_name) or obf_name
                sig_mcp = translate_sig(sig_obf)
                owner_mcp = owner_mcp_name(owner_obf if owner_obf in CLASS_OBF_TO_MCP else None)
                key = (owner_mcp, obf_name, mcp_name, sig_obf, is_static)
                if key not in fields_rows:
                    fields_rows[key] = {
                        "owner_obf": owner_obf if owner_obf in CLASS_OBF_TO_MCP else None,
                        "owner_mcp": owner_mcp,
                        "obf": obf_name,
                        "mcp": mcp_name,
                        "jni_sig_obf": sig_obf,
                        "jni_sig_mcp": sig_mcp,
                        "static": is_static,
                        "resolved": mcp_name != obf_name,
                        "used_in": [],
                    }
                fields_rows[key]["used_in"].append(path.name)

            for m in method_re.finditer(line):
                is_static = m.group(1) is not None
                var, obf_name, sig_obf = m.group(2), m.group(3), m.group(4)
                if obf_name == "<init>":
                    continue
                owner_obf = resolve_owner(var, owners)
                mcp_name = lookup_method(owner_obf if owner_obf in CLASS_OBF_TO_MCP else None, obf_name, sig_obf) or obf_name
                sig_mcp = translate_sig(sig_obf)
                owner_mcp = owner_mcp_name(owner_obf if owner_obf in CLASS_OBF_TO_MCP else None)
                key = (owner_mcp, obf_name, mcp_name, sig_obf, is_static)
                if key not in methods_rows:
                    methods_rows[key] = {
                        "owner_obf": owner_obf if owner_obf in CLASS_OBF_TO_MCP else None,
                        "owner_mcp": owner_mcp,
                        "obf": obf_name,
                        "mcp": mcp_name,
                        "jni_sig_obf": sig_obf,
                        "jni_sig_mcp": sig_mcp,
                        "static": is_static,
                        "resolved": mcp_name != obf_name,
                        "used_in": [],
                    }
                methods_rows[key]["used_in"].append(path.name)

    classes_out = []
    for obf in sorted(classes_used.keys()):
        mcp = CLASS_OBF_TO_MCP[obf]
        slash = mcp_slash(mcp)
        classes_out.append({
            "obf": obf,
            "mcp": mcp_dot(mcp),
            "jni_slash": slash,
            "vanilla_find": f'env->FindClass("{obf}")',
            "lunar_find": f'LunarFindClass(env, "{slash}")',
            "used_in": sorted(classes_used[obf]),
        })

    fields_out = []
    for row in sorted(fields_rows.values(), key=lambda r: (r["owner_mcp"], r["mcp"])):
        row = dict(row)
        row["used_in"] = sorted(set(row["used_in"]))
        kind = "GetStaticFieldID" if row["static"] else "GetFieldID"
        row["vanilla_jni"] = f'{kind}(cls, "{row["obf"]}", "{row["jni_sig_obf"]}")'
        row["lunar_jni"] = f'{kind}(cls, "{row["mcp"]}", "{row["jni_sig_mcp"]}")'
        fields_out.append(row)

    methods_out = []
    for row in sorted(methods_rows.values(), key=lambda r: (r["owner_mcp"], r["mcp"])):
        row = dict(row)
        row["used_in"] = sorted(set(row["used_in"]))
        kind = "GetStaticMethodID" if row["static"] else "GetMethodID"
        row["vanilla_jni"] = f'{kind}(cls, "{row["obf"]}", "{row["jni_sig_obf"]}")'
        row["lunar_jni"] = f'{kind}(cls, "{row["mcp"]}", "{row["jni_sig_mcp"]}")'
        methods_out.append(row)

    stats = {
        "classes": len(classes_out),
        "fields": len(fields_out),
        "fields_resolved": sum(1 for f in fields_out if f["resolved"]),
        "methods": len(methods_out),
        "methods_resolved": sum(1 for m in methods_out if m["resolved"]),
    }
    return stats, classes_out, fields_out, methods_out


def build_document(src_dir: Path, mcp_root: Path) -> dict:
    load_mappings(mcp_root)
    stats, classes, fields, methods = collect(src_dir)
    try:
        scanned = str(src_dir.relative_to(ROOT))
    except ValueError:
        scanned = str(src_dir)
    return {
        "meta": {
            "minecraft": "1.8.9",
            "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
            "scanned_src": scanned,
            "mapping_sources": [
                "mcp/joined.srg",
                "mcp_csv/fields.csv",
                "mcp_csv/methods.csv",
            ],
            "stats": stats,
            "usage": {
                "vanilla": "FindClass(\"obf\") + GetFieldID/GetMethodID with obf names",
                "lunar": "LunarFindClass(\"net/minecraft/...\") + MCP names in GetFieldID/GetMethodID",
                "regenerate": "python scripts/generate_class_deobf.py",
            },
        },
        "classes": classes,
        "fields": fields,
        "methods": methods,
    }


def write_markdown(doc: dict, out_path: Path) -> None:
    meta = doc["meta"]
    s = meta["stats"]
    lines = [
        "# CLASS_DEOBF — vanilla obf → MCP (Frenchify JNI)",
        "",
        f"Généré: `{meta['generated_at']}` · source: `{meta['scanned_src']}` · MC {meta['minecraft']}",
        "",
        f"**{s['classes']} classes** · **{s['fields']} champs** ({s['fields_resolved']} résolus) · "
        f"**{s['methods']} méthodes** ({s['methods_resolved']} résolues)",
        "",
        "Regénérer: `python scripts/generate_class_deobf.py`",
        "",
        "## Classes",
        "",
        "| obf | MCP | vanilla | lunar | fichiers |",
        "|-----|-----|---------|-------|----------|",
    ]
    for c in doc["classes"]:
        files = ", ".join(c["used_in"])
        lines.append(
            f"| `{c['obf']}` | `{c['mcp']}` | `{c['vanilla_find']}` | `{c['lunar_find']}` | {files} |"
        )

    lines += ["", "## Champs", "", "| owner | obf | MCP | vanilla JNI | lunar JNI | fichiers |", "|-------|-----|-----|-------------|-----------|----------|"]
    for f in doc["fields"]:
        ok = "✓" if f["resolved"] else "?"
        files = ", ".join(f["used_in"])
        lines.append(
            f"| `{f['owner_mcp']}` | `{f['obf']}` | `{f['mcp']}` {ok} | `{f['vanilla_jni']}` | `{f['lunar_jni']}` | {files} |"
        )

    lines += ["", "## Méthodes", "", "| owner | obf | MCP | vanilla JNI | lunar JNI | fichiers |", "|-------|-----|-----|-------------|-----------|----------|"]
    for m in doc["methods"]:
        ok = "✓" if m["resolved"] else "?"
        files = ", ".join(m["used_in"])
        lines.append(
            f"| `{m['owner_mcp']}` | `{m['obf']}` | `{m['mcp']}` {ok} | `{m['vanilla_jni']}` | `{m['lunar_jni']}` | {files} |"
        )

    out_path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate CLASS_DEOBF.json from src scan + MCP")
    parser.add_argument("--src", type=Path, default=DEFAULT_SRC)
    parser.add_argument("--mcp-root", type=Path, default=ROOT)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--md", type=Path, default=DEFAULT_MD, help="Markdown companion (set empty to skip)")
    args = parser.parse_args()

    src_dir = args.src.resolve()
    if not src_dir.is_dir():
        print(f"Missing src: {src_dir}")
        return 1

    doc = build_document(src_dir, args.mcp_root.resolve())
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    if args.md and str(args.md):
        args.md.parent.mkdir(parents=True, exist_ok=True)
        write_markdown(doc, args.md)
        print(f"Wrote {args.md}")

    s = doc["meta"]["stats"]
    print(f"Wrote {args.out}")
    print(f"  classes={s['classes']} fields={s['fields']} ({s['fields_resolved']} resolved) "
          f"methods={s['methods']} ({s['methods_resolved']} resolved)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
