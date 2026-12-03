#!/usr/bin/env python3
"""Generate *Lunar.java from vanilla java_src using MCP names only (no logic changes)."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

PARENT = Path(__file__).resolve().parents[1]
JAVA = PARENT / "java_src"


def write_tab_overlay() -> None:
    src = JAVA / "DucklayTabOverlayNative.java"
    out = JAVA / "DucklayTabOverlayNativeLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import net.minecraft.client.Minecraft;\n"
        "import net.minecraft.client.gui.GuiIngame;\n"
        "import net.minecraft.client.gui.GuiPlayerTabOverlay;\n"
        "import net.minecraft.scoreboard.Scoreboard;\n"
        "import net.minecraft.scoreboard.ScoreObjective;\n\n"
    )
    text = text.replace(
        "public class DucklayTabOverlayNative extends awh {",
        header + "public class DucklayTabOverlayNative extends GuiPlayerTabOverlay {",
    )
    text = text.replace("DucklayTabOverlayNative(ave mc, avo guiIngame)", "DucklayTabOverlayNative(Minecraft mc, GuiIngame guiIngame)")
    text = text.replace("public void a(int width, auo scoreboard, auk objective)", "public void renderPlayerlist(int width, Scoreboard scoreboard, ScoreObjective objective)")
    text = text.replace("super.a(width, scoreboard, objective)", "super.renderPlayerlist(width, scoreboard, objective)")
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def write_render_global() -> None:
    src = JAVA / "DucklayRenderGlobal.java"
    out = JAVA / "DucklayRenderGlobalLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import net.minecraft.client.Minecraft;\n"
        "import net.minecraft.client.renderer.RenderGlobal;\n"
        "import net.minecraft.client.renderer.culling.ICamera;\n"
        "import net.minecraft.entity.Entity;\n\n"
    )
    text = text.replace(
        "public class DucklayRenderGlobal extends bfr {",
        header + "public class DucklayRenderGlobal extends RenderGlobal {",
    )
    text = text.replace("DucklayRenderGlobal(ave mc)", "DucklayRenderGlobal(Minecraft mc)")
    text = text.replace("public void a(pk entity, bia camera, float partialTicks)", "public void renderEntities(Entity entity, ICamera camera, float partialTicks)")
    text = text.replace("super.a(entity, camera, partialTicks)", "super.renderEntities(entity, camera, partialTicks)")
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def write_hitbox_installer() -> None:
    src = JAVA / "DucklayHitboxInstaller.java"
    out = JAVA / "DucklayHitboxInstallerLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import java.lang.reflect.Field;\n"
        "import java.lang.reflect.Modifier;\n"
        "import net.minecraft.client.renderer.RenderGlobal;\n\n"
    )
    # Drop duplicate imports from vanilla header block.
    lines = text.splitlines()
    body_start = 0
    for i, line in enumerate(lines):
        if line.startswith("public class DucklayHitboxInstaller"):
            body_start = i
            break
    text = header + "\n".join(lines[body_start:]) + "\n"
    text = text.replace("static void copyBfrFields(bfr from, bfr to)", "static void copyRenderGlobalFields(RenderGlobal from, RenderGlobal to)")
    text = text.replace("for (Class<?> c = bfr.class;", "for (Class<?> c = RenderGlobal.class;")
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def write_gui() -> None:
    import subprocess

    maker = PARENT / "scripts" / "make_lunar_gui.py"
    subprocess.run([sys.executable, str(maker)], check=True)


def write_session_ingame_gui() -> None:
    src = JAVA / "DucklayIngameGui.java"
    out = JAVA / "DucklayIngameGuiLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import net.minecraft.client.Minecraft;\n"
        "import net.minecraft.client.gui.GuiIngame;\n\n"
    )
    lines = text.splitlines()
    body_start = 0
    for i, line in enumerate(lines):
        if line.startswith("public class DucklayIngameGui"):
            body_start = i
            break
    text = header + "\n".join(lines[body_start:]) + "\n"
    text = text.replace("extends avo", "extends GuiIngame")
    text = text.replace("private final ave mcInstance", "private final Minecraft mcInstance")
    text = text.replace("DucklayIngameGui(ave mc)", "DucklayIngameGui(Minecraft mc)")
    text = text.replace("public void a(float partialTicks)", "public void renderGameOverlay(float partialTicks)")
    text = text.replace("super.a(partialTicks)", "super.renderGameOverlay(partialTicks)")
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def write_session_hud() -> None:
    src = JAVA / "DucklaySessionHud.java"
    out = JAVA / "DucklaySessionHudLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import net.minecraft.client.Minecraft;\n"
        "import net.minecraft.client.gui.FontRenderer;\n"
        "import net.minecraft.client.gui.Gui;\n"
        "import net.minecraft.client.renderer.GlStateManager;\n\n"
    )
    lines = text.splitlines()
    body_start = 0
    for i, line in enumerate(lines):
        if line.startswith("public final class DucklaySessionHud"):
            body_start = i
            break
    text = header + "\n".join(lines[body_start:]) + "\n"
    text = text.replace("public static void draw(ave mc)", "public static void draw(Minecraft mc)")
    text = text.replace("avn fr = getFontRenderer(mc);", "FontRenderer fr = mc.fontRendererObj;")
    helper_start = text.find("    private static avn getFontRenderer(ave mc) {")
    if helper_start != -1:
        helper_end = text.find("    private static native void nativePrepareDraw();", helper_start)
        if helper_end != -1:
            text = text[:helper_start] + text[helper_end:]
    text = text.replace("avn fr = mc.k", "FontRenderer fr = mc.fontRendererObj")
    text = text.replace("int w = fr.a(row)", "int w = fr.getStringWidth(row)")
    text = text.replace("bfl.E()", "GlStateManager.pushMatrix()")
    text = text.replace("bfl.F()", "GlStateManager.popMatrix()")
    text = text.replace("bfl.b(", "GlStateManager.translate(")
    text = text.replace("bfl.a(", "GlStateManager.scale(")
    text = text.replace(
        "avp.a(0, 0, (int) baseWidth, (int) baseHeight, alpha << 24)",
        "Gui.drawRect(0, 0, (int) baseWidth, (int) baseHeight, alpha << 24)",
    )
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def write_session_hud_installer() -> None:
    src = JAVA / "DucklaySessionHudInstaller.java"
    out = JAVA / "DucklaySessionHudInstallerLunar.java"
    text = src.read_text(encoding="utf-8")
    header = (
        "import java.lang.reflect.Field;\n"
        "import java.lang.reflect.Modifier;\n"
        "import net.minecraft.client.gui.GuiIngame;\n\n"
    )
    lines = text.splitlines()
    body_start = 0
    for i, line in enumerate(lines):
        if line.startswith("public class DucklaySessionHudInstaller"):
            body_start = i
            break
    text = header + "\n".join(lines[body_start:]) + "\n"
    text = text.replace(
        "static void copyAvoFields(avo from, avo to)",
        "static void copyGuiIngameFields(GuiIngame from, GuiIngame to)",
    )
    text = text.replace("for (Class<?> c = avo.class;", "for (Class<?> c = GuiIngame.class;")
    out.write_text(text, encoding="utf-8")
    print(f"wrote {out.relative_to(PARENT)}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--gui-only", action="store_true")
    args = parser.parse_args()

    if args.gui_only:
        write_gui()
        return 0

    write_tab_overlay()
    write_render_global()
    write_hitbox_installer()
    write_session_ingame_gui()
    write_session_hud()
    write_session_hud_installer()
    write_gui()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
