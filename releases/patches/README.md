# Patch pembaruan Xentrix (berurutan)

Update rutin memakai **`Xentrix-update.bat`**, bukan `Xentrix-init.bat`.

**Full / init:** arsip HQ = `archive/Xentrix-full-{ver}.zip` (isi dengan root folder `Xentrix/`). Unduhan lewat HQ selalu **`Xentrix.zip`** → buyer extract ke `C:\` (OK to all). Update rutin tetap Delta di bawah.

Patch di folder ini = **satu langkah** (`from` → `to`). Tiap naik versi **wajib** buat patch baru **dan simpan arsip** patch lama.

- Buyer stuck di `1.0.4` yang mau ke `1.0.6` → kirim rantai zip **`1.0.5` lalu `1.0.6`** (jalankan update berurutan).
- Alternatif loncat tanpa rantai = **paket penuh** + `Xentrix-init.bat`.

Notes untuk Cursor / checklist bump: **`NOTES-FOR-CURSOR.md`**.

## Struktur zip yang dikirim ke buyer

```text
updates/1.0.6/                 ← extract ke C:\Xentrix\updates\1.0.6\
  manifest.json
  payload/                     ← artefak yang sudah dibangun, bukan sumber
    app/backend/app.jar          ← kelas aplikasi (jar tipis)
    app/backend/lib/             ← hanya Delta pertama jar tipis, atau saat dependency berubah
    app/backend/Dockerfile       ← ikut Delta yang sama dengan lib/
    app/web/dist/...
    images/*.tar               ← hanya jika runtime (torch, nginx, postgres) berubah
  Xentrix-update.bat           ← cadangan (jika belum ada di C:\Xentrix)
  scripts/
    Update-Server.ps1
```

Atau extract folder patch di mana saja, lalu double-click `Xentrix-update.bat` di dalamnya (target install: folder bat / induk / `C:\Xentrix`).

## manifest.json

```json
{
  "from": ["1.0.5"],
  "to": "1.0.6",
  "notes": "Perbaikan …"
}
```

- `from`: versi yang **wajib** terpasang sekarang (biasanya satu nilai).
- `to`: versi setelah sukses.
- Samakan string dengan isi `VERSION` di PC buyer (`1.0.5`, bukan `v1.0.5`).

## Yang tidak boleh masuk payload

- `.env`
- `installers/`
- volume Docker / data upload

Skrip update **menolak** menimpa `.env` dan `installers\` meski ada di payload.

## Alur buyer

1. Extract patch ke `C:\Xentrix\updates\<to>\` (disarankan).
2. Double-click **`C:\Xentrix\Xentrix-update.bat`** (atau bat di dalam folder patch).
3. Tunggu rebuild Docker.
4. Jika sukses: folder patch di `updates\<to>\` **dihapus otomatis**. Jika gagal: folder tetap ada.

## Membuat patch (manual / HQ)

1. Salin `_template/` → `staging/1.0.6/` (atau nama `to`).
2. Edit `manifest.json` (`from` / `to`).
3. Jalankan `./scripts/package-prod.sh` di mesin penyiapan. Masukkan ke `payload/` path yang sama seperti di `C:\Xentrix\`: `app/backend/app.jar` dan isi `app/web/dist/`. Jangan masukkan sumber Java atau `frontend/src`. PC yang masih memakai jar gemuk wajib menerima `app/backend/lib/` dan `app/backend/Dockerfile` sekali; Delta berikutnya tidak mengulang `lib/`. Sertakan `images/*.tar` hanya bila image runtime berubah.
4. Sertakan `Xentrix-update.bat` + `scripts/Update-Server.ps1` dari kerangka `Xentrix/` di repo (sudah ada di `_template/`).
5. Zip **isi** folder (hindari `__MACOSX` / `.DS_Store` di Mac).
6. Simpan zip ke arsip HQ (jangan buang patch versi sebelumnya).

Contoh zip di macOS:

```bash
cd staging/1.0.6
zip -r ../../archive/Xentrix-update-1.0.6.zip . -x "*.DS_Store" -x "**/.DS_Store" -x "__MACOSX/*"
```

## Rantai untuk buyer stuck

| Buyer sekarang | Target | Kirim |
| --- | --- | --- |
| 1.0.5 | 1.0.6 | `Xentrix-update-1.0.6.zip` |
| 1.0.4 | 1.0.6 | `…-1.0.5.zip` lalu `…-1.0.6.zip` (berurutan) |
