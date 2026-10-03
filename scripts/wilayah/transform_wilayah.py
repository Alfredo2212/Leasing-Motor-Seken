#!/usr/bin/env python3
"""
Transform cahyadsn wilayah (+ kodepos) MySQL dumps into a loadable CSV
matching MotoKredit wilayah schema intent.

Output columns:
  kode, nama, level, parent_kode, kode_pos, aktif

Level mapping (Kemendagri dotted codes):
  0 dots → 1 (provinsi)
  1 dot  → 2 (kab/kota)
  2 dots → 3 (kecamatan)
  3 dots → 4 (kelurahan/desa)

Idempotent: re-running overwrites derived artifacts with the same logic.
"""
from __future__ import annotations

import argparse
import csv
import gzip
import hashlib
import re
import sys
from collections import Counter, defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_RAW_DIR = ROOT / "data" / "wilayah" / "raw"
DEFAULT_OUT_DIR = ROOT / "backend" / "src" / "main" / "resources" / "wilayah"
DEFAULT_REPORT_DIR = ROOT / "data" / "wilayah"

# MySQL dump value tuples: ('kode','nama') or ('kode', 'kodepos')
TUPLE_RE = re.compile(
    r"\(\s*'((?:[^']|'')*)'\s*,\s*'((?:[^']|'')*)'\s*\)"
)


def unescape_mysql(s: str) -> str:
    return s.replace("''", "'")


def parse_sql_pairs(path: Path) -> list[tuple[str, str]]:
    text = path.read_text(encoding="utf-8-sig")
    pairs: list[tuple[str, str]] = []
    for m in TUPLE_RE.finditer(text):
        pairs.append((unescape_mysql(m.group(1)), unescape_mysql(m.group(2))))
    return pairs


def level_of(kode: str) -> int:
    dots = kode.count(".")
    if dots not in (0, 1, 2, 3):
        raise ValueError(f"unexpected kode shape: {kode!r}")
    return dots + 1


def parent_kode_of(kode: str) -> str | None:
    if "." not in kode:
        return None
    return kode.rsplit(".", 1)[0]


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def transform(
    wilayah_sql: Path,
    kodepos_sql: Path,
    out_dir: Path,
    report_dir: Path,
) -> int:
    if not wilayah_sql.is_file():
        print(f"ERROR: missing {wilayah_sql}", file=sys.stderr)
        print("Run: bash scripts/wilayah/download_sources.sh", file=sys.stderr)
        return 2
    if not kodepos_sql.is_file():
        print(f"ERROR: missing {kodepos_sql}", file=sys.stderr)
        print("Run: bash scripts/wilayah/download_sources.sh", file=sys.stderr)
        return 2

    out_dir.mkdir(parents=True, exist_ok=True)
    report_dir.mkdir(parents=True, exist_ok=True)

    print(f"==> Parsing hierarchy: {wilayah_sql}")
    wilayah_pairs = parse_sql_pairs(wilayah_sql)
    print(f"    rows parsed: {len(wilayah_pairs)}")

    print(f"==> Parsing kode pos: {kodepos_sql}")
    kodepos_pairs = parse_sql_pairs(kodepos_sql)
    print(f"    rows parsed: {len(kodepos_pairs)}")

    # Deduplicate last-wins (should be unique already)
    kode_to_nama: dict[str, str] = {}
    for kode, nama in wilayah_pairs:
        kode = kode.strip()
        nama = nama.strip()
        if not kode or not nama:
            continue
        kode_to_nama[kode] = nama

    kode_to_pos: dict[str, str] = {}
    for kode, kodepos in kodepos_pairs:
        kode = kode.strip()
        kodepos = kodepos.strip()
        if not kode or not kodepos:
            continue
        kode_to_pos[kode] = kodepos

    rows: list[dict[str, str]] = []
    for kode, nama in sorted(kode_to_nama.items(), key=lambda x: x[0]):
        level = level_of(kode)
        parent = parent_kode_of(kode)
        kode_pos = ""
        if level == 4:
            kode_pos = kode_to_pos.get(kode, "")
        rows.append(
            {
                "kode": kode,
                "nama": nama,
                "level": str(level),
                "parent_kode": parent or "",
                "kode_pos": kode_pos,
                "aktif": "true",
            }
        )

    # --- Validation ---
    errors: list[str] = []
    warnings: list[str] = []

    by_level = Counter(int(r["level"]) for r in rows)
    kode_set = {r["kode"] for r in rows}
    if len(kode_set) != len(rows):
        errors.append(
            f"duplicate kode after normalize: {len(rows)} rows, {len(kode_set)} unique"
        )

    orphans: list[str] = []
    for r in rows:
        if r["level"] == "1":
            if r["parent_kode"]:
                orphans.append(f"level1 has parent: {r['kode']}")
            continue
        if not r["parent_kode"] or r["parent_kode"] not in kode_set:
            orphans.append(r["kode"])
    if orphans:
        errors.append(f"orphan parent_kode count={len(orphans)} sample={orphans[:10]}")

    # Parent level must be exactly child_level - 1
    bad_parent_level = 0
    level_by_kode = {r["kode"]: int(r["level"]) for r in rows}
    for r in rows:
        pk = r["parent_kode"]
        if not pk:
            continue
        if level_by_kode[pk] != int(r["level"]) - 1:
            bad_parent_level += 1
    if bad_parent_level:
        errors.append(f"parent level mismatch count={bad_parent_level}")

    # kode_pos only on level 4
    bad_pos_level = sum(1 for r in rows if r["kode_pos"] and r["level"] != "4")
    if bad_pos_level:
        errors.append(f"kode_pos on non-level4 count={bad_pos_level}")

    level4 = [r for r in rows if r["level"] == "4"]
    with_pos = sum(1 for r in level4 if r["kode_pos"])
    without_pos = len(level4) - with_pos

    # kodepos keys that don't map to any wilayah level-4
    unmatched_pos = sorted(set(kode_to_pos) - kode_set)
    if unmatched_pos:
        warnings.append(
            f"kodepos keys not in wilayah: {len(unmatched_pos)} sample={unmatched_pos[:5]}"
        )

    # Spot checks DKI / Jawa Barat
    spot: dict[str, str | None] = {}
    want = {
        "31": "Daerah Khusus Ibukota Jakarta",
        "31.71": "Kota Administrasi Jakarta Pusat",
        "31.71.01": "Gambir",
        "31.71.01.1001": "Gambir",
        "32": "Jawa Barat",
        "32.73": None,  # Kota Bandung — nama may vary; just existence
        "11": "Aceh",
    }
    for kode, expected_nama in want.items():
        row = next((r for r in rows if r["kode"] == kode), None)
        if row is None:
            errors.append(f"spot-check missing kode={kode}")
            spot[kode] = None
        else:
            spot[kode] = f"level={row['level']} nama={row['nama']!r} kode_pos={row['kode_pos']!r}"
            if expected_nama and row["nama"] != expected_nama:
                warnings.append(
                    f"spot-check nama drift kode={kode}: got={row['nama']!r} expected={expected_nama!r}"
                )

    gambir_pos = next(
        (r["kode_pos"] for r in rows if r["kode"] == "31.71.01.1001"), ""
    )
    if not gambir_pos:
        warnings.append("DKI Gambir (31.71.01.1001) has empty kode_pos")

    # Length constraints vs current JPA columns
    max_kode = max(len(r["kode"]) for r in rows)
    max_nama = max(len(r["nama"]) for r in rows)
    max_pos = max((len(r["kode_pos"]) for r in rows), default=0)
    if max_kode > 16:
        errors.append(f"kode longer than DB varchar(16): max={max_kode}")
    if max_nama > 128:
        errors.append(f"nama longer than DB varchar(128): max={max_nama}")
    if max_pos > 10:
        errors.append(f"kode_pos longer than DB varchar(10): max={max_pos}")

    # Children-without-parent already covered; also check every non-leaf has children? skip.

    csv_path = out_dir / "wilayah_master.csv"
    gz_path = out_dir / "wilayah_master.csv.gz"
    report_path = report_dir / "validation_report.txt"

    fieldnames = ["kode", "nama", "level", "parent_kode", "kode_pos", "aktif"]
    print(f"==> Writing {csv_path}")
    with csv_path.open("w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fieldnames, lineterminator="\n")
        w.writeheader()
        w.writerows(rows)

    print(f"==> Writing {gz_path} (mtime=0 for deterministic bytes)")
    with csv_path.open("rb") as src, gz_path.open("wb") as raw_out:
        with gzip.GzipFile(
            filename="wilayah_master.csv",
            mode="wb",
            fileobj=raw_out,
            compresslevel=9,
            mtime=0,
        ) as dst:
            while True:
                chunk = src.read(1024 * 1024)
                if not chunk:
                    break
                dst.write(chunk)

    # Expected Kepmendagri 2025 ballpark from upstream README
    expected = {1: 38, 2: 514, 3: 7285, 4: 83762}
    for lvl, exp in expected.items():
        got = by_level.get(lvl, 0)
        if got != exp:
            warnings.append(f"level {lvl} count={got} (upstream README expected ~{exp})")

    # Sample chains for report
    def chain(kode: str) -> str:
        parts = []
        cur = kode
        while cur:
            r = next((x for x in rows if x["kode"] == cur), None)
            if not r:
                parts.append(f"{cur}=MISSING")
                break
            parts.append(f"{r['kode']}:{r['nama']}")
            cur = r["parent_kode"]
        return " ← ".join(parts)

    lines = [
        "MotoKredit wilayah transform validation report",
        f"generated_at_utc={datetime.now(timezone.utc).isoformat()}",
        f"wilayah_sql={wilayah_sql}",
        f"kodepos_sql={kodepos_sql}",
        f"wilayah_sha256={sha256_file(wilayah_sql)}",
        f"kodepos_sha256={sha256_file(kodepos_sql)}",
        f"output_csv={csv_path}",
        f"output_gz={gz_path}",
        f"csv_sha256={sha256_file(csv_path)}",
        f"gz_sha256={sha256_file(gz_path)}",
        f"csv_bytes={csv_path.stat().st_size}",
        f"gz_bytes={gz_path.stat().st_size}",
        "",
        "=== COUNTS BY LEVEL ===",
        f"level_1_provinsi={by_level.get(1, 0)}",
        f"level_2_kab_kota={by_level.get(2, 0)}",
        f"level_3_kecamatan={by_level.get(3, 0)}",
        f"level_4_kel_desa={by_level.get(4, 0)}",
        f"total={len(rows)}",
        "",
        "=== KODE POS (level 4) ===",
        f"level4_with_kode_pos={with_pos}",
        f"level4_without_kode_pos={without_pos}",
        f"kodepos_source_rows={len(kode_to_pos)}",
        f"kodepos_unmatched_to_wilayah={len(unmatched_pos)}",
        "",
        "=== INTEGRITY ===",
        f"unique_kode_ok={len(errors) == 0 or not any('duplicate' in e for e in errors)}",
        f"orphan_count={len(orphans)}",
        f"parent_level_mismatch={bad_parent_level}",
        f"max_kode_len={max_kode}",
        f"max_nama_len={max_nama}",
        f"max_kode_pos_len={max_pos}",
        "",
        "=== SPOT CHECKS ===",
    ]
    for kode, info in spot.items():
        lines.append(f"{kode} => {info}")
    lines.append(f"chain_dki_gambir={chain('31.71.01.1001')}")
    lines.append(f"chain_jabar_sample={chain(next((r['kode'] for r in rows if r['kode'].startswith('32.') and r['level']=='4'), '32'))}")
    lines.append("")
    lines.append("=== WARNINGS ===")
    if warnings:
        lines.extend(f"- {w}" for w in warnings)
    else:
        lines.append("(none)")
    lines.append("")
    lines.append("=== ERRORS ===")
    if errors:
        lines.extend(f"- {e}" for e in errors)
    else:
        lines.append("(none)")
    lines.append("")
    lines.append(f"RESULT={'FAIL' if errors else 'PASS'}")

    report_text = "\n".join(lines) + "\n"
    report_path.write_text(report_text, encoding="utf-8")
    # Also copy next to committed artifacts for Phase 2 visibility
    (out_dir / "validation_report.txt").write_text(report_text, encoding="utf-8")

    print()
    print(report_text)
    if errors:
        print("RESULT: FAIL", file=sys.stderr)
        return 1
    print("RESULT: PASS")
    return 0


def main() -> int:
    p = argparse.ArgumentParser(description="Transform offline wilayah dumps → CSV")
    p.add_argument("--raw-dir", type=Path, default=DEFAULT_RAW_DIR)
    p.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    p.add_argument("--report-dir", type=Path, default=DEFAULT_REPORT_DIR)
    p.add_argument(
        "--wilayah-sql",
        type=Path,
        default=None,
        help="Override path to wilayah.sql",
    )
    p.add_argument(
        "--kodepos-sql",
        type=Path,
        default=None,
        help="Override path to wilayah_kodepos.sql",
    )
    args = p.parse_args()
    return transform(
        wilayah_sql=args.wilayah_sql or (args.raw_dir / "wilayah.sql"),
        kodepos_sql=args.kodepos_sql or (args.raw_dir / "wilayah_kodepos.sql"),
        out_dir=args.out_dir,
        report_dir=args.report_dir,
    )


if __name__ == "__main__":
    raise SystemExit(main())
