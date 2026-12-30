#!/usr/bin/env python3
"""Terbitkan token lisensi offline MotoKredit versi 2 untuk satu permintaan kode.

Pemakaian:
  python3 tools/license/issue-license.py "XXXXX XXXXX XXXXX XXXXX XXXXX"
  python3 tools/license/issue-license.py --kind MODULE --paket NAMA --fitur SURAT_PK "<MID>"

Token dicetak satu baris. Kode yang sama tidak diterbitkan dua kali.
Berkas tools/license/issued-requests.txt hanya ditambah setelah token ada di memori.
Tes mengatur MOTOKREDIT_LICENSE_LEDGER ke berkas sementara agar kode percobaan
tidak masuk daftar penerbitan yang asli.
"""

from __future__ import annotations

import base64
import json
import os
import re
import secrets
import shutil
import subprocess
import sys
from datetime import datetime, timedelta, timezone
from pathlib import Path

try:
    import fcntl
except ImportError:  # Windows
    fcntl = None
    import msvcrt

ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
JAKARTA = timezone(timedelta(hours=7))
NONCE_PATTERN = re.compile(r"^[A-Za-z0-9_-]{32,256}$")
ADDON_PATTERN = re.compile(r"^[A-Z][A-Z0-9_]{1,31}$")
MAX_FITUR = 20
USAGE = (
    'Pemakaian: issue-license.py [--kind CORE|EDGE|BRANCH|MODULE] [--seat N] '
    '[--paket NAMA --fitur A,B] "<MID>"'
)
LEDGER_ENV = "MOTOKREDIT_LICENSE_LEDGER"
SCRIPT_DIR = Path(__file__).resolve().parent


class AlreadyIssued(Exception):
    pass


class LedgerReadError(Exception):
    pass


class LedgerWriteError(Exception):
    pass


class PrivateKeyMissing(Exception):
    def __init__(self, path: Path) -> None:
        self.path = path


class SignError(Exception):
    pass


def canonical_request_code(raw: str | None) -> str | None:
    """Samakan dengan ConvertTo-CanonicalRequestCode di New-LicenseKey.ps1."""
    if raw is None or raw.strip() == "":
        return None
    compact = raw.upper().replace(" ", "").replace("\t", "").replace("-", "")
    if len(compact) != 25 or any(symbol not in ALPHABET for symbol in compact):
        return None
    return compact


def private_key_path() -> Path:
    return SCRIPT_DIR / "private.pem"


def ledger_path() -> Path:
    override = os.environ.get(LEDGER_ENV, "").strip()
    if override:
        return Path(override)
    return SCRIPT_DIR / "issued-requests.txt"


def b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def format_jakarta(value: datetime) -> str:
    if value.utcoffset() != timedelta(hours=7) or value.microsecond != 0:
        raise SignError
    return value.strftime("%Y-%m-%dT%H:%M:%S") + "+07:00"


def jakarta_bounds(now: datetime | None = None) -> tuple[str, str]:
    if now is not None and now.tzinfo is None:
        raise SignError
    current = datetime.now(JAKARTA) if now is None else now.astimezone(JAKARTA)
    not_before = current.replace(microsecond=0)
    expires = not_before + timedelta(hours=1)
    not_before_text = format_jakarta(not_before)
    expires_text = format_jakarta(expires)
    if datetime.fromisoformat(expires_text) - datetime.fromisoformat(not_before_text) != timedelta(hours=1):
        raise SignError
    return not_before_text, expires_text


def new_nonce() -> str:
    nonce = b64url(secrets.token_bytes(32))
    if NONCE_PATTERN.fullmatch(nonce) is None:
        raise SignError
    return nonce


def addon_error(paket: str | None, fitur: list[str] | None) -> str | None:
    if not paket or ADDON_PATTERN.fullmatch(paket) is None:
        return "Lisensi MODULE wajib --paket NAMA (2-32 huruf, angka, atau garis bawah, diawali huruf)."
    if not fitur or len(fitur) > MAX_FITUR or len(set(fitur)) != len(fitur):
        return "Lisensi MODULE wajib --fitur berisi 1-20 kode fitur tanpa duplikat."
    if any(ADDON_PATTERN.fullmatch(f) is None for f in fitur):
        return "Kode fitur pada --fitur tidak valid."
    return None


def build_payload(
    canonical: str,
    kind: str = "CORE",
    seat: int | None = None,
    now: datetime | None = None,
    paket: str | None = None,
    fitur: list[str] | None = None,
) -> bytes:
    not_before, expires = jakarta_bounds(now)
    nonce = new_nonce()
    kind_norm = kind.strip().upper()
    if kind_norm not in ("CORE", "EDGE", "BRANCH", "MODULE"):
        raise SignError
    if kind_norm == "BRANCH":
        if seat is None or seat < 2:
            raise SignError
        seat_json = ',"seat":' + str(seat)
    else:
        if seat is not None:
            raise SignError
        seat_json = ""
    if kind_norm == "MODULE":
        if addon_error(paket, fitur):
            raise SignError
        seat_json = ',"paket":' + json.dumps(paket) + ',"fitur":' + json.dumps(fitur, separators=(",", ":"))
    elif paket is not None or fitur is not None:
        raise SignError
    # kind selalu diikutsertakan agar redeem EDGE/BRANCH jelas; CORE eksplisit.
    payload = (
        '{"v":2,"nbf":"'
        + not_before
        + '","exp":"'
        + expires
        + '","nonce":"'
        + nonce
        + '","mid":"'
        + canonical
        + '","kind":"'
        + kind_norm
        + '"'
        + seat_json
        + "}"
    )
    return payload.encode("utf-8")


def openssl_command() -> str:
    found = shutil.which("openssl")
    if found:
        return found
    bundled = Path(os.environ.get("ProgramFiles", r"C:\Program Files")) / "Git" / "usr" / "bin" / "openssl.exe"
    return os.fspath(bundled) if bundled.is_file() else "openssl"


def openssl_sign(key_path: Path, payload: bytes) -> bytes:
    if not key_path.is_file():
        raise PrivateKeyMissing(key_path)
    try:
        completed = subprocess.run(
            [openssl_command(), "dgst", "-sha256", "-sign", os.fspath(key_path)],
            input=payload,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )
    except OSError as exc:
        raise SignError from exc
    if completed.returncode != 0 or len(completed.stdout) != 256:
        raise SignError
    return completed.stdout


def create_token(
    key_path: Path,
    canonical: str,
    kind: str = "CORE",
    seat: int | None = None,
    now: datetime | None = None,
    paket: str | None = None,
    fitur: list[str] | None = None,
) -> str:
    payload = build_payload(canonical, kind, seat, now, paket, fitur)
    signature = openssl_sign(key_path, payload)
    return b64url(payload) + "." + b64url(signature)


def ledger_lines(text: str) -> list[str]:
    if text == "":
        return []
    normalized = text.replace("\r\n", "\n").replace("\r", "\n")
    parts = normalized.split("\n")
    if normalized.endswith("\n"):
        parts.pop()
    return parts


def contains_code(text: str, canonical: str) -> bool:
    for line in ledger_lines(text):
        if canonical_request_code(line) == canonical:
            return True
    return False


def read_ledger_text(path: Path) -> str:
    if not path.exists():
        return ""
    if not path.is_file():
        raise LedgerReadError
    try:
        data = path.read_bytes()
    except OSError as exc:
        raise LedgerReadError from exc
    try:
        return data.decode("utf-8-sig")
    except UnicodeDecodeError as exc:
        raise LedgerReadError from exc


def lock_ledger(fd: int, lock: bool) -> None:
    if fcntl is not None:
        fcntl.flock(fd, fcntl.LOCK_EX if lock else fcntl.LOCK_UN)
        return
    os.lseek(fd, 0, os.SEEK_SET)
    msvcrt.locking(fd, msvcrt.LK_LOCK if lock else msvcrt.LK_UNLCK, 1)


def reserve_code(path: Path, canonical: str) -> None:
    """Catat kode bila belum ada. Token pemanggil sudah ada di memori."""
    try:
        fd = os.open(path, os.O_RDWR | os.O_CREAT | getattr(os, "O_BINARY", 0), 0o644)
    except OSError as exc:
        raise LedgerWriteError from exc
    try:
        lock_ledger(fd, True)
        try:
            os.lseek(fd, 0, os.SEEK_SET)
            chunks: list[bytes] = []
            while True:
                block = os.read(fd, 65536)
                if not block:
                    break
                chunks.append(block)
            existing = b"".join(chunks)
            try:
                text = existing.decode("utf-8-sig")
            except UnicodeDecodeError as exc:
                raise LedgerWriteError from exc
            if contains_code(text, canonical):
                raise AlreadyIssued
            prefix = b"\n" if existing and not existing.endswith(b"\n") else b""
            record = prefix + (canonical + "\n").encode("utf-8")
            view = memoryview(record)
            while view:
                written = os.write(fd, view)
                if written <= 0:
                    raise LedgerWriteError
                view = view[written:]
            os.fsync(fd)
        finally:
            lock_ledger(fd, False)
    except (AlreadyIssued, LedgerWriteError):
        raise
    except OSError as exc:
        raise LedgerWriteError from exc
    finally:
        os.close(fd)


def fail(message: str) -> int:
    sys.stderr.write(message + "\n")
    return 1


def run(argv: list[str]) -> int:
    # Pemakaian:
    #   issue-license.py [--kind CORE|EDGE|BRANCH|MODULE] [--seat N] [--paket NAMA --fitur A,B] "<MID>"
    # BRANCH wajib --seat ≥ 2 (contoh: --kind BRANCH --seat 2 "<MID>").
    args = list(argv[1:])
    kind = "CORE"
    seat: int | None = None
    paket: str | None = None
    fitur: list[str] | None = None
    mid_raw: str | None = None
    i = 0
    while i < len(args):
        if args[i] == "--kind":
            if i + 1 >= len(args):
                return fail(
                    USAGE
                )
            kind = args[i + 1]
            i += 2
            continue
        if args[i] == "--seat":
            if i + 1 >= len(args):
                return fail(
                    USAGE
                )
            try:
                seat = int(args[i + 1])
            except ValueError:
                return fail("Nilai --seat harus bilangan bulat ≥ 2.")
            i += 2
            continue
        if args[i] in ("--paket", "--fitur"):
            if i + 1 >= len(args):
                return fail(USAGE)
            value = args[i + 1].strip().upper()
            if args[i] == "--paket":
                paket = value
            else:
                fitur = [f.strip() for f in value.split(",") if f.strip()]
            i += 2
            continue
        if mid_raw is None:
            mid_raw = args[i]
            i += 1
            continue
        return fail(
            USAGE
        )
    if mid_raw is None:
        return fail(
            USAGE
        )
    kind_norm = kind.strip().upper()
    if kind_norm == "BRANCH":
        if seat is None or seat < 2:
            return fail("Lisensi BRANCH wajib --seat ≥ 2 (contoh: --seat 2).")
    elif seat is not None:
        return fail("--seat hanya untuk --kind BRANCH.")
    if kind_norm == "MODULE":
        error = addon_error(paket, fitur)
        if error:
            return fail(error)
    elif paket is not None or fitur is not None:
        return fail("--paket dan --fitur hanya untuk --kind MODULE.")
    canonical = canonical_request_code(mid_raw)
    if canonical is None:
        return fail(
            "Permintaan kode lisensi tidak valid. Gunakan 25 karakter, dengan atau tanpa tanda minus."
        )
    key_path = private_key_path()
    if not key_path.is_file():
        return fail(f"Kunci privat tidak ditemukan: {key_path}")
    ledger = ledger_path()
    try:
        if contains_code(read_ledger_text(ledger), canonical) and kind_norm == "CORE":
            raise AlreadyIssued
        token = create_token(key_path, canonical, kind_norm, seat, None, paket, fitur)
        if kind_norm == "CORE":
            reserve_code(ledger, canonical)
    except AlreadyIssued:
        return fail("Permintaan kode lisensi ini sudah pernah diterbitkan. Token tidak dibuat.")
    except LedgerReadError:
        return fail("Daftar penerbitan tidak dapat dibaca. Token tidak dibuat.")
    except LedgerWriteError:
        return fail("Daftar penerbitan tidak dapat disimpan. Token tidak ditampilkan.")
    except PrivateKeyMissing as exc:
        return fail(f"Kunci privat tidak ditemukan: {exc.path}")
    except SignError:
        return fail("Token lisensi tidak dapat ditandatangani.")
    sys.stdout.buffer.write(token.encode("ascii") + b"\n")
    return 0


def main() -> int:
    return run(sys.argv)


if __name__ == "__main__":
    sys.exit(main())
