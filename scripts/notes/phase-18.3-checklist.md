# PHASE 18.3 — Checklist Bantuan + factory wipe cabang/RAK

Sources: Cabang §9.10; Persediaan §9 no.7  
Prasyarat: fitur terkait sudah hidup  
Out of scope: bump version

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Update bantuan penomoran / RAK / kehadiran / lisensi / persediaan | [x] | catalog + index |
| 2 | Factory wipe tidak hapus master_cabang / COA RAK | [x] | `PRESERVE_CABANG_RAK_TABLES` + assert |
| 3 | Guide muncul di katalog | [x] | smoke-18.3 |
| 4 | Wipe aman di unit test | [x] | `FactoryWipeServiceTest` |

**Ditandatangani oleh smoke:** `scripts/smoke-18.3.sh`  
**Cek balik MD:** Cabang §9.10  
**Tanggal:** 2026-11-21
