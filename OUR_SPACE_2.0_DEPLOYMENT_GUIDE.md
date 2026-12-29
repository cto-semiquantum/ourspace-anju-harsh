# OUR SPACE 2.0 — Deployment Guide

## 1. Firebase (`anju-harsh-ourspace-2026-7efdd`)
- **Plan**: Spark (Free, no billing).
- **Deploy Firestore Rules**:
  ```powershell
  cd ourspace-firebase
  firebase deploy --only firestore:rules --project anju-harsh-ourspace-2026-7efdd
  ```

## 2. Supabase (`wxbifoqmyxoeunjxcnwb`)
- **Plan**: Free (1 GB storage, 5 GB/month egress, no billing).
- **Private Bucket**: `ourspace-photos` (`public = false`).
- **Deploy `storage-broker` Edge Function**:
  ```powershell
  cd ourspace-supabase
  npx supabase secrets set FIREBASE_PROJECT_ID=anju-harsh-ourspace-2026-7efdd
  npx supabase functions deploy storage-broker --no-verify-jwt
  ```

## 3. Android (`ourspace-android`)
- Ensure `ourspace-android/app/google-services.json` and `ourspace-android/local.properties` (`ourspace.supabaseBrokerUrl=...`) are present.
- Build APK:
  ```powershell
  cd ourspace-android
  .\gradlew.bat assembleDebug
  ```
- Output: `ourspace-android/app/build/outputs/apk/debug/app-debug.apk`

## 4. Web Panel (`ourspace-html`)
- Deploy to Vercel (`https://anjuharsh.vercel.app`):
  ```powershell
  cd ourspace-html
  npx vercel --prod --yes
  ```
