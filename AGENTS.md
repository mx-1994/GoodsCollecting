# GoodsCollecting — Agent Working Rules

## 1. Start Every Session With Context
- Read `progress.md` first to check active in-flight tasks, blockers, and immediate next steps.
- Before changing business rules, database schema, or system boundaries, consult `docs/PRD.md` and `docs/ARCHITECTURE.md` (single sources of truth).

## 2. Hard Product & Architecture Constraints (Do Not Violate)
- **Android 17 Only**: `minSdk = 37`, `targetSdk = 37`, `compileSdk = 37.1`. Do not add legacy API compatibility layers; keep layouts resizable and Edge-to-Edge compliant.
- **Zero Sensitive Permissions**: Never add `INTERNET` or storage permissions. Open product URLs via `Intent.ACTION_VIEW`; export/import backups strictly via SAF (`CreateDocument` / `OpenDocument`).
- **Exact Money & Date-Only Domain**:
  - Store all money in integer cents (`Long`) and parse/format exclusively via `MoneyUtils` (zero `Float`/`Double`).
  - Store, pick, and display dates strictly as `YYYY-MM-DD` via `DateUtils` (no hours/minutes/seconds anywhere).
  - Keep saved totals derived from SQL `SUM(saving_record.amount_cents)` (single source of truth).
- **Focused Scope**: No quick-save presets and no desktop widgets unless the user explicitly reverses this decision.
- **Lightweight Stack**: Pure Kotlin + Jetpack Compose + Material 3 + Room + built-in `org.json` + lightweight state navigation. Do NOT introduce Hilt, Retrofit, OkHttp, Glide, Lottie, or heavy animation/image libraries. Target Release APK `<= 5 MB`.
- **Visual Identity**: Maintain the card-game aesthetic (`CardGameTheme`: obsidian tabletop, rarity metallic frames, `Canvas` vector emblems/effects, 3D card-flip settlement reveal, adaptive collection binder).

## 3. Build & Verification (Windows Local Environment)
- Clear proxy env vars before invoking Gradle so configured mirrors in `settings.gradle.kts` avoid local proxy TLS drops:
  ```powershell
  $env:HTTP_PROXY=""; $env:HTTPS_PROXY=""; .\gradlew.bat testDebugUnitTest assembleRelease --no-daemon --console=plain
  ```
- Local Android 17 emulator for runtime UI checks: AVD `GoodsCollecting_API37`.

## 4. Progress, Docs & Git Discipline
- Keep `progress.md` strictly as a lightweight active scratchpad (current baseline, in-progress work, immediate next items, blockers). Do NOT duplicate full PRD specs, architecture tables, or historical changelogs into `progress.md`.
- After completing a feature, bugfix, or release:
  - Record user-facing changes and technical debt in `docs/CHANGELOG.md` (under `[Unreleased]` or the released version);
  - Update `docs/PRD.md` / `docs/ARCHITECTURE.md` whenever baseline features, business rules, or Room schema change;
  - Clear finished items from `progress.md` and commit cleanly with a concise conventional commit message (`feat:`, `fix:`, `refactor:`, `docs:`, etc.).
- Never commit build artifacts, `.gradle/`, `.kotlin/`, or `local.properties`.
