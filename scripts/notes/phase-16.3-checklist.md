# PHASE 16.3 — Checklist Smoke E2E EDGE × Cabang

Sources: EDGE §0.0 F; Cabang §11; §19.10; §19.12; EDGE §2.14; §4.6  
Out of scope: HQ

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Push user + kehadiran + denah + pool Collector ke Edge | [x] | `EdgeSyncWorker` enqueue + `EdgePush*Service`; smoke-16.3 [1] |
| 2 | Absen lintas kantor → laporan Kehadiran filter cabang (titik absen) | [x] | 16.1 match any-office + smoke-15.13 §19.10 |
| 3 | Collector Edge company-wide → Laporan Collector CORE terfilter kontrak | [x] | smoke-15.13 §19.12; pool tanpa `laporanScope` |
| 4 | Otorisasi Web Edge tetap jalan | [x] | `edge/.../OtorisasiController` + Core push pending |
| 5 | Master Kehadiran multi-titik + skip cabang nonaktif | [x] | smoke-16.1 |
| 6 | Denah Origin = nearest Kehadiran | [x] | smoke-16.2 |

**Ditandatangani oleh smoke:** `scripts/smoke-16.3.sh` (PASS = checklist ini valid).  
**Tanggal:** 2026-11-21
