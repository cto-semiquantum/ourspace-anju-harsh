# OUR SPACE 2.0 — Codebase & Architecture Audit

**Date:** 2026-12-29  
**Project:** ANJU × HARSH ♡ (`ourspace-android`, `ourspace-html`, `ourspace-firebase`, `ourspace-supabase`)

## 1. Existing Architecture
- **Android (`ourspace-android`)**: Kotlin + Jetpack Compose + Material 3 + MVVM (`OurSpaceViewModel`, `FirebaseRepository`), Coil for image loading, OkHttp for `storage-broker` signed URLs, `MediaRecorder`/`MediaPlayer` for voice notes, `OurSpaceWidgetProvider` for home-screen widget.
- **Web (`ourspace-html`)**: Single-file HTML/JS/CSS app using Firebase v10 Modular SDK CDN + JSZip, deployed to `https://anjuharsh.vercel.app`.
- **Firebase (`anju-harsh-ourspace-2026-7efdd`)**: Email/Password Auth (`harsh@love.com`, `anju@love.com`) + Cloud Firestore + `firestore.rules`.
- **Supabase (`wxbifoqmyxoeunjxcnwb`)**: Private bucket `ourspace-photos` + `storage-broker` Edge Function verifying Firebase ID tokens via Google JWKS and checking 2-member couple membership in Firestore.

## 2. Gaps Identified for OUR SPACE 2.0
1. **Home Dashboard**: Missing dedicated Home tab with relationship duration, live date, recent chat/memory previews, and quick actions.
2. **Chat 2.0**: Missing message replies, emoji reactions, message edit/delete, read receipts, and recording duration.
3. **Gallery 2.0**: Missing photo search, pinch-to-zoom in full-screen viewer, and delete confirmation dialog.
4. **Ask 2.0**: Missing question categories (`Romantic`, `Funny`, `Deep`, `Memories`, `Future`) and answer-reveal-after-both-respond mode.
5. **Letters 2.0**: Missing `unlockAt` server-side enforcement in `firestore.rules` and read-status tracking.
6. **Diary 2.0**: Missing `isPrivate` server-side enforcement in `firestore.rules`, mood selector, edit/delete, and search.
7. **Together**: Missing interactive Couple Quiz / Would You Rather / Shared Goals / Random Memory Generator.

## 3. Prioritized Implementation Plan
1. **Phase 1**: Git checkpoint + `OUR_SPACE_2.0_AUDIT.md`.
2. **Phase 2**: Update & deploy `ourspace-firebase/firestore.rules` (server-side `unlockAt` for Letters, `isPrivate` for Diary, message edit/delete/reactions, `together` collection).
3. **Phase 3**: Upgrade `ourspace-android` (`Models.kt`, `FirebaseRepository.kt`, `OurSpaceViewModel.kt`, `HomeScreen.kt`, `GalleryScreen.kt`, `PhotoViewerScreen.kt`, `MainActivity.kt`) and build `app-debug.apk`.
4. **Phase 4**: Upgrade `ourspace-html/index.html` and deploy to `https://anjuharsh.vercel.app`.
5. **Phase 5**: Produce `OUR_SPACE_2.0_IMPLEMENTATION_REPORT.md`, `OUR_SPACE_2.0_SECURITY_AUDIT.md`, and `OUR_SPACE_2.0_TEST_REPORT.md`.
