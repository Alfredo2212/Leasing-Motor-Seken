#!/usr/bin/env python3
"""Merakit dan menandatangani paket add-on Xentrix.

Isi zip:
  manifest.json            nama, versi, versi minimum Xentrix, fitur, dan SHA-256 tiap berkas
  manifest.sig             tanda tangan RSA-SHA256 (base64) atas b"XENTRIX-ADDON-V1\\n" + manifest
  surat_pk/template.xlsx   template Excel Surat PK
  surat_pk/default.json    mapping default Surat PK

Token lisensi tidak ikut di dalam zip. Terbitkan terpisah dari HQ.

Pemakaian (dari root repo):
    python tools/addon/buat_paket.py --paket NAMA --versi 1.0 --min-xentrix 1.0.15 \\
        --template data/suratpk/template-surat-pk.xlsx \\
        --default data/suratpk/default-surat-pk.json

Hasil disimpan di releases/patches/archive/ supaya terbaca oleh HQ.
"""

import argparse
import base64
import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KUNCI = ROOT / "tools" / "license" / "private.pem"
TUJUAN = ROOT / "releases" / "patches" / "archive"

AWALAN = b"XENTRIX-ADDON-V1\n"
MAKS_ZIP = 5 * 1024 * 1024
KODE = re.compile(r"^[A-Z][A-Z0-9_]{1,31}$")
VERSI = re.compile(r"^\d{1,6}(\.\d{1,6}){1,3}$")


def openssl():
    found = shutil.which("openssl")
    if found:
        return found
    bundled = Path(os.environ.get("ProgramFiles", r"C:\Program Files")) / "Git" / "usr" / "bin" / "openssl.exe"
    if bundled.is_file():
        return os.fspath(bundled)
    sys.exit("openssl tidak ditemukan.")


def tanda_tangani(kunci, data):
    if not kunci.is_file():
        sys.exit(f"Kunci privat tidak ditemukan: {kunci}")
    hasil = subprocess.run(
        [openssl(), "dgst", "-sha256", "-sign", os.fspath(kunci)],
        input=data, capture_output=True, check=False,
    )
    if hasil.returncode != 0 or len(hasil.stdout) != 256:
        sys.exit("Paket tidak dapat ditandatangani. Pastikan kunci privat RSA-2048.")
    return base64.b64encode(hasil.stdout)


def baca_template(path):
    data = baca(path)
    try:
        with zipfile.ZipFile(io.BytesIO(data)) as z:
            nama = z.namelist()
            workbook = z.read("xl/workbook.xml").decode("utf-8")
    except (zipfile.BadZipFile, KeyError, UnicodeDecodeError):
        sys.exit(f"Template bukan workbook .xlsx yang valid: {path}")
    if not re.search(r'<sheet\b[^>]*\bname="Inputan"', workbook):
        sys.exit("Template tidak memiliki sheet Inputan.")
    if any(n.startswith("xl/externalLinks/") for n in nama):
        sys.exit("Template masih memiliki tautan ke file lain.")
    if any(n.endswith("vbaProject.bin") for n in nama):
        sys.exit("Template tidak boleh berisi makro.")
    return data


def baca_default(path):
    try:
        isi = json.loads(baca(path).decode("utf-8-sig"))
    except (ValueError, UnicodeDecodeError):
        sys.exit(f"File default bukan JSON yang valid: {path}")
    if not isinstance(isi, dict) or set(isi) != {"mapping"} or not isinstance(isi["mapping"], dict):
        sys.exit('File default harus berbentuk {"mapping": {...}}.')
    return (json.dumps(isi, ensure_ascii=False, indent=2) + "\n").encode("utf-8")


def baca(path):
    try:
        return path.read_bytes()
    except OSError:
        sys.exit(f"File tidak dapat dibaca: {path}")


def main():
    p = argparse.ArgumentParser(description="Merakit dan menandatangani paket add-on Xentrix.")
    p.add_argument("--paket", required=True, help="nama paket, sama dengan di lisensi MODULE")
    p.add_argument("--versi", required=True, help="versi paket, contoh 1.0")
    p.add_argument("--min-xentrix", required=True, help="versi minimum Xentrix, contoh 1.0.15")
    p.add_argument("--template", required=True, type=Path, help="template .xlsx Surat PK")
    p.add_argument("--default", required=True, type=Path, help="JSON mapping default Surat PK")
    p.add_argument("--kunci", type=Path, default=KUNCI, help="kunci privat lisensi")
    p.add_argument("--tujuan", type=Path, default=TUJUAN, help="folder hasil")
    p.add_argument("--timpa", action="store_true", help="timpa file hasil yang sudah ada")
    a = p.parse_args()

    paket = a.paket.strip().upper()
    if not KODE.fullmatch(paket):
        sys.exit("Nama paket harus 2-32 huruf, angka, atau garis bawah, diawali huruf.")
    for v in (a.versi, a.min_xentrix):
        if not VERSI.fullmatch(v):
            sys.exit(f"Versi tidak valid: {v}. Contoh: 1.0 atau 1.0.15.")

    berkas = {
        "surat_pk/template.xlsx": baca_template(a.template),
        "surat_pk/default.json": baca_default(a.default),
    }
    manifest = (json.dumps({
        "format": 1,
        "paket": paket,
        "versi": a.versi,
        "minXentrix": a.min_xentrix,
        "fitur": ["SURAT_PK"],
        "berkas": {n: hashlib.sha256(b).hexdigest() for n, b in berkas.items()},
    }, indent=2) + "\n").encode("utf-8")

    tujuan = a.tujuan / f"Xentrix-addon-{paket.lower()}-{a.versi}.zip"
    if tujuan.exists() and not a.timpa:
        sys.exit(f"{tujuan} sudah ada. Naikkan versi atau pakai --timpa.")

    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.json", manifest)
        z.writestr("manifest.sig", tanda_tangani(a.kunci, AWALAN + manifest))
        for n, b in berkas.items():
            z.writestr(n, b)
    if buf.tell() > MAKS_ZIP:
        sys.exit("Ukuran paket melebihi 5 MB.")

    a.tujuan.mkdir(parents=True, exist_ok=True)
    tujuan.write_bytes(buf.getvalue())
    print(f"Paket dibuat: {tujuan}")


if __name__ == "__main__":
    main()
