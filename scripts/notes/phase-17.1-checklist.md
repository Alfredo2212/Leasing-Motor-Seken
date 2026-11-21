# PHASE 17.1 — Checklist HQ scaffold + auth + perusahaan

Sources: HQ §0–§1; §5; §8  
Out of scope: generate token (17.2), package zip (17.3)

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Folder monorepo `hq/` Spring + React | [x] | `hq/backend`, `hq/frontend` |
| 2 | Auth terpisah total dari CORE (`XENTRIX_HQ_SESSION`) | [x] | `application.yml` + `HqAuthService` |
| 3 | DB sendiri `xentrix_hq` + Flyway V1–V3 | [x] | migrasi `hq_users`, `hq_companies` |
| 4 | Seed login `admin` / `Admin@123` | [x] | `HqAdminSeed` |
| 5 | CRUD master perusahaan (nama + notes) | [x] | API `/api/companies` + UI |
| 6 | Soft-nonaktif (bukan hard-delete) | [x] | `DELETE` → `aktif=false` |

**Ditandatangani oleh smoke:** `scripts/smoke-17.1.sh`  
**Cek balik MD:** HQ §0–§1  
**Tanggal:** 2026-11-21
