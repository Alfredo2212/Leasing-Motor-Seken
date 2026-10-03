# Phase 2 handoff — load national wilayah into Postgres

Phase 1 delivered offline transform + committed `wilayah_master.csv.gz`.

## Commands Phase 2 should run

```bash
# Optional: refresh derived artifacts (offline if raw already present)
python3 scripts/wilayah/transform_wilayah.py

# Confirm artifact + validation PASS
gunzip -t backend/src/main/resources/wilayah/wilayah_master.csv.gz
cat backend/src/main/resources/wilayah/validation_report.txt | tail -20

# Decompress for COPY / staging (example)
gunzip -ck backend/src/main/resources/wilayah/wilayah_master.csv.gz \
  > /tmp/wilayah_master.csv
```

## Migration expectations (Phase 2)

1. Next Flyway: **V70__…** (verify no newer than V69).
2. Null debitur `ktp_*_id` / `dom_*_id` (+ related kode pos fields) that point at old sample wilayah; keep debitur rows.
3. Clear old sample wilayah (undotted `31`/`3171`/… chain from V10).
4. Import CSV levels 1→4 using `parent_kode` → `parent_id`; set `aktif=true`.
5. No runtime network; no FE contract change.

## Expected counts after load

| level | count |
|------:|------:|
| 1 | 38 |
| 2 | 514 |
| 3 | 7285 |
| 4 | 83762 |
| **total** | **91599** |
