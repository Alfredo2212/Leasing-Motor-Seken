# Backup & restore database (PostgreSQL)

Stack lokal: Docker Compose → container `motokredit-db` (Postgres 16), DB `motokredit`, port host **8888**.

Kredensial default ada di `.env` / `.env.example` (jangan commit `.env` jika password diganti).

---

## 1. Backup di mesin A (sekarang)

Pastikan container DB jalan:

```powershell
cd C:\Users\MSI\Desktop\Alfredo\Leasing-Motor-Seken
docker compose ps
```

Buat folder + dump (schema + data, dengan `DROP` aman saat restore):

```powershell
New-Item -ItemType Directory -Force -Path backups | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$out = "backups/motokredit-$stamp.sql"
docker exec motokredit-db pg_dump -U motokredit -d motokredit --clean --if-exists --no-owner --no-acl | Out-File -FilePath $out -Encoding utf8
Write-Host "OK: $out"
```

Alternatif (file di dalam container lalu copy):

```powershell
docker exec motokredit-db pg_dump -U motokredit -d motokredit --clean --if-exists --no-owner --no-acl -f /tmp/motokredit.dump.sql
docker cp motokredit-db:/tmp/motokredit.dump.sql ./backups/motokredit.dump.sql
```

Isi folder `backups/`:

- `*.sql` — dump data untuk pindah mesin / rewrite DB
- Jangan taruh password di nama file

### Push ke GitHub

```powershell
git add LAPORAN-ANGSURAN-SPEC.md DATABASE-BACKUP-RESTORE.md backups/*.sql
git status
git commit -m "docs: spek laporan angsuran + backup SQL lokal"
git push
```

**Peringatan:** dump berisi data bisnis (nasabah, kontrak, hash password user, dll.).  
Repo **private** sangat disarankan. Kalau repo public, jangan commit dump — kirim via drive/USB terenkripsi.

Ukuran besar (>100MB) bisa ditolak GitHub; pakai Git LFS atau simpan dump di luar git.

---

## 2. Pull di mesin B (tempat lain)

```powershell
git clone <url-repo>
# atau
git pull

cd Leasing-Motor-Seken
copy .env.example .env
# sesuaikan path upload di .env jika perlu
```

---

## 3. Rewrite / restore database di mesin B

### 3a. Nyalakan Postgres kosong

```powershell
docker compose up -d db
docker compose ps
```

Tunggu healthy (`pg_isready`).

### 3b. Restore dump (mengganti isi DB)

Pilih salah satu cara.

**Cara A — pipe dari host (PowerShell):**

```powershell
Get-Content -Raw .\backups\motokredit-YYYYMMDD-HHMMSS.sql | docker exec -i motokredit-db psql -U motokredit -d motokredit
```

**Cara B — copy ke container:**

```powershell
docker cp .\backups\motokredit-YYYYMMDD-HHMMSS.sql motokredit-db:/tmp/restore.sql
docker exec -i motokredit-db psql -U motokredit -d motokredit -f /tmp/restore.sql
```

Dump memakai `--clean --if-exists`, jadi object lama di-drop lalu dibuat ulang + data diisi.

### 3c. Kalau restore kotor / mau reset volume total

Hapus volume Docker lalu recreate DB kosong, baru restore:

```powershell
docker compose down
docker volume rm leasing-motor-seken_motokredit_pgdata
# nama volume bisa beda — cek: docker volume ls | findstr motokredit
docker compose up -d db
# tunggu healthy, lalu restore lagi (cara A/B)
```

Nama volume biasanya `<folder-project>_motokredit_pgdata`.

### 3d. Flyway / backend setelah restore

- Dump sudah berisi schema + data **termasuk** tabel `flyway_schema_history`.
- Setelah restore sukses, jalankan backend seperti biasa.
- **Jangan** drop DB lalu biarkan Flyway migrate dari nol kalau tujuan Anda adalah **menyalin data** dari mesin A — itu akan DB kosong/seed default, bukan data backup.
- Flyway migrate dari nol hanya kalau Anda **sengaja** mulai fresh tanpa data dump.

---

## 4. Checklist pindah mesin

1. [ ] Dump SQL di `backups/` (mesin A)
2. [ ] Commit + push spek MD + dump (repo private)
3. [ ] Pull di mesin B
4. [ ] `.env` dari `.env.example`
5. [ ] `docker compose up -d db`
6. [ ] Restore SQL
7. [ ] Backend + frontend jalan; login admin / data kredit terlihat
8. [ ] Folder upload (`data/uploads/...`) **tidak** ikut dump SQL — copy manual jika perlu foto nasabah/agunan/avatar

---

## 5. Perintah sekali jalan (ringkas)

**Backup:**

```powershell
docker exec motokredit-db pg_dump -U motokredit -d motokredit --clean --if-exists --no-owner --no-acl -f /tmp/m.sql
docker cp motokredit-db:/tmp/m.sql ./backups/motokredit.dump.sql
```

**Restore:**

```powershell
docker cp ./backups/motokredit.dump.sql motokredit-db:/tmp/m.sql
docker exec -i motokredit-db psql -U motokredit -d motokredit -f /tmp/m.sql
```
