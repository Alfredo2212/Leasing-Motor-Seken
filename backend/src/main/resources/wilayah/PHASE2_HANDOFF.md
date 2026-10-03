# Phase 2 complete — national wilayah in Postgres

## What landed

| Artifact | Role |
|----------|------|
| `backend/src/main/java/db/migration/V70__WilayahNationalMaster.java` | Flyway: null debitur FKs → wipe `wilayah` → load `wilayah_master.csv.gz` from classpath → verify |
| `scripts/import-wilayah.sh` | Offline re-run / PC baru via `psql` `\copy` (idempotent reload) |
| `backend/src/main/resources/wilayah/wilayah_master.csv.gz` | Phase 1 load artifact (unchanged) |

Schema tweak: **none** — `wilayah.kode VARCHAR(16)` fits max dotted len 13.

## Commands (PC baru)

```bash
docker compose up -d

# Pastikan artifact ada (offline jika raw sudah ada)
python3 scripts/wilayah/transform_wilayah.py   # optional jika .gz sudah ada

# Opsi A — otomatis saat backend start (Flyway V70, sekali per DB)
cd backend && mvn -DskipTests spring-boot:run

# Opsi B — reload manual / re-seed tanpa bump Flyway (aman diulang)
./scripts/import-wilayah.sh
```

Env untuk skrip: `PGHOST` `PGPORT` `PGUSER` `PGPASSWORD` `PGDATABASE` `WILAYAH_GZ`.

## Re-run caveats

- Flyway **V70 runs once** per DB. Setelah sukses, re-load pakai `./scripts/import-wilayah.sh`.
- Kedua path **null-kan** `ktp_*_id` / `dom_*_id` + kode pos terkait (baris debitur tetap).
- Jangan `TRUNCATE wilayah CASCADE` (bisa menyapu debitur).

## Verification (executed 2026-10-03)

```text
level 1 = 38
level 2 = 514
level 3 = 7285
level 4 = 83762
total   = 91599
orphans = 0
dup kode = 0
kelurahan with kode_pos = 83762
old undotted 3171 = gone
spot 31.71.01.1001 Gambir kode_pos=10110
GET /api/wilayah?level=1 → 38 provinces
flyway_schema_history version 70 success=true
app_meta schema_wilayah_national=2.1.3-national
```

## Handoff → Phase 3

- FE cascade (`NasabahPage` / `listWilayah`) should work nationally without code changes; smoke KTP+Domisili + kode pos autofill.
- Old smoke `scripts/smoke-2.1.3.sh` still assumes sample chain names/codes in places — update expectations to dotted national codes if assertions break.
- Docs/overview “master wilayah penuh = menyusul” → **done** (Phase 4: `OVERVIEW-MVP-STATUS.md`, root `README.md`, blueprint Step 2 alamat).
- No API contract change expected.
