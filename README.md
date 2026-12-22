# Tasheel (تسهيل) — Android App

Native Kotlin + Jetpack Compose productivity workspace with a **Monochrome + Violet + Refined Glassmorphism** design system, offline-first Room + optional Firebase Firestore sync, bilingual EN LTR / AR RTL support, Notes block editor with PDF export, Focus studio, Goals tracking, Progress analytics, and Bring-Your-Own-Key (BYOK) AI assistance.

## Automatic Debug APK Builds (GitHub Actions & Releases)

This repository includes `.github/workflows/build-debug-apk.yml`, which automatically compiles the debug APK and publishes it for direct download.

### Triggers
- **Push to `main` / `master`**: Builds `app-debug.apk`, uploads it as an Actions artifact (30 days), and updates the rolling **`latest-debug`** GitHub Release.
- **Push a version tag (`v*`, e.g. `v1.0.0`)**: Builds the APK and creates a dedicated versioned GitHub Release with release notes.
- **Pull requests to `main` / `master`**: Builds the APK and uploads it as an Actions artifact (without modifying releases).
- **Manual trigger**: Go to **Actions → Build & Release Debug APK → Run workflow** to trigger a build anytime (with optional unit tests toggle).

### Direct APK Download
After the workflow succeeds, download the APK directly from:
- **Latest rolling release:** `https://github.com/<OWNER>/<REPO>/releases/download/latest-debug/Tasheel-debug.apk`
- **All releases:** `https://github.com/<OWNER>/<REPO>/releases`

Each release includes:
- `Tasheel-debug.apk` — stable filename for direct download links
- `Tasheel-v<version>-b<run>-<sha>-debug.apk` (or `Tasheel-<tag>-debug.apk`) — identifiable build copy
- `SHA256SUMS.txt` — checksum file for integrity verification

### Required GitHub Repository Setting
If release publishing fails with a permission error (`403` / `Resource not accessible by integration`), enable write permissions:
1. Open **Settings → Actions → General** in your GitHub repository.
2. Under **Workflow permissions**, select **Read and write permissions**.
3. Click **Save**, then re-run the workflow.

### Build Notes
- **JDK:** 21 (Temurin)
- **Gradle Wrapper:** Gradle 9.3.1
- **Debug Keystore:** Automatically decoded from `debug.keystore.base64` (keeps consistent debug signing across builds so APKs update cleanly over previous installs). Do not overwrite or delete `debug.keystore.base64` if you want seamless in-place updates.
- **Firebase Config:** `app/google-services.json` is respected when present; builds also pass gracefully without it (`googleServices.missing.passthrough=true`).
