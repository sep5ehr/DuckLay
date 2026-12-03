#!/usr/bin/env python3
"""Bootstrap lunar/ — fork Lunar Client depuis src/ vanilla actuel.

Copie le code source vanilla, ajoute ClassFinder + lunar_runtime,
convertit les mappings obfusques -> MCP Lunar, et applique les patches d'init.
"""

from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

PARENT = Path(__file__).resolve().parents[1]
DEFAULT_TARGET = PARENT / "lunar"
PLATFORM_LUNAR = PARENT / "platform" / "lunar"

LUNAR_PLATFORM_FILES = (
    "class_finder.h",
    "class_finder.cpp",
    "class_finder_log.h",
    "class_finder_log.cpp",
    "class_finder_obf_map.h",
    "jni_mc_loader.h",
    "lunar_runtime.h",
    "lunar_runtime.cpp",
)

COPY_JAVA_HEADERS = (
    "FrenchifyGuiNewChat.h",
    "FrenchifyPacketLog.h",
)

COPY_DIRS = (
    ("java_src/lunar_headers", "java_src/lunar_headers"),
    ("java_src/stubs_lunar", "java_src/stubs_lunar"),
    ("config", "config"),
)

COPY_FILES = (
    ("scripts/convert_lunar_mappings.py", "scripts/convert_lunar_mappings.py"),
    ("scripts/compile_lunar_headers.ps1", "scripts/compile_lunar_headers.ps1"),
    ("scripts/generate_lunar_java.py", "scripts/generate_lunar_java.py"),
    ("scripts/make_lunar_gui.py", "scripts/make_lunar_gui.py"),
    ("release_lunar/scripts/compile_gui_lunar.ps1", "scripts/compile_gui_lunar.ps1"),
    ("release_lunar/scripts/compile_tab_overlay_lunar.ps1", "scripts/compile_tab_overlay_lunar.ps1"),
    ("release_lunar/scripts/compile_hitbox_lunar.ps1", "scripts/compile_hitbox_lunar.ps1"),
)

CMAKE_TEMPLATE = """cmake_minimum_required(VERSION 3.14)

project(FrenchifyLunar)

find_package(JNI REQUIRED)
include_directories(${JNI_INCLUDE_DIRS})
set(CMAKE_POLICY_DEFAULT_CMP0077 NEW)
include(FetchContent)
set(FETCHCONTENT_QUIET OFF)

FetchContent_Declare(
    curl
    URL https://github.com/curl/curl/releases/download/curl-8_12_1/curl-8.12.1.tar.xz
    URL_HASH SHA256=0341f1ed97a26c811abaebd37d62b833956792b7607ea3f15d001613c76de202
)

set(BUILD_CURL_EXE OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(CURL_STATICLIB ON CACHE BOOL "" FORCE)
set(HTTP_ONLY ON CACHE BOOL "" FORCE)
set(CURL_ENABLE_SSL ON CACHE BOOL "" FORCE)
set(CURL_USE_SCHANNEL ON CACHE BOOL "" FORCE)
set(CMAKE_USE_SCHANNEL ON CACHE BOOL "" FORCE)
set(CMAKE_USE_OPENSSL OFF CACHE BOOL "" FORCE)
set(CURL_USE_OPENSSL OFF CACHE BOOL "" FORCE)
set(CURL_DISABLE_LDAP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_TELNET ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_DICT ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_FILE ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_TFTP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_FTP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_RTSP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_POP3 ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_IMAP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_SMTP ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_GOPHER ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_MQTT ON CACHE BOOL "" FORCE)
set(CURL_DISABLE_WEBSOCKETS ON CACHE BOOL "" FORCE)
set(CURL_USE_LIBPSL OFF CACHE BOOL "" FORCE)
set(CURL_ZLIB OFF CACHE BOOL "" FORCE)
set(CURL_BROTLI OFF CACHE BOOL "" FORCE)
set(CURL_ZSTD OFF CACHE BOOL "" FORCE)
set(CURL_USE_NGHTTP2 OFF CACHE BOOL "" FORCE)
set(CURL_USE_LIBSSH2 OFF CACHE BOOL "" FORCE)

FetchContent_MakeAvailable(curl)

add_library(ChatReaderLunar SHARED
    src/dllmain.cpp
    src/utils.cpp
    src/jni_helpers.cpp
    src/class_finder.cpp
    src/class_finder_log.cpp
    src/anticheat.cpp
    src/colored_hitboxes.cpp
    src/tab_overlay.cpp
    src/player_api.cpp
    src/denick.cpp
    src/number_denicker.cpp
    src/session_stats.cpp
    src/party_queue_detector.cpp
    src/hold_rd.cpp
    src/quickbuy.cpp
    src/trade_indicator.cpp
    src/lunar_runtime.cpp
)

target_compile_definitions(ChatReaderLunar PRIVATE CURL_STATICLIB FRENCHIFY_LUNAR)
target_link_libraries(ChatReaderLunar PRIVATE ${JNI_LIBRARIES} CURL::libcurl opengl32)
target_include_directories(ChatReaderLunar PRIVATE ${curl_SOURCE_DIR}/include)

add_custom_command(TARGET ChatReaderLunar POST_BUILD
    COMMAND ${CMAKE_COMMAND} -E make_directory "$<TARGET_FILE_DIR:ChatReaderLunar>/config"
    COMMAND ${CMAKE_COMMAND} -E copy_if_different
        "${CMAKE_SOURCE_DIR}/config/known-nicks.json"
        "$<TARGET_FILE_DIR:ChatReaderLunar>/config/known-nicks.json"
    COMMENT "Copy known-nicks.json beside ChatReaderLunar.dll"
)

add_executable(InjectorLunar src/injector.cpp)
target_compile_definitions(InjectorLunar PRIVATE FRENCHIFY_LUNAR_INJECTOR)
"""

README_TEMPLATE = """Frenchify Inject — lunar/ (Lunar Client 1.8.9)
=============================================

Fork genere depuis src/ vanilla + ClassFinder MCP pour Lunar Client.

## Pourquoi un fork separe ?

Lunar Client utilise des noms MCP deobfusques (net/minecraft/...) et un
ClassLoader custom. Le vanilla Badlion/lanceur utilise des noms obfusques
(ave, h, A, ...). class_finder.cpp resout les classes via le ClassLoader
client et met en cache les jclass.

## Build

  cd lunar
  cmake -B build -DCMAKE_BUILD_TYPE=Release
  cmake --build build --config Release

## Inject

  lunar\\build\\Release\\
  - InjectorLunar.exe  ->  ChatReaderLunar.dll

## Regenerer depuis src/ vanilla (apres modifs)

  python ..\\scripts\\bootstrap_lunar_client.py

Mappings MCP : ../mcp/joined.srg
Bytecode Java Lunar : java_src/lunar_headers/*Lunar.h

## Fichiers Lunar-only

  src/class_finder.cpp   — ClassFinder (McFindClass + cache)
  src/class_finder_log.cpp — Fenêtre logs résolution classes (MCP vs obf)
  src/lunar_runtime.cpp  — ClientPump, tab polling JNI, pas de chat hook vanilla
"""


def copy_glob(src_dir: Path, dst_dir: Path, pattern: str) -> int:
    count = 0
    for path in sorted(src_dir.glob(pattern)):
        shutil.copy2(path, dst_dir / path.name)
        count += 1
    return count


def patch_lunar_boot_log(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    original = text

    if '#include "class_finder_log.h"' not in text:
        if '#include "class_finder.h"' in text:
            text = text.replace(
                '#include "class_finder.h"',
                '#include "class_finder.h"\n#include "class_finder_log.h"',
                1,
            )
        elif '#include "lunar_runtime.h"' in text:
            text = text.replace(
                '#include "lunar_runtime.h"',
                '#include "class_finder_log.h"\n#include "lunar_runtime.h"',
                1,
            )

    text = text.replace("void FrenchifyBootLog(const char*) {}\n", "")
    text = text.replace("void FrenchifyBootLog(const char* msg) {}\n", "")

    boot_impl = (
        "\nvoid FrenchifyBootLog(const char* msg) {\n"
        "    if (msg) ClassFinderLogLine(msg);\n"
        "}\n"
    )
    if "ClassFinderLogLine" not in text:
        marker = "static void BootLogInit(HMODULE mod) {"
        if marker in text:
            text = text.replace(marker, boot_impl + marker, 1)

    if "ClassFinderLogInit(mod)" not in text:
        text = text.replace(
            "    GetModuleFileNameA(mod, buf, MAX_PATH);",
            "    ClassFinderLogInit(mod);\n    GetModuleFileNameA(mod, buf, MAX_PATH);",
            1,
        )

    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def patch_lunar_dllmain(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    original = text

    if '#include "lunar_runtime.h"' not in text:
        if '#include "class_finder.h"' in text:
            text = text.replace(
                '#include "class_finder.h"',
                '#include "class_finder.h"\n#include "lunar_runtime.h"',
                1,
            )
        elif '#include "globals.h"' in text:
            text = text.replace(
                '#include "globals.h"',
                '#include "globals.h"\n#include "class_finder.h"\n#include "lunar_runtime.h"',
                1,
            )

    if 'void FrenchifyBootLog(const char*)' not in text:
        boot_stub = '\nvoid FrenchifyBootLog(const char*) {}\n'
        marker = 'static void BootLogInit(HMODULE mod) {'
        if marker in text:
            text = text.replace(marker, boot_stub + marker, 1)

    text = text.replace(
        '        InstallNativeChatHook(env, loader);',
        '        // Lunar: hook chat vanilla incompatible — PollMinecraftChat via ClientPump.\n'
        '        Lunar_InitClientPump(env);',
    )

    if 'Lunar_ScheduleClientPump(g_jvmGlobal);' not in text:
        text = text.replace(
            '        EnsureWndProcHookAlive();',
            '        EnsureWndProcHookAlive();\n        Lunar_ScheduleClientPump(g_jvmGlobal);',
            1,
        )

    if 'Lunar_Shutdown(env);' not in text:
        text = text.replace(
            '        g_tabOverlay.shutdown(env);',
            '        Lunar_Shutdown(env);\n        g_tabOverlay.shutdown(env);',
            1,
        )

    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def patch_lunar_globals(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    original = text

    if 'namespace taboverlay' not in text:
        text = text.replace(
            '#include "../java_src/lunar_headers/FrenchifyGuiLunar.h"\n',
            '#include "../java_src/lunar_headers/FrenchifyGuiLunar.h"\n\n'
            'namespace taboverlay {\nclass OverlayController;\n}\n',
            1,
        )

    additions = """
extern taboverlay::OverlayController g_tabOverlay;
extern bool         g_tabHeld;
extern bool         g_useNativeTabPipeline;
extern std::string  g_tokensState;
extern bool         g_tabOverlayGuiEnabled;
extern bool         g_tabOverlayStateAllowed;
extern std::atomic<bool> g_injectReady;

void FrenchifyBootLog(const char* msg);
"""
    if 'extern taboverlay::OverlayController g_tabOverlay' not in text:
        marker = 'void PumpMinecraftClientLogic(JNIEnv* env, jobject mcObj, jclass mcClass);'
        if marker in text:
            text = text.replace(marker, additions.strip() + '\n\n' + marker, 1)
        else:
            text = text.rstrip() + additions

    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def patch_lunar_dllmain_exports(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    original = text
    replacements = [
        ('static taboverlay::OverlayController g_tabOverlay;', 'taboverlay::OverlayController g_tabOverlay;'),
        ('static bool g_tabHeld = false;', 'bool g_tabHeld = false;'),
        ('static bool g_useNativeTabPipeline = false;', 'bool g_useNativeTabPipeline = false;'),
        ('static std::string g_tokensState = "Unknown";', 'std::string g_tokensState = "Unknown";'),
        ('static bool g_tabOverlayGuiEnabled = true;', 'bool g_tabOverlayGuiEnabled = true;'),
        ('static bool g_tabOverlayStateAllowed = false;', 'bool g_tabOverlayStateAllowed = false;'),
        ('static std::atomic<bool> g_injectReady{false};', 'std::atomic<bool> g_injectReady{false};'),
        ('static jclass g_mcClassGlobal = nullptr;', 'jclass g_mcClassGlobal = nullptr;'),
        ('static jclass g_customGuiClassGlobal = nullptr;', 'jclass g_customGuiClassGlobal = nullptr;'),
        ('static jobject g_injectClassLoaderGlobal = nullptr;', 'jobject g_injectClassLoaderGlobal = nullptr;'),
        ('static jmethodID g_midGetMinecraftStatic = nullptr;', 'jmethodID g_midGetMinecraftStatic = nullptr;'),
    ]
    for old, new in replacements:
        text = text.replace(old, new)
    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def bootstrap(target: Path, wipe: bool) -> int:
    src_vanilla = PARENT / "src"
    if not src_vanilla.is_dir():
        print(f"Missing vanilla src: {src_vanilla}")
        return 1
    if not PLATFORM_LUNAR.is_dir():
        print(f"Missing platform/lunar: {PLATFORM_LUNAR}")
        return 1

    if wipe and target.exists():
        shutil.rmtree(target)
    target.mkdir(parents=True, exist_ok=True)

    compile_headers = PARENT / "scripts" / "compile_lunar_headers.ps1"
    if compile_headers.is_file():
        print("Regenerating lunar Java headers (MCP bytecode)...")
        proc_hdr = subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(compile_headers)],
            cwd=str(PARENT),
            check=False,
        )
        if proc_hdr.returncode != 0:
            print("WARN: compile_lunar_headers.ps1 failed — using existing headers")

    dst_src = target / "src"
    dst_src.mkdir(parents=True, exist_ok=True)

    n = copy_glob(src_vanilla, dst_src, "*.cpp")
    n += copy_glob(src_vanilla, dst_src, "*.h")
    print(f"Copied {n} file(s) from src/ -> {dst_src}")

    for name in LUNAR_PLATFORM_FILES:
        src = PLATFORM_LUNAR / name
        if not src.is_file():
            print(f"Missing platform file: {src}")
            return 1
        shutil.copy2(src, dst_src / name)
        print(f"Copied platform/lunar/{name}")

    for rel_src, rel_dst in COPY_DIRS:
        s = PARENT / rel_src
        d = target / rel_dst
        if s.is_dir():
            if d.exists():
                shutil.rmtree(d)
            shutil.copytree(s, d)
            print(f"Copied dir: {rel_src}")

    (target / "scripts").mkdir(parents=True, exist_ok=True)
    (target / "java_src").mkdir(parents=True, exist_ok=True)
    for header in COPY_JAVA_HEADERS:
        src_h = PARENT / "java_src" / header
        if src_h.is_file():
            shutil.copy2(src_h, target / "java_src" / header)
            print(f"Copied java header: {header}")

    for rel_src, rel_dst in COPY_FILES:
        s = PARENT / rel_src
        d = target / rel_dst
        if s.is_file():
            d.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(s, d)
            print(f"Copied script: {rel_dst}")

    (target / "CMakeLists.txt").write_text(CMAKE_TEMPLATE, encoding="utf-8")
    (target / "README.txt").write_text(README_TEMPLATE, encoding="utf-8")

    convert = PARENT / "scripts" / "convert_lunar_mappings.py"
    print("Running convert_lunar_mappings.py ...")
    proc = subprocess.run(
        [sys.executable, str(convert), "--target", str(target), "--mcp-root", str(PARENT)],
        check=False,
    )
    if proc.returncode != 0:
        return proc.returncode

    dllmain = dst_src / "dllmain.cpp"
    if dllmain.is_file():
        changed = False
        if patch_lunar_dllmain_exports(dllmain):
            print("Patched dllmain.cpp exports for lunar_runtime")
            changed = True
        if patch_lunar_dllmain(dllmain):
            print("Patched dllmain.cpp for Lunar runtime")
            changed = True
        if patch_lunar_boot_log(dllmain):
            print("Patched dllmain.cpp boot log window")
            changed = True

    globals_h = dst_src / "globals.h"
    if globals_h.is_file() and patch_lunar_globals(globals_h):
        print("Patched globals.h for Lunar exports")

    print(f"\nOK: {target}")
    print("Next:")
    print(f"  cd {target.name}")
    print("  cmake -S . -B build -DCMAKE_BUILD_TYPE=Release")
    print("  cmake --build build --config Release")
    print("Or from repo root:")
    print("  powershell -File scripts/rebuild_lunar.ps1 -SkipBootstrap")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Bootstrap lunar/ Lunar Client fork from src/")
    parser.add_argument("--target", type=Path, default=DEFAULT_TARGET)
    parser.add_argument("--no-wipe", action="store_true", help="Do not delete existing lunar/")
    args = parser.parse_args()
    return bootstrap(args.target.resolve(), wipe=not args.no_wipe)


if __name__ == "__main__":
    raise SystemExit(main())
