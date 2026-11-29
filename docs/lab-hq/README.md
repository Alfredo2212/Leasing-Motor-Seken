# Lab Xentrix HQ — indeks

Sumber domain: `BLUEPRINT-HQ-XENTRIX.md`.  
Playbook: **PHASE 17.1–17.3**.  
HQ **bukan** aplikasi buyer. Auth, DB, dan private key **terpisah** dari CORE.

| Dokumen | Isi |
| --- | --- |
| [01-persiapan-hq.md](./01-persiapan-hq.md) | Step awal–akhir: DB → boot → login → perusahaan → lisensi → Full zip → tes di CORE |

**Port lab (jangan bentrok CORE/EDGE):**

| Layanan | Port |
| --- | --- |
| CORE API / UI | `8080` / `5173` |
| EDGE API / UI | `8090` / `5174` |
| **HQ API / UI** | **`8091` / `5175`** |
| Postgres (cluster lab) | `8888` |

Skrip persiapan mesin: `scripts/prepare-hq-lab.sh`.
