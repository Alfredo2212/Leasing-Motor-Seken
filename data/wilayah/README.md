# Master Wilayah Nasional (Option A — offline)

Offline Indonesian administrative hierarchy (4 levels) for MotoKredit Proses Pinjam → Nasabah address dropdowns (KTP + Domisili). **Runtime UI/API never calls wilayah.id or any external API** — data lives in local Postgres `wilayah` after import.

## Sources (downloaded once during transform)

| Artifact | Upstream | File | Purpose |
|----------|----------|------|---------|
| Hierarchy | [cahyadsn/wilayah](https://github.com/cahyadsn/wilayah) `db/wilayah.sql` | MIT | Provinsi → Kab/Kota → Kecamatan → Kel/Desa (Kemendagri dotted codes) |
| Postal codes | [cahyadsn/wilayah_kodepos](https://github.com/cahyadsn/wilayah_kodepos) `db/wilayah_kodepos.sql` | MIT | `kode` → `kodepos` for level-4 rows |

Aligned with **Kepmendagri No. 300.2.2-2430 / 300.2.2-2138 Tahun 2025** (same lineage as wilayah.id dumps; we vendor offline).

**Attribution:** © cahya dsn — MIT License. Official administrative codes originate from Kemendagri; this repo redistributes a derived CSV for offline app seeding only.

Raw MySQL dumps are **not** committed (large + regenerable). They live under `data/wilayah/raw/` (gitignored).

## Derived artifact (commit-ready)

| Path | Description |
|------|-------------|
| `backend/src/main/resources/wilayah/wilayah_master.csv.gz` | Loadable master (~742 KB gzip) |
| `backend/src/main/resources/wilayah/validation_report.txt` | Last offline validation |

CSV columns (header included):

```text
kode,nama,level,parent_kode,kode_pos,aktif
```

- `kode` — dotted Kemendagri-style (`31`, `31.71`, `31.71.01`, `31.71.01.1001`)
- `level` — `1`..`4`
- `parent_kode` — empty for level 1; otherwise parent dotted kode
- `kode_pos` — only on level 4 (empty string if missing; current dump has full coverage)
- `aktif` — always `true`

Uncompressed `wilayah_master.csv` is produced locally by the transform but gitignored (regenerate from `.gz` or re-run transform).

## Regenerate (offline after first download)

```bash
# 1) Download raw dumps once (needs network)
bash scripts/wilayah/download_sources.sh

# 2) Transform + validate (offline)
python3 scripts/wilayah/transform_wilayah.py
```

Optional overrides:

```bash
python3 scripts/wilayah/transform_wilayah.py \
  --raw-dir data/wilayah/raw \
  --out-dir backend/src/main/resources/wilayah
```

## Validation snapshot (Phase 1)

```text
level_1_provinsi=38
level_2_kab_kota=514
level_3_kecamatan=7285
level_4_kel_desa=83762
total=91599

orphan_count=0
unique_kode_ok=True
level4_with_kode_pos=83762
level4_without_kode_pos=0

spot: 31.71.01.1001 Gambir kode_pos=10110
spot: 32 Jawa Barat → 32.01 Kab. Bogor → …
RESULT=PASS
```

## How Phase 2 should load into Postgres

**Do not** call external APIs. Prefer Flyway next free version (**V70** as of this note; confirm latest under `backend/src/main/resources/db/migration/`).

Recommended steps for Phase 2:

1. Null debitur wilayah FKs + kode pos that reference old undotted sample ids (preserve debitur rows).
2. Delete/truncate old sample `wilayah` rows (or wipe table).
3. Load `wilayah_master.csv.gz` in parent-first order (levels 1→4), resolving `parent_id` via `parent_kode` → `wilayah.kode`.
4. Widen `wilayah.kode` if needed (current `varchar(16)` is enough for 13-char dotted codes; confirm before load).
5. Mark `app_meta` that national master is loaded.
6. Smoke: `GET /api/wilayah?level=1` returns 38; cascade DKI→Gambir; FE autofill kode pos `10110`.

Example load sketch (Phase 2 implements for real — **do not run against prod yet**):

```bash
# decompress next to migration helper or COPY FROM PROGRAM
gunzip -c backend/src/main/resources/wilayah/wilayah_master.csv.gz \
  > /tmp/wilayah_master.csv

# Then psql / Flyway: staging table → INSERT ordered by level,
# joining parent_kode to parent.id
```

## Layout

```text
scripts/wilayah/
  download_sources.sh      # network once
  transform_wilayah.py     # offline transform + validation
data/wilayah/
  README.md                # this file
  raw/                     # gitignored MySQL dumps + SOURCE_MANIFEST.txt
  validation_report.txt    # local copy (gitignored under data/**)
backend/src/main/resources/wilayah/
  wilayah_master.csv.gz    # committed
  validation_report.txt    # committed
  wilayah_master.csv       # local only (gitignored)
```

## Non-goals (handled later)

- Flyway migration / live DB wipe-import → Phase 2
- Nasabah UI changes → none expected
- OVERVIEW-MVP-STATUS.md refresh → docs phase
