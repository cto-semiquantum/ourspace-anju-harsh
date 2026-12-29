# OUR SPACE — MilesWeb PostgreSQL Setup Report

**Date:** 2026-12-29  
**Server:** `zenith.herosite.pro`  
**Status:** Requires MilesWeb Control-Panel Access

## 1. Permission Check Results
- **SSH User**: `uid=2254(technosk3)`
- **Privilege Escalation (`sudo`)**: `Command unavailable in website container`
- **Local PostgreSQL (`5432`)**: Running, but requires panel-created database credentials (`fe_sendauth: no password supplied`).

## 2. Manual Steps in MilesWeb Control Panel
1. Log in to your **MilesWeb Control Panel** (hPanel / cPanel).
2. Open **PostgreSQL Databases** (or **Databases**).
3. Create database: `ourspace`.
4. Create a dedicated user (e.g., `ourspace_app`) with a strong password.
5. Grant **ALL PRIVILEGES** on `ourspace` to `ourspace_app`.
6. Store the connection string in `ourspace-server/.env` (never commit to Git):
   ```env
   DATABASE_URL="postgresql://ourspace_app:<PASSWORD>@127.0.0.1:5432/ourspace?schema=public"
   ```
