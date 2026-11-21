# PHASE 19.x — Alignment playbook ↔ blueprint ↔ artefak

Tanggal: 2026-11-21

## Mapping

| Phase | Playbook DoD | EDGE spek | Artefak | Smoke |
| --- | --- | --- | --- | --- |
| 19.1 | Catatan lab Fase 1+2 | §6.1–§6.4 | `docs/lab-edge/01-lab-2pc-checklist.md` | smoke-19.1 |
| 19.2 | Arah URL Edge aman; Core tidak publik | §6.5–§6.7 · §0.1 | `docs/lab-edge/02-vps-cloudflare-arah.md` | smoke-19.2 |
| 19.3 | Runbook VPN singkat | §6.6 | `docs/lab-edge/03-vpn-mikrotik-arah.md` | smoke-19.3 |

## Keputusan manusia (Stop & tanya 19.2)

| Topik | Putusan |
| --- | --- |
| Vendor | Open; rekomendasi DigitalOcean nanti |
| Lab sekarang | 2 PC: PC-B = Edge (“VPS”); PC-A = HQ + CORE buyer |
| Domain/port | Open §6.7; default monorepo 8090/5174 disebut sebagai acuan |
| VPN | MikroTik arah setting jaringan (bukan klik WinBox) |

## Cek balik MD

- [x] EDGE §6.3–§6.4 (19.1)
- [x] EDGE §6.5 · §0.1 (19.2)
- [x] EDGE §6.6 (19.3)
- [x] Matriks playbook §20.1 baris §6 Lab = `[x] docs…`
- [x] Tidak mengubah model sync app / Flyway / VERSION

## Sisa open (bukan blocker phase)

EDGE §6.7: vendor VPS pasti, domain CF, port final, runbook klik MikroTik detail, SPA deploy lock.
