# MilesWeb Phase 2 Deployment Report

**Date:** 2026-12-29  
**Server:** `zenith.herosite.pro` (`103.191.209.82`)

## 1. Verified Environment
- **OS**: Ubuntu Linux (`6.8.0-147-generic x86_64`)
- **Node.js 22 & npm**: `/var/www/1c28511f-6c4b-417b-a8ea-a049f2add652/.local/node22/bin/`
- **PostgreSQL**: Running locally (`/var/run/postgresql:5432 - accepting connections`)
- **Process Manager**: Local `.pm2` present in home directory.
- **Existing Production**: Firebase + Supabase + Vercel (`https://anjuharsh.vercel.app`) remain untouched and operational.

## 2. Pending Inputs to Complete Live Cutover
1. **Target Subdomain (`[API_SUBDOMAIN]`)**: Not yet specified (e.g., `ourspace.technoskillindia.com`).
2. **PostgreSQL Credentials**: Database name, username, and password for `DATABASE_URL`.
