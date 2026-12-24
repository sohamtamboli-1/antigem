#!/usr/bin/env python3
"""
Idempotently wires AppViewMode.DESIGN and DesignCanvasScreen into AntiGem's
Pages grid, FloatingSwitcherWidget, BottomNavigation, and MainActivity.
Safe to run multiple times (skips any patch already present).
"""
from pathlib import Path
import re

ROOT = Path(".")


def patch_file(rel_path: str, marker: str, transform) -> None:
    p = ROOT / rel_path
    if not p.exists():
        print(f"[skip] {rel_path} not found")
        return
    src = p.read_text(encoding="utf-8")
    if marker in src:
        print(f"[ok]   {rel_path} already wired")
        return
    updated = transform(src)
    if updated == src:
        print(f"[warn] {rel_path} anchor not matched; leaving untouched")
        return
    p.write_text(updated, encoding="utf-8")
    print(f"[done] {rel_path} wired")


# 1. AppViewMode.kt
def patch_view_mode(src: str) -> str:
    if "TEAMS," in src:
        return src.replace("TEAMS,", "TEAMS,\n    DESIGN,", 1)
    if "TERMINAL," in src:
        return src.replace("TERMINAL,", "TERMINAL,\n    DESIGN,", 1)
    return src


# 2. PageOverview.kt
def patch_page_overview(src: str) -> str:
    anchor = '"teams" -> OverviewPage("teams", AppViewMode.TEAMS, L.common.teams, Icons.Outlined.Groups)'
    line = '\n    "design" -> OverviewPage("design", AppViewMode.DESIGN, "Design", Icons.Outlined.DesignServices)'
    if anchor in src:
        src = src.replace(anchor, anchor + line, 1)
        if "import androidx.compose.material.icons.outlined.DesignServices" not in src:
            src = src.replace(
                "import androidx.compose.material.icons.outlined.Groups",
                "import androidx.compose.material.icons.outlined.DesignServices\nimport androidx.compose.material.icons.outlined.Groups",
                1,
            )
    return src


# 3. FloatingSwitcherWidget.kt
def patch_switcher(src: str) -> str:
    anchor = '"teams" -> currentViewMode == AppViewMode.TEAMS'
    if anchor in src:
        src = src.replace(anchor, anchor + '\n                    "design" -> currentViewMode == AppViewMode.DESIGN', 1)
    icon_anchor = '"teams" -> Icons.Outlined.Groups'
    if icon_anchor in src:
        src = src.replace(icon_anchor, icon_anchor + '\n                    "design" -> Icons.Outlined.DesignServices', 1)
        if "import androidx.compose.material.icons.outlined.DesignServices" not in src:
            src = src.replace(
                "import androidx.compose.material.icons.outlined.Groups",
                "import androidx.compose.material.icons.outlined.DesignServices\nimport androidx.compose.material.icons.outlined.Groups",
                1,
            )
    return src


# 4. BottomNavigation.kt
def patch_bottom_nav(src: str) -> str:
    return re.sub(
        r'("teams")(\s*[,)])',
        r'\1, "design"\2',
        src,
        count=1,
    )


# 5. MainActivity.kt (deep-link / restore mapping)
def patch_main_activity(src: str) -> str:
    anchor = '"TEAMS" -> AppViewMode.TEAMS'
    if anchor in src:
        src = src.replace(anchor, anchor + '\n                    "DESIGN" -> AppViewMode.DESIGN', 1)
    return src


if __name__ == "__main__":
    patch_file("app/src/main/java/ai/antigem/AppViewMode.kt", "DESIGN", patch_view_mode)
    patch_file("app/src/main/java/ai/antigem/ui/components/PageOverview.kt", '"design"', patch_page_overview)
    patch_file("app/src/main/java/ai/antigem/ui/components/FloatingSwitcherWidget.kt", '"design"', patch_switcher)
    patch_file("app/src/main/java/ai/antigem/data/preferences/BottomNavigation.kt", '"design"', patch_bottom_nav)
    patch_file("app/src/main/java/ai/antigem/MainActivity.kt", '"DESIGN"', patch_main_activity)
