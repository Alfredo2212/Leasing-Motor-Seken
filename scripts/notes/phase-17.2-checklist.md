# PHASE 17.2 — Checklist issue lisensi + audit

Sources: HQ §2–§4; §7; tools/license/issue-license.py  
Prasyarat: 17.1; CORE verifier kind  
Out of scope: package zip (17.3)

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Claim kind/mid/nbf/exp/nonce + seat BRANCH | [x] | `HqLicenseSigner` |
| 2 | CORE/EDGE longgar; BRANCH ketat + dropdown merah/hijau | [x] | `HqBranchSeatRules` + UI chips |
| 3 | Jendela 1 jam; regenerate = baris baru | [x] | `plusHours(1)` + insert always |
| 4 | Private key hanya mesin HQ | [x] | `HQ_LICENSE_PRIVATE_KEY` / `tools/license/private.pem` |
| 5 | Riwayat + export CSV filter | [x] | `/api/licenses` + `/export` |
| 6 | Tidak ada blacklist MVP | [x] | smoke-17.2 [5] |
| 7 | Token format (rekom) | [x] | raw v2 `payload.sig`; kind di JSON; tanpa prefix string di tubuh token (parking lot HQ §8) |

**Ditandatangani oleh smoke:** `scripts/smoke-17.2.sh`  
**Cek balik MD:** HQ §2–§4; §7; Cabang §0  
**Tanggal:** 2026-11-21
