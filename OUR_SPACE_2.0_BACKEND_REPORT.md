# OUR SPACE 2.0 — Backend Report

**Date:** 2026-12-29  

- **Firebase (`anju-harsh-ourspace-2026-7efdd`)**: Auth + Cloud Firestore + `firestore.rules` (deployed).
- **Supabase (`wxbifoqmyxoeunjxcnwb`)**: Private `ourspace-photos` bucket + `storage-broker` Edge Function (deployed).
- **Security**: No service-role keys or admin credentials in Android or Web. All couple collections require `isCouplePaired(coupleId)`.
