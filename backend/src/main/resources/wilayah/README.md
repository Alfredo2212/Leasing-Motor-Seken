# Wilayah master (derived)

Full docs + attribution: [`data/wilayah/README.md`](../../../../../data/wilayah/README.md)

- `wilayah_master.csv.gz` — commit-ready load artifact (Option A, offline)
- `validation_report.txt` — last transform validation
- Loaded by Flyway **V70** (`db.migration.V70__WilayahNationalMaster`) or `scripts/import-wilayah.sh`
- Runtime: local Postgres only — **not** wilayah.id

Regenerate:

```bash
bash scripts/wilayah/download_sources.sh   # once, needs network
python3 scripts/wilayah/transform_wilayah.py
```
