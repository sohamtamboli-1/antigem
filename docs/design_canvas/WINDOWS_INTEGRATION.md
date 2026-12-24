# Windows 10/11 Integration Guide

## What Was Added
1. **Shared pure-Kotlin exporter (`app/src/main/java/ai/antigem/ui/design/DesignCodeExporter.kt`)**
   - Removed Android-only `org.json.JSONObject` / `JSONArray` imports so `DesignCanvasModels.kt`, `DesignCanvasViewModel.kt`, and `DesignCodeExporter.kt` compile identically on **Android (`:app`)** and **Windows JVM (`:desktopApp`)**.
2. **Desktop 3-Pane Design Canvas (`desktop/desktopApp/src/main/kotlin/ai/antigem/desktop/design/DesignCanvasDesktopScreen.kt`)**
   - Left sidebar: **Layers**, **Insert**, **Templates**
   - Center: Infinite dot-grid canvas with drag-to-move, bottom-right drag resize handle, smart alignment guides, pinned comment bubbles, and full-screen Preview mode
   - Right sidebar: **Style** (device presets, alignment, typography, radius, opacity, color swatches), **Change** (surgical element presets + AI prompt), **Comments** (review threads, replies, resolve, Apply with AI), **Code** (Compose / HTML+Tailwind / JSON Tokens)
   - Windows ergonomics: AWT system clipboard, inline status bar, live agent call bar, and keyboard shortcuts (`Ctrl+Z`, `Ctrl+Y` / `Ctrl+Shift+Z`, `Ctrl+D`, `Delete`, `Ctrl+G`).
3. **Windows 10/11 GitHub Actions template (`docs/design_canvas/build-windows.yml`)**
   - Builds `.msi`, `.exe`, or uber `.jar` on `windows-latest` and publishes directly to **GitHub Releases**.

## Remaining Wiring (4 Small Steps)

1. **Expose shared design source files to `:desktopApp`** in `desktop/desktopApp/build.gradle.kts` (add to the existing Android source allowlist):
   - `app/src/main/java/ai/antigem/ui/design/DesignCanvasModels.kt`
   - `app/src/main/java/ai/antigem/ui/design/DesignCanvasViewModel.kt`
   - `app/src/main/java/ai/antigem/ui/design/DesignCodeExporter.kt`
2. **Add `DESIGN` mode** in `app/src/main/java/ai/antigem/AppViewMode.kt` and enable it in `desktop/desktopApp/src/main/kotlin/ai/antigem/desktop/shell/DesktopNavigation.kt`.
3. **Mount `DesignCanvasDesktopScreen`** inside `desktop/desktopApp/src/main/kotlin/ai/antigem/desktop/shell/DesktopShell.kt` when `AppViewMode.DESIGN` is active, wiring `onAskAi`, `onOpenInIde`, `onStartLiveCall`, and `onEndLiveCall`.
4. **Enable the Windows workflow**: move `docs/design_canvas/build-windows.yml` to `.github/workflows/build-windows.yml` in the GitHub editor and commit to `main` (GitHub blocks MCP writes under `.github/workflows/` without the `workflow` scope).

## Local Build & Verification Command
```bash
./gradlew -p desktop :desktopApp:packageMsi --no-daemon --stacktrace
```
