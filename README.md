# Tasheel (تسهيل) — Android App

Native Kotlin + Jetpack Compose productivity workspace with a **Monochrome + Violet + Refined Glassmorphism** design system, offline-first Room + optional Firebase Firestore sync, bilingual EN LTR / AR RTL support, Notes block editor with PDF export, Focus studio, Goals tracking, Progress analytics, and Bring-Your-Own-Key (BYOK) AI assistance.

- **Repository:** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition
- **Android Support:** **Android 8.0 Oreo+ (`minSdk 26`, `targetSdk 37`)**
- **Package ID:** `com.aistudio.tasheel.qxmtrk`

---

## GitHub Actions Links (All Build Channels)

| Action | Workflow Link | Trigger | Output |
| :--- | :--- | :--- | :--- |
| **All Actions** | [Open Actions Dashboard](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/actions) | — | All workflow runs & artifacts |
| **Debug APK** | [Build & Release Debug APK](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/actions/workflows/build-debug-apk.yml) | Push to `main`/`master`/`dev`/`develop`, PRs, manual | `Tasheel-debug.apk` (auto retry + failure logs) |
| **Beta APK** | [Build & Release Beta APK](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/actions/workflows/build-beta-apk.yml) | Push to `main`/`master`/`beta`, tags `v*-beta*` / `v*-rc*` / `v*-alpha*`, manual | `Tasheel-beta.apk` (unit tests + auto retry + failure logs) |
| **Release APK + AAB** | [Build & Release Production APK + AAB](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/actions/workflows/build-release-apk.yml) | Push to `main`/`master`, stable tags `v*`, manual | `Tasheel-release.apk` + `Tasheel-release.aab` (unit tests + auto retry + failure logs) |

---

## Direct APK / AAB Downloads (GitHub Releases)

- **All Releases:** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/releases
- **Latest Debug APK:** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/releases/download/latest-debug/Tasheel-debug.apk
- **Latest Beta APK:** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/releases/download/latest-beta/Tasheel-beta.apk
- **Latest Release APK:** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/releases/download/latest-release/Tasheel-release.apk
- **Latest Release AAB (Play Store):** https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/releases/download/latest-release/Tasheel-release.aab

Each release also includes a versioned copy (`Tasheel-v<version>-b<run>-<sha>*.apk`) and `SHA256SUMS.txt` for integrity verification.

---

## One-Time GitHub Setup

### 1. Enable Release Publishing Permissions
If any workflow shows `403 Resource not accessible by integration`:
1. Open [Actions Settings](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/settings/actions).
2. Under **Workflow permissions**, select **Read and write permissions**.
3. Click **Save** and re-run the workflow.

### 2. Optional: Permanent Release & Beta Signing Secrets
Debug builds automatically decode `debug.keystore.base64` (keeps identical debug signatures across updates).

For **permanent Play-Store-ready signing** and seamless in-place updates on **Beta** and **Release**, add these secrets under [Repository Secrets](https://github.com/abderahmanemzozit-lang/Tasheel-app-public-edition/settings/secrets/actions):
- `RELEASE_KEYSTORE_BASE64`: base64-encoded JKS/PKCS12 keystore containing key alias **`upload`**
- `STORE_PASSWORD`: keystore password
- `KEY_PASSWORD`: key password for alias `upload`

If those secrets are not configured yet, the Beta and Release workflows safely generate a temporary CI keystore (alias `upload`) so APKs and AABs still build and download cleanly right away.

---

## Fixes Included for Debugging & Android 8.0+
- **Android 8.0+ (`minSdk = 26`)**: Raised minimum SDK from 24 to 26 for full adaptive icon, notification channel, and modern Android API support.
- **Notification small icon (`ic_notification_tasheel.xml`)**: Added a transparent monochrome geometric `T` silhouette so Android 8+ status bar notifications never render as a solid white square.
- **Runtime permission safety (`ReminderScheduler.kt`)**: Added explicit `POST_NOTIFICATIONS` permission check and `SecurityException` handling around `notify()`, clearing the Lint `MissingPermission` error.
- **Compose configuration safety (`MainActivity.kt`)**: Switched to `LocalConfiguration.current` in `rememberLocalizedContext()`, clearing the Lint `LocalContextConfigurationRead` error.
- **AAB bilingual support (`app/build.gradle.kts`)**: Added `bundle { language { enableSplit = false } }` so in-app English/Arabic switching always works on Play Store / AAB installs.
