# GlassHome — Design & Architecture Specification (Infinix GT 50 Pro)

## 1. Target Hardware & OS Constraints
- **Device**: Infinix GT 50 Pro (Android 16 / API 36, XOS 16)
- **Display**: 6.78" LTPS AMOLED, `1208 × 2644 px` (`19.5:9`, `429 ppi`), adaptive `30–144Hz`
- **SoC / Memory / Battery**: MediaTek Dimensity 8400 Ultimate, 12GB LPDDR5X, 6500mAh (`45W` wired / `30W` wireless)
- **Strict Exclusions (DO NOT BUILD)**:
  - No custom Dynamic Island (even if shown in visual mockups, ignore it).
  - No custom Control Center.
  - No `SYSTEM_ALERT_WINDOW` or `NotificationListenerService` permissions.
  - Always defer status bar, Dynamic Bar, Control Center, and GT Triggers to native XOS 16.

## 2. Exact 4-Page Horizontal Layout (`HorizontalPager`)
- **Startup Default**: `initialPage = 1` (**Home 1**), NOT Today View.
- **Swipe Feel**: Bi-directional GPU-accelerated transition (`~240ms`, `graphicsLayer`, `SpringSpec` tuned for 144Hz).

| Page Index | Screen Name | Vertical Scroll | Dock + Pill `"Cari"` + Page Dots | Core Content |
| :--- | :--- | :--- | :--- | :--- |
| `0` | **Today View** | **Allowed** (`contentPadding.bottom = 28.dp`) | **HIDDEN** | 5 exclusive iOS widgets: 4-ring Ecosystem Battery (GT 50 Pro, TWS, Watch, Cooler), Interactive Reminders checklist, Weekly Screen Time bar chart, World Clock (JKT/TYO/LON), Photo Memory card |
| `1` | **Home 1 (Default)** | **LOCKED (No scroll)** | **VISIBLE** | Fixed-height `128.dp` `VerticalPager` **Smart Stack** (`clipToBounds()`) + `4×4` squircle icon grid + iOS folder modal |
| `2` | **Home 2** | **LOCKED (No scroll)** | **VISIBLE** | Clean GT 50 Pro System & Battery widget (text separated from blur layer!) + `4×4` squircle icon grid |
| `3` | **App Library** | **LOCKED (No scroll)** | **HIDDEN** | Top frosted search bar (`"Perpustakaan Aplikasi"`), NO big `"App Library"` title, clean `2×2` category folder grid (no empty gray placeholder squares) |

## 3. Bottom Dock Footer (Visible ONLY on `page == 1 || page == 2`)
Wrap with `AnimatedVisibility(fadeIn + slideInVertically / fadeOut + slideOutVertically, ~200ms)`.
Stack vertically (`Column`, `horizontalAlignment = Alignment.CenterHorizontally`):
1. **Top**: Liquid Glass pill button **`Cari`** (search icon + `"Cari"` text).
2. **Middle** (`Spacer(10.dp)`): **4 page indicator dots** (active dot elongated `16.dp` white, inactive `6.dp` `white/40`).
3. **Bottom** (`Spacer(10.dp)`): **Liquid Glass Dock** with 4 squircle icons (Phone, Browser, Messages, Camera), symmetric padding.

## 4. Widget & Rendering Anti-Bug Rules
- **Smart Stack (`Home 1`)**: MUST have fixed height **`128.dp`** + `.clipToBounds()` so app icons underneath NEVER jump down when switching cards (especially Battery Status card). Supports vertical swipe (`VerticalPager`) between Weather, GT 50 Pro Battery (6500mAh / 144Hz), Calendar, and Screen Time.
- **No Double / Blurry Text (`Home 2`)**: NEVER apply `RenderEffect.createBlurEffect()` on a parent composable containing `Text`. Render translucent/blurred card background in a sibling `Box` behind the sharp `Text` layer.
- **Liquid Glass GPU Budget**: Keep blur radii lightweight (`10–18.dp`) and avoid stacking multiple full-screen blurs simultaneously to sustain smooth 144Hz rendering.

## 5. Quick Search (Spotlight) & Edit Mode (Jiggle)
- **Quick Search Triggers**: Pull down on Home 1/Home 2, tap `"Cari"` pill, or tap App Library search bar.
- **No Auto-Keyboard**: DO NOT call `FocusRequester.requestFocus()` or show the soft keyboard when Spotlight opens. Keyboard opens ONLY when user taps the text input field.
- **Multi-Source Results**: Group live results into 3 sections: **Apps** (`LauncherApps`/`PackageManager`), **Contacts** (`ContactsContract`, `READ_CONTACTS`), **Files** (`MediaStore`).
- **Jiggle / Edit Mode**: Triggered by `~500ms` long-press on any icon. `"Selesai"` button MUST sit on top (`zIndex(100f)`) with high contrast (white pill, dark text). Tapping empty space or Home gesture bar also exits Edit Mode.

## 6. Icon Engine & Atmo Engine Wallpaper (100% Offline)
- **Icons**: Squircle (`22.5%` corner radius). 4 modes: `Light`, `Dark`, `Clear` (glass), `Tinted` (color picker). 2 Liquid Glass modes: `Clear` & `Tinted`.
- **Atmo Engine Effects (7 local offline effects)**: `Original`, `Atmosphere`, `Reeded Glass`, `Frosted Blur`, `Halftone Print`, `Color Fill (B&W)`, `VHS Tape`.
- **Fine-Tuning Sliders**: `Blur`, `Dimness`, `Film Grain`, `Transition Duration` (`150–1000ms`, default `380ms`).
- **Apply Modes (3)**:
  1. `Always`: Effect stays active on Lock & Home.
  2. `Normal` (`Unlock: Blur → Sharp`): Effect active on Lock Screen, smoothly clears on Unlock to Home.
  3. `Reverse` (`Unlock: Sharp → Blur`): Wallpaper stays crisp/non-blur on Lock Screen, smoothly applies blur/effect on Unlock to Home.
- **Lock ↔ Unlock Animation (`~380ms`, `graphicsLayer`)**:
  - Wallpaper zoom-ease `1.12f` (Lock) → `1.0f` (Home).
  - Lock clock (`Glass` / `Translucent` / `Adaptive`) lifts upward & fades out.
  - Smart Stack glides down from top, Dock rises from bottom, icons enter with staggered row delay (`~30ms`/row).
  - Subtle radial light flash fade-out (`~400ms`) on unlock completion.
- **Local Upload & Auto Playlist**: Gallery image picker + configurable auto-rotate playlist (zero server uploads).

## 7. XOS 16 Setup Checklist & APK Auto-Build
- In-app checklist: (1) Default Home App, (2) Phone Master Auto-Start, (3) Unrestricted Battery, (4) 144Hz Refresh Rate.
- Build config: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 29`, compatible AGP/Kotlin/Compose BOM.
- Automation: Include `.github/workflows/build-apk.yml` (JDK 17 → `./gradlew assembleDebug` → upload `app-debug.apk` artifact) plus `build_apk.bat` / `build_apk.sh`.
