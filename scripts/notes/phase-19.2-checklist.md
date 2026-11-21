# PHASE 19.2 — Checklist VPS + Cloudflare arah (dokumen)

Sources: EDGE §6.5–§6.7  
Prasyarat: 19.1  
Out of scope: lock vendor/domain/port; coding app; bump version  
Stop & tanya (dijawab 2026-11-21): vendor open (rekom DO); lab 2 PC dulu; domain open

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Arah Edge-only + CF front door | [x] | `docs/lab-edge/02-vps-cloudflare-arah.md` |
| 2 | CORE tidak expose port publik | [x] | §1 + checklist lab |
| 3 | Topologi lab 2 PC (PC-B Edge / PC-A CORE+HQ) | [x] | §2 dokumen |
| 4 | Vendor/domain/port tetap open §6.7 | [x] | §5 + smoke |
| 5 | Rekomendasi DO disebut tanpa lock | [x] | §1 / §3 |

**Ditandatangani oleh smoke:** `scripts/smoke-19.2.sh`  
**Cek balik MD:** EDGE §6.5; §0.1  
**Tanggal:** 2026-11-21
