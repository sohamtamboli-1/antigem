#!/usr/bin/env python3
"""
Idempotently wires AntiGem's Design Canvas into the app's Pages navigation
and fixes ALL exhaustive `when` expressions on `AppViewMode` in MainActivity.kt
(and related UI files).
"""
from pathlib import Path
import re
import sys

ROOT = Path(".")


def patch_file(rel_path: str, transform) -> bool:
    p = ROOT / rel_path
    if not p.exists():
        print(f"[skip] {rel_path} not found")
        return False
    orig = p.read_text(encoding="utf-8")
    updated = transform(orig)
    if updated != orig:
        p.write_text(updated, encoding="utf-8")
        print(f"[patched] {rel_path}")
        return True
    print(f"[unchanged] {rel_path}")
    return False


def patch_app_view_mode(text: str) -> str:
    if re.search(r"\bDESIGN\b", text):
        return text
    updated = re.sub(
        r"(\bTEAMS\b)(\s*,?)",
        r"\1,\n    DESIGN\2",
        text,
        count=1,
    )
    return updated


def patch_page_overview(text: str) -> str:
    if '"design"' in text:
        return text
    anchor = '"teams" -> OverviewPage("teams", AppViewMode.TEAMS, L.common.teams, Icons.Outlined.Groups)'
    if anchor in text:
        replacement = (
            anchor
            + '\n    "design" -> OverviewPage("design", AppViewMode.DESIGN, "Design", Icons.Outlined.Palette)'
        )
        text = text.replace(anchor, replacement, 1)
    if "Icons.Outlined.Palette" not in text:
        text = text.replace(
            "import androidx.compose.material.icons.outlined.Groups",
            "import androidx.compose.material.icons.outlined.Groups\nimport androidx.compose.material.icons.outlined.Palette",
            1,
        )
    return text


def patch_floating_switcher(text: str) -> str:
    if '"design"' in text:
        return text
    anchor = '"teams" -> currentViewMode == AppViewMode.TEAMS'
    if anchor in text:
        text = text.replace(
            anchor,
            anchor + '\n                    "design" -> currentViewMode == AppViewMode.DESIGN',
            1,
        )
    return text


def infer_design_rhs(rhs: str) -> str:
    s = rhs.strip()
    if s in ("true", "false"):
        return "false"
    if s == "null":
        return "null"
    if s.startswith('"') and s.endswith('"'):
        inner = s[1:-1]
        if inner.isupper():
            return '"DESIGN"'
        if inner.istitle():
            return '"Design"'
        return '"design"'
    if "Icons." in s:
        return "Icons.Outlined.Palette"
    if "Screen(" in s or "Page(" in s or "View(" in s:
        return "ai.antigem.ui.design.DesignCanvasScreen()"
    if s == "Unit" or s.startswith("{"):
        return "Unit"
    if "L." in s:
        return '"Design"'
    if "AppViewMode." in s:
        return "AppViewMode.DESIGN"
    return "Unit"


def patch_main_activity(text: str) -> str:
    if '"DESIGN" -> AppViewMode.DESIGN' not in text:
        text = text.replace(
            '"TEAMS" -> AppViewMode.TEAMS',
            '"TEAMS" -> AppViewMode.TEAMS\n                    "DESIGN" -> AppViewMode.DESIGN',
            1,
        )

    lines = text.splitlines()
    out = []
    teams_branch_re = re.compile(r"^(\s*)AppViewMode\.TEAMS\s*->\s*(.+?)\s*$")
    for idx, line in enumerate(lines):
        out.append(line)
        m = teams_branch_re.match(line)
        if m:
            indent, rhs = m.group(1), m.group(2)
            window = "\n".join(lines[max(0, idx - 6) : min(len(lines), idx + 6)])
            if "AppViewMode.DESIGN" not in window:
                design_rhs = infer_design_rhs(rhs)
                out.append(f"{indent}AppViewMode.DESIGN -> {design_rhs}")
                print(f"  [added DESIGN branch at {idx + 1}] -> {design_rhs}")

    result = "\n".join(out) + ("\n" if text.endswith("\n") else "")

    short_lines = result.splitlines()
    short_out = []
    short_re = re.compile(r"^(\s*)TEAMS\s*->\s*(.+?)\s*$")
    for idx, line in enumerate(short_lines):
        short_out.append(line)
        m = short_re.match(line)
        if m:
            indent, rhs = m.group(1), m.group(2)
            window = "\n".join(short_lines[max(0, idx - 6) : min(len(short_lines), idx + 6)])
            if not re.search(r"\bDESIGN\s*->", window):
                design_rhs = infer_design_rhs(rhs)
                short_out.append(f"{indent}DESIGN -> {design_rhs}")
                print(f"  [added short DESIGN branch at {idx + 1}] -> {design_rhs}")

    return "\n".join(short_out) + ("\n" if result.endswith("\n") else "")


def main() -> int:
    for p in ROOT.rglob("AppViewMode.kt"):
        patch_file(str(p), patch_app_view_mode)

    for p in ROOT.rglob("PageOverview.kt"):
        patch_file(str(p), patch_page_overview)

    for p in ROOT.rglob("FloatingSwitcherWidget.kt"):
        patch_file(str(p), patch_floating_switcher)

    patch_file("app/src/main/java/ai/antigem/MainActivity.kt", patch_main_activity)

    for p in sorted((ROOT / "app/src/main/java/ai/antigem").rglob("*.kt")):
        rel = str(p)
        if rel.endswith(("MainActivity.kt", "PageOverview.kt", "FloatingSwitcherWidget.kt", "AppViewMode.kt")):
            continue
        txt = p.read_text(encoding="utf-8")
        if "AppViewMode.TEAMS ->" in txt and "AppViewMode.DESIGN ->" not in txt:
            patch_file(rel, patch_main_activity)

    print("[done] wire_design_canvas.py finished")
    return 0


if __name__ == "__main__":
    sys.exit(main())
