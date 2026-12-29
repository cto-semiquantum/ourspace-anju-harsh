# MilesWeb Hosting Audit — OUR SPACE 2.0

**Date:** 2026-12-29  
**Status:** Blocked on MilesWeb Account & Environment Details

## 1. Local Codebase Status
- **Existing Production Backend**:
  - Firebase (`anju-harsh-ourspace-2026-7efdd`): Auth + Cloud Firestore + `firestore.rules` (operational)
  - Supabase (`wxbifoqmyxoeunjxcnwb`): Private bucket `ourspace-photos` + `storage-broker` Edge Function (operational)
  - Web (`ourspace-html`): Live at `https://anjuharsh.vercel.app`
  - Android (`ourspace-android`): Built at `ourspace-android/app/build/outputs/apk/debug/app-debug.apk`
- **Legacy Node/Express Backup**: `ourspace-server/` (Express + Mongoose + Socket.IO, preserved locally).

## 2. MilesWeb Compatibility & Required Verification
Before deploying a Node.js + PostgreSQL + WebSocket backend to MilesWeb, the following must be confirmed from your MilesWeb account:
1. **Hosting Type**: Shared Hosting (cPanel) vs. Managed Cloud / VPS.
   - *Note*: Standard Shared Hosting typically does **not** support persistent WebSocket servers or custom background workers, and may restrict Node.js to Phusion Passenger.
2. **Node.js & npm**: Supported Node.js version (e.g. Node 18/20 LTS) and whether **Setup Node.js App** (cPanel) or **SSH** is enabled.
3. **Database**: Whether **PostgreSQL** is available on your plan (or if an external PostgreSQL such as Neon/Supabase Postgres is needed).
4. **Domain / Subdomain & SSL**: Target API domain (e.g., `api.yourdomain.com`) with Let's Encrypt / AutoSSL.
5. **Storage & Upload Limits**: Disk quota and PHP/Passenger/Nginx body-size limits for photo & voice note uploads.

## 3. Blockers Identified
- No MilesWeb SSH host, cPanel credentials, domain/subdomain, or PostgreSQL connection details are present in this workspace.
- Per deployment rules, no hosting features are assumed and no unverified deployment is claimed.
