# OUR SPACE 2.0 — Backend Architecture Decision Report

**Date:** 2026-12-29  
**Decision:** Retain **Firebase + Supabase** as the permanent primary production backend. Cancel MilesWeb PostgreSQL migration.

## 1. Final Architecture
- **Firebase (`anju-harsh-ourspace-2026-7efdd`)**:
  - Firebase Authentication (`harsh@love.com`, `anju@love.com`)
  - Cloud Firestore (`couples/{coupleId}/...` for photos metadata, messages, questions, letters, diary, together, capsules, pet, games, pings, songs, moods, calendar)
  - Deployed `firestore.rules` enforcing 2-member couple isolation, server-side `unlockAt` for Letters & Time Capsules, and `isPrivate` for Diary.
- **Supabase (`wxbifoqmyxoeunjxcnwb`)**:
  - Private Storage bucket `ourspace-photos` (`public = false`)
  - Deployed `storage-broker` Edge Function verifying Firebase ID tokens via Google JWKS and checking Firestore couple membership.
- **Web (`ourspace-html`)**: Live at `https://anjuharsh.vercel.app`.
- **Android (`ourspace-android`)**: `ourspace-android/app/build/outputs/apk/debug/app-debug.apk`.

## 2. MilesWeb Decision
- MilesWeb PostgreSQL migration is **cancelled**.
- No PostgreSQL database was created, and no production data or client endpoints were altered.

## 3. Data Preservation & Security Status
- All existing paired accounts, photos, voice notes, chat messages, diary entries, and letters remain 100% intact.
- No service-role keys or admin credentials are exposed in Android or Web.
