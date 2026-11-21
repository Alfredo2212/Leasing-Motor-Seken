# Section 17 — Alignment HQ vs blueprint + playbook

**Cek balik:** `BLUEPRINT-HQ-XENTRIX.md` v0.3 · Playbook Section 17 · matriks §20.4

| Spek HQ | Phase | Implementasi | Align? |
| --- | --- | --- | --- |
| §0–§1 skeleton + perusahaan + auth terpisah | 17.1 | `hq/` Spring+React; DB `xentrix_hq`; `hq_users`/`hq_companies`; cookie `XENTRIX_HQ_SESSION` | Ya |
| §2–§4 lisensi kind/seat, 1 jam, riwayat, export | 17.2 | `HqLicenseSigner` v2; BRANCH seat merah/hijau; CSV export; tanpa blacklist | Ya |
| §5 skema arah | 17.1–17.2 | tabel sesuai §5 (+ package di 17.3) | Ya |
| §6 package Delta/Full dari arsip | 17.3 | katalog archive/staging; wajib perusahaan; skip `.env`; instruksi Full/init | Ya |
| §7 verifier CORE | 17.2 prasyarat | CORE `LicenseTokenVerifier` + redeem BRANCH sudah ada | Ya |
| §8 opens | — | Token prefix string exact = parking lot; rekom = raw `payload.sig` + kind di claim | Tercatat |

**Smoke:** `smoke-17.1.sh` · `smoke-17.2.sh` · `smoke-17.3.sh` — PASS  
**Tanggal:** 2026-11-21
