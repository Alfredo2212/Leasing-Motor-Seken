# PHASE 18.1 — Checklist Wipe Manual Debet + EOD 1b

Sources: CORE §0 no.42h,43a; Cabang §13.11; §13.12 (Gate A histori)  
Prasyarat: 13.11  
Out of scope: bump `app.version`

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | Menu/API/UI Manual Debet tidak tersedia | [x] | hapus Controller/Service/Page/route/hub/AppShell |
| 2 | Histori `MANUAL_DEBET` tetap dilabel di laporan | [x] | Nominatif + export + `SUMBER_MANUAL_DEBET` |
| 3 | Closeout alami EOD 1b hidup | [x] | `EodCloseoutService` + pipeline `EodService` |
| 4 | Backfill tag `kode_cabang` histori MD (Gate A) | [x] | V140 → `001` |
| 5 | Grant menu `MANUAL_DEBET_ANGSURAN` dicabut | [x] | V140 `DELETE FROM user_menus` |
| 6 | Tidak bump version hanya karena wipe | [x] | tidak ubah `VERSION` / app.version |

**Korelasi aman (audit):** engine `AutoDebetService` / EOD / Pelunasan / label laporan **tidak** bergantung pada `ManualDebetService`.

**Ditandatangani oleh smoke:** `scripts/smoke-18.1.sh`  
**Cek balik MD:** CORE §0 no.42h–43a; Cabang §13.12  
**Tanggal:** 2026-11-21
