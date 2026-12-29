# OUR SPACE 2.0 — Security Audit

**Date:** 2026-12-29  

## 1. Authentication & Pairing
- **Firebase Auth**: Email/Password authentication (`harsh@love.com`, `anju@love.com`). No service-account keys or admin credentials are bundled in Android or Web.
- **Couple Isolation**: All `photos`, `messages`, `questions`, `letters`, `diary`, and `together` documents live under `couples/{coupleId}` and require `isCouplePaired(coupleId)` (`memberUids.size() == 2 && request.auth.uid in memberUids`).

## 2. Server-Side Enforcement
- **Scheduled / Unlock-on-Date Letters**: `firestore.rules` enforces `request.time.toMillis() >= resource.data.unlockAt` for non-author reads.
- **Private Diary Entries**: `firestore.rules` enforces `resource.data.isPrivate != true || resource.data.authorUid == request.auth.uid`.
- **Supabase Storage (`storage-broker`)**:
  - Verifies Firebase ID tokens via Google JWKS (`issuer`, `audience`, signature, expiry).
  - Verifies 2-member couple membership in Firestore before issuing signed upload/download URLs or deleting objects.
  - `SUPABASE_SERVICE_ROLE_KEY` is stored exclusively in Supabase Edge Function secrets.
