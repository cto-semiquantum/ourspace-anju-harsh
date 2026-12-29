# OUR SPACE — Automatic Android Update System Report

**Date:** 2026-12-29  

## 1. Implemented Components
1. **Firestore Release Metadata (`app_config/android_release`)**:
   - Protected by `firestore.rules`: authenticated paired users can read; **only `harsh@love.com`** can write release metadata.
2. **Android `UpdateManager.kt` + `FileProvider`**:
   - Checks `app_config/android_release` on startup (`versionCode > BuildConfig.VERSION_CODE`, preventing downgrades).
   - Downloads APK over HTTPS with live progress, verifies **SHA-256** checksum, and launches Android Package Installer via `FileProvider` (handling `REQUEST_INSTALL_PACKAGES` consent cleanly).
   - Supports both optional and `mandatory` updates.
3. **GitHub Actions (`.github/workflows/android-release.yml`)**:
   - Automatically builds `app-debug.apk`, computes `sha256.txt`, and uploads both to GitHub Releases on `v*` tags.

## 2. How to Publish an Update
1. Bump `versionCode` and `versionName` in `ourspace-android/app/build.gradle.kts` and push a tag `v1.0.1` (or upload APK to GitHub Releases).
2. Update `app_config/android_release` in Firestore (signed in as `harsh@love.com`) with `versionCode`, `versionName`, `apkUrl`, `sha256`, `releaseNotes`, and `mandatory`.
3. When Anju opens the app, she will see the **Update Available** dialog and can install in 1 tap!
