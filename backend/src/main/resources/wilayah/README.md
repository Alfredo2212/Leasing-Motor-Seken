# Wilayah master (derived)

See full docs: [`data/wilayah/README.md`](../../../../../data/wilayah/README.md)

- `wilayah_master.csv.gz` — commit-ready load artifact (Option A, offline)
- `validation_report.txt` — last transform validation

Regenerate:

```bash
bash scripts/wilayah/download_sources.sh   # once, needs network
python3 scripts/wilayah/transform_wilayah.py
```
