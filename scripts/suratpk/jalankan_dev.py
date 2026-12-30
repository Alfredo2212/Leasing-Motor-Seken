"""Menjalankan backend dev dengan modul Surat PK aktif.

Memakai target/classes karena saklar dev diabaikan saat backend berjalan dari jar.

Pemakaian (dari root repo, Postgres dev harus sudah jalan):
    python scripts/suratpk/jalankan_dev.py
"""

import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BACKEND = ROOT / "backend"


def main():
    mvn = shutil.which("mvn")
    if not mvn:
        sys.exit("Maven (mvn) tidak ditemukan.")
    subprocess.run([sys.executable, str(Path(__file__).with_name("siapkan_template.py"))], check=True)
    subprocess.run([mvn, "-q", "-DskipTests", "package"], cwd=BACKEND, check=True)

    env = dict(os.environ, ADDON_DEV_MODULES="SURAT_PK")
    classpath = os.pathsep.join(["target/classes", "target/lib/*"])
    try:
        subprocess.run(
            ["java", "-cp", classpath, "com.motokredit.MotoKreditApplication"],
            cwd=BACKEND,
            env=env,
            check=True,
        )
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
