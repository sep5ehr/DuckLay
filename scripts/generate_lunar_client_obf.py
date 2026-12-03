#!/usr/bin/env python3
"""Generate config/LUNAR_CLIENT_OBF.md from Lunar Mapping Project Tiny V2 + MCP SRG.

Lunar Client 1.8.9: net/minecraft classes are NOT re-obfuscated in LMP mappings —
use MCP names via ClassLoader (McFindClass). This doc lists:
  - Vanilla obf (joined.srg) for comparison
  - Lunar LMP obf when present (com/moonsworth/lunar/* and bridges)
  - JNI path to use on Lunar
"""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRG = ROOT / "mcp" / "joined.srg"
TINY_DEFAULT = ROOT / "config" / "lunar_mappings_cache" / "mappings_1.8.9_a397868.tiny"
OUT = ROOT / "config" / "LUNAR_CLIENT_OBF.md"

# Classes referenced by Frenchify src/ (MCP paths)
FRENCHIFY_MCP_CLASSES = [
    "net/minecraft/client/Minecraft",
    "net/minecraft/client/gui/GuiScreen",
    "net/minecraft/client/gui/GuiChat",
    "net/minecraft/client/gui/GuiIngame",
    "net/minecraft/client/gui/GuiPlayerTabOverlay",
    "net/minecraft/client/gui/ScaledResolution",
    "net/minecraft/client/gui/Gui",
    "net/minecraft/client/gui/FontRenderer",
    "net/minecraft/client/gui/GuiNewChat",
    "net/minecraft/client/gui/GuiTextField",
    "net/minecraft/client/gui/inventory/GuiChest",
    "net/minecraft/client/gui/inventory/GuiContainer",
    "net/minecraft/client/entity/EntityPlayerSP",
    "net/minecraft/client/entity/AbstractClientPlayer",
    "net/minecraft/client/entity/EntityOtherPlayerMP",
    "net/minecraft/entity/player/EntityPlayer",
    "net/minecraft/entity/Entity",
    "net/minecraft/entity/EntityLivingBase",
    "net/minecraft/entity/DataWatcher",
    "net/minecraft/util/AxisAlignedBB",
    "net/minecraft/client/renderer/entity/RenderManager",
    "net/minecraft/client/renderer/RenderGlobal",
    "net/minecraft/client/renderer/texture/TextureManager",
    "net/minecraft/client/network/NetHandlerPlayClient",
    "net/minecraft/client/network/NetworkPlayerInfo",
    "net/minecraft/client/resources/SkinManager",
    "net/minecraft/scoreboard/ScorePlayerTeam",
    "net/minecraft/scoreboard/Scoreboard",
    "net/minecraft/scoreboard/ScoreObjective",
    "net/minecraft/scoreboard/Team",
    "net/minecraft/scoreboard/Score",
    "net/minecraft/util/IChatComponent",
    "net/minecraft/util/IChatComponent$Serializer",
    "net/minecraft/util/ChatComponentText",
    "net/minecraft/util/ChatStyle",
    "net/minecraft/util/EnumChatFormatting",
    "net/minecraft/util/ResourceLocation",
    "net/minecraft/client/audio/PositionedSoundRecord",
    "net/minecraft/client/audio/SoundHandler",
    "net/minecraft/client/audio/ISound",
    "net/minecraft/client/multiplayer/WorldClient",
    "net/minecraft/client/multiplayer/PlayerControllerMP",
    "net/minecraft/world/World",
    "net/minecraft/util/Timer",
    "net/minecraft/inventory/IInventory",
    "net/minecraft/inventory/Container",
    "net/minecraft/inventory/Slot",
    "net/minecraft/item/ItemStack",
    "net/minecraft/item/Item",
]

BRIDGE_SUFFIXES = (
    "MinecraftBridge",
    "EntityPlayerSPBridge",
    "EntityPlayerBridge",
    "EntityBridge",
    "RenderGlobalBridge",
    "GuiNewChatBridge",
    "GuiChatBridge",
    "ScoreboardBridge",
    "ScorePlayerTeamBridge",
    "NetHandlerPlayClientBridge",
    "NetworkPlayerInfoBridge",
    "RenderManagerBridge",
    "TextureManagerBridge",
    "SkinManagerBridge",
    "WorldBridge",
    "GuiIngameBridge",
    "FontRendererBridge",
    "PlayerControllerMPBridge",
)


def load_vanilla_srg() -> dict[str, str]:
    out: dict[str, str] = {}
    if not SRG.is_file():
        return out
    for line in SRG.read_text(encoding="utf-8").splitlines():
        if line.startswith("CL: "):
            _, obf, mcp = line.split(" ", 2)
            out[mcp] = obf
    return out


def load_lunar_tiny(path: Path) -> tuple[dict[str, str], dict[str, str]]:
    """Returns (named->obf, obf->named) for class entries."""
    named_to_obf: dict[str, str] = {}
    obf_to_named: dict[str, str] = {}
    if not path.is_file():
        return named_to_obf, obf_to_named
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if not line.startswith("c\t"):
            continue
        parts = line.split("\t")
        if len(parts) < 3:
            continue
        obf, named = parts[1], parts[2]
        named_to_obf[named] = obf
        obf_to_named[obf] = named
    return named_to_obf, obf_to_named


def jni_path(mcp: str) -> str:
    return mcp.replace(".", "/")


def short_name(mcp: str) -> str:
    return mcp.rsplit("/", 1)[-1]


def generate(tiny_path: Path) -> str:
    vanilla = load_vanilla_srg()
    lunar_named_to_obf, _ = load_lunar_tiny(tiny_path)

    lines: list[str] = []
    lines.append("# Lunar Client — noms obfusqués (référence inject)")
    lines.append("")
    lines.append("Document **indépendant** de `LUNAR_MAPPINGS.md` (workflow Frenchify).")
    lines.append("Objectif : savoir quels noms utiliser dans le JNI quand la cible est **Lunar Client 1.8.9**.")
    lines.append("")
    lines.append("## Source des données")
    lines.append("")
    lines.append(f"- **LMP Tiny V2** : `{tiny_path.relative_to(ROOT).as_posix()}`")
    lines.append("  - Release : [1.8.9-a397868](https://github.com/Lunar-Mapping-Project/mappings/releases/tag/a397868)")
    lines.append("  - JAR hash CDN : `56b65a5e24e521d47ea44d07eee75922c9fcc2c0`")
    lines.append(f"- **Vanilla SRG** : `{SRG.relative_to(ROOT).as_posix()}` (comparaison launcher officiel)")
    lines.append("")
    lines.append("## Point important — Minecraft sur Lunar")
    lines.append("")
    lines.append("Dans le fichier Tiny LMP analysé, **aucune classe `net/minecraft/*` n’est remappée**.")
    lines.append("Sur Lunar 1.8.9, les classes Minecraft sont chargées avec leurs **noms MCP** (lisibles), pas les noms vanilla (`ave`, `bew`, …).")
    lines.append("")
    lines.append("| Client | `FindClass` / `loadClass` à utiliser |")
    lines.append("|--------|--------------------------------------|")
    lines.append("| Launcher vanilla 1.8.9 | `ave`, `bew`, `pk`, … (obf Notch)")  
    lines.append("| **Lunar Client 1.8.9** | `net/minecraft/client/Minecraft`, … via **ClassLoader Lunar** |")
    lines.append("")
    lines.append("```cpp")
    lines.append("// Lunar — ne pas faire :")
    lines.append('env->FindClass("ave");  // échoue')
    lines.append("")
    lines.append("// Lunar — faire (release_lunar / McFindClass) :")
    lines.append('McFindClass(env, "net/minecraft/client/Minecraft");')
    lines.append("```")
    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## Classes Minecraft utilisées par Frenchify")
    lines.append("")
    lines.append("| MCP (Lunar JNI) | Obf vanilla | Obf Lunar LMP | `FindClass` Lunar |")
    lines.append("|-----------------|-------------|---------------|-------------------|")

    mc_in_lmp = 0
    for mcp in FRENCHIFY_MCP_CLASSES:
        v_obf = vanilla.get(mcp, "—")
        l_obf = lunar_named_to_obf.get(mcp, "—")
        if l_obf != "—":
            mc_in_lmp += 1
        jni = f"`{jni_path(mcp)}`"
        lines.append(f"| `{mcp}` | `{v_obf}` | `{l_obf}` | {jni} |")

    lines.append("")
    lines.append(f"*Classes `net/minecraft` présentes dans le Tiny LMP : **{mc_in_lmp}** / {len(FRENCHIFY_MCP_CLASSES)}*")
    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## Classes Lunar obfusquées (`com/moonsworth/lunar/…`)")
    lines.append("")
    lines.append("Le Tiny LMP remappe surtout le code **propre à Lunar** (client, bridge, GUI Lunar).")
    lines.append("Format Tiny : `intermediary` (obf) → `named` (lisible).")
    lines.append("")
    lines.append("### Bridges Minecraft (utiles si tu passes par l’API Lunar)")
    lines.append("")
    lines.append("| Nom lisible (named) | Nom obfusqué Lunar (intermediary) |")
    lines.append("|---------------------|----------------------------------|")

    bridges: list[tuple[str, str]] = []
    for named, obf in lunar_named_to_obf.items():
        base = short_name(named)
        if not named.startswith("com/moonsworth/lunar/bridge/"):
            continue
        if any(base.endswith(s) or base == s for s in BRIDGE_SUFFIXES):
            bridges.append((named, obf))
    bridges.sort(key=lambda x: x[0])

    for named, obf in bridges:
        lines.append(f"| `{named}` | `{obf}` |")

    lines.append("")
    lines.append(f"*Total bridges listés : {len(bridges)}*")
    lines.append("")
    lines.append("### Exemples de classes Lunar client (mods, GUI interne)")
    lines.append("")
    lines.append("| Nom lisible | Obf Lunar |")
    lines.append("|-------------|-----------|")

    client_samples = [
        n for n in lunar_named_to_obf
        if n.startswith("com/moonsworth/lunar/client/") and "/feature/mod/" in n
    ][:15]
    for named in sorted(client_samples):
        lines.append(f"| `{named}` | `{lunar_named_to_obf[named]}` |")

    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## Champs / méthodes — vanilla obf vs MCP (rappel Lunar)")
    lines.append("")
    lines.append("Sur Lunar, utiliser les **noms MCP** dans `GetFieldID` / `GetMethodID`, pas la colonne vanilla.")
    lines.append("")
    lines.append("| Classe MCP | Vanilla obf | MCP (Lunar) | Exemple JNI |")
    lines.append("|------------|-------------|-------------|-------------|")
    examples = [
        ("net/minecraft/client/Minecraft", "h", "thePlayer", "Lbew;", "Lnet/minecraft/client/entity/EntityPlayerSP;"),
        ("net/minecraft/client/Minecraft", "m", "currentScreen", "Laxu;", "Lnet/minecraft/client/gui/GuiScreen;"),
        ("net/minecraft/client/Minecraft", "q", "ingameGUI", "Lavo;", "Lnet/minecraft/client/gui/GuiIngame;"),
        ("net/minecraft/client/Minecraft", "A", "getMinecraft", "()Lave;", "()Lnet/minecraft/client/Minecraft;"),
        ("net/minecraft/client/gui/GuiIngame", "d", "getChatGUI", "()Lavt;", "()Lnet/minecraft/client/gui/GuiNewChat;"),
        ("net/minecraft/entity/Entity", "s", "posX", "D", "D"),
        ("net/minecraft/entity/Entity", "c", "entityId", "I", "I"),
    ]
    for cls, v_member, mcp_member, v_sig, mcp_sig in examples:
        lines.append(f"| `{cls}` | `{v_member}` | `{mcp_member}` | `{mcp_sig}` |")

    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## Mettre à jour ce document")
    lines.append("")
    lines.append("1. Télécharger le Tiny V2 de **ta** version Lunar depuis [LMP releases](https://github.com/Lunar-Mapping-Project/mappings/releases).")
    lines.append("   - 1.8.9 ancien : tag `a397868`")
    lines.append("   - Builds récents : tag `93d4dd4/master` (inclut `v1_8-…-all.jar`)")
    lines.append("2. Placer le fichier dans `config/lunar_mappings_cache/`.")
    lines.append("3. Régénérer :")
    lines.append("   ```bash")
    lines.append("   python scripts/generate_lunar_client_obf.py")
    lines.append("   python scripts/generate_lunar_client_obf.py --tiny config/lunar_mappings_cache/mappings_CUSTOM.tiny")
    lines.append("   ```")
    lines.append("")
    lines.append("## Voir aussi")
    lines.append("")
    lines.append("- [`CLASS_OBFUSCATION.md`](CLASS_OBFUSCATION.md) — mappings **vanilla** 1.8.9 uniquement")
    lines.append("- [`release_lunar/README.txt`](../release_lunar/README.txt) — build `ChatReaderLunar.dll` avec `McFindClass`")
    lines.append("- [Lunar Mapping Project](https://github.com/Lunar-Mapping-Project/mappings)")

    return "\n".join(lines) + "\n"


def main() -> int:
    import argparse

    parser = argparse.ArgumentParser(description="Generate LUNAR_CLIENT_OBF.md")
    parser.add_argument("--tiny", type=Path, default=TINY_DEFAULT, help="Path to mappings.tiny")
    args = parser.parse_args()

    if not args.tiny.is_file():
        print(f"Missing Tiny file: {args.tiny}")
        print("Download from https://github.com/Lunar-Mapping-Project/mappings/releases")
        return 1

    OUT.write_text(generate(args.tiny), encoding="utf-8")
    print(f"OK: {OUT}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
