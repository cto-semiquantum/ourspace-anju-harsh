# OUR SPACE 2.0 — Feature Status Report

**Date:** 2026-12-29  

## Completed
- **Home Dashboard**: ANJU × HARSH header, Birthday Countdowns (3 Nov & 28 Nov), Editable Love Note, Quick Shortcuts, Recent Chat, Daily Question, Memories count.
- **Gallery 2.0**: Cute & Private sections, Favourites, Timeline, Caption Search, Pinch-to-Zoom viewer, Delete Confirmation, Photo Comments, Upload Progress, Web Download All (ZIP).
- **Chat 2.0**: Real-time messaging, Replies, Emoji Reactions, Sender Delete, Voice Notes (record & play).
- **Ask 2.0**: Categories (`Romantic`, `Funny`, `Deep`, `Memories`, `Future`), custom questions, both partners' answers.
- **Letters 2.0 & Diary 2.0**: Server-side `unlockAt` & `isPrivate` enforcement in `firestore.rules`.
- **Together & Backend Modules**: Shared Goals, Virtual Pet, Miss You/Hug Pings, Mood Sync, Our Songs, Love Calendar, Time Capsules (all wired in `FirebaseRepository.kt` + `OurSpaceViewModel.kt` + `firestore.rules`).
- **Auto-Update**: `UpdateManager.kt`, `FileProvider`, `app_config/android_release` rule, GitHub Actions workflow.

## Blocked / Hardware-Dependent
- **Two-Device Physical Verification**: Requires installing `app-debug.apk` on two physical Android phones.
