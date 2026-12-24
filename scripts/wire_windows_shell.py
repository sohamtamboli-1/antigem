#!/usr/bin/env python3
"""
Idempotently wraps the Windows app's DesktopShell(...) entry point in
AndroidStyleWindowsShell { ... } so Windows opens straight into the
Android-style AntiGem UI (Pages + Design Canvas + Chat + Settings)
while keeping the original Connections/Bridge screen accessible.
"""
from pathlib import Path
import sys


def wrap_desktop_shell(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    if "AndroidStyleWindowsShell" in text:
        print(f"[unchanged] {path} already wired")
        return False

    needle = "DesktopShell("
    idx = text.find(needle)
    if idx == -1:
        print(f"[skip] {needle} not found in {path}")
        return False

    start = idx + len(needle) - 1
    depth = 0
    end = -1
    for i in range(start, len(text)):
        ch = text[i]
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                end = i + 1
                break

    if end == -1:
        print(f"[skip] could not match parens for {needle} in {path}")
        return False

    original_call = text[idx:end]
    wrapped = (
        "ai.antigem.desktop.shell.AndroidStyleWindowsShell {\n"
        f"        {original_call}\n"
        "    }"
    )
    updated = text[:idx] + wrapped + text[end:]
    path.write_text(updated, encoding="utf-8")
    print(f"[patched] {path}")
    return True


def main() -> int:
    main_kt = Path("desktop/desktopApp/src/main/kotlin/ai/antigem/desktop/Main.kt")
    if not main_kt.exists():
        print(f"[error] {main_kt} not found")
        return 1
    wrap_desktop_shell(main_kt)
    return 0


if __name__ == "__main__":
    sys.exit(main())
