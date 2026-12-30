"""Menyiapkan template kerja Surat PK dari workbook COBA (hanya untuk dev).

- Mengosongkan sel isian di sheet Inputan.
- Mengarahkan rumus [1]Inputan! ke Inputan! dan menghapus external link.
- Membuang shared string yang tidak terpakai dan cache hasil rumus.
- Mengaktifkan fullCalcOnLoad.
- Membuat default-surat-pk.json di samping template bila belum ada.

File sumber tidak diubah. Hanya memakai pustaka standar Python.

Pemakaian (dari root repo):
    python scripts/suratpk/siapkan_template.py [sumber.xlsx] [tujuan.xlsx]
"""

import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SUMBER = ROOT / "Surat-surat FINAL MSN COBA.xlsx"
TUJUAN = ROOT / "data" / "suratpk" / "template-surat-pk.xlsx"

# Default khusus klien untuk dev. Masuk ke aplikasi lewat tools/addon/buat_paket.py.
DEFAULT_KLIEN = {
    "mapping": {
        "BERTEMPAT": {"sumber": "KONSTANTA", "konstanta": "Tanjungpinang"},
    }
}

# Sel isian Inputan. Harus sama dengan katalog SuratPkField, tanpa J8 dan J18 (rumus).
SEL_ISIAN = {
    "J7", "J9", "J10", "AD8", "AF8", "AJ8",
    "J11", "J12", "J13", "J14", "J16", "J20", "J21", "J22", "J23", "J25",
    "K26", "J27", "J28", "AD11", "AD12", "AD13", "AD14", "AD20",
    "J32", "J33", "J34", "J35", "J36", "J37", "J38", "J39", "J40", "J41",
    "J42", "J43", "J44", "K45", "K46", "K47", "K48", "K49", "J51", "K52",
    "J56", "P56", "X56", "J57", "J58", "X59", "J60",
}

SEL = re.compile(r'<c r="([A-Z]+\d+)"([^>]*?)(?:/>|>(.*?)</c>)', re.S)
RUMUS = re.compile(r"<f\b[^>]*?(?:/>|>.*?</f>)", re.S)
NILAI = re.compile(r"<v>(.*?)</v>|<v\s*/>", re.S)
TIPE = re.compile(r'\s+t="[^"]*"')
LINK_LUAR = re.compile(r"\[\d+\][^<\s]*!")


def tanpa_tipe(attr):
    return TIPE.sub("", attr)


def path_sheet(parts, nama):
    wb = parts["xl/workbook.xml"].decode("utf-8")
    rels = parts["xl/_rels/workbook.xml.rels"].decode("utf-8")
    rid = re.search(r'<sheet [^>]*name="%s"[^>]*r:id="([^"]+)"' % nama, wb)
    if not rid:
        sys.exit(f"Sheet {nama} tidak ditemukan.")
    for rel in re.findall(r"<Relationship [^>]*/>", rels):
        if f'Id="{rid.group(1)}"' in rel:
            target = re.search(r'Target="([^"]+)"', rel).group(1)
            return target.lstrip("/") if target.startswith("/") else "xl/" + target
    sys.exit(f"Relasi sheet {nama} tidak ditemukan.")


def bersihkan_sheet(xml, kosongkan):
    ditemukan = set()

    def ganti(m):
        ref, attr, isi = m.group(1), m.group(2), m.group(3)
        if isi is None:
            if ref in kosongkan:
                ditemukan.add(ref)
            return m.group(0)
        rumus = RUMUS.search(isi)
        if ref in kosongkan:
            if rumus:
                sys.exit(f"Sel {ref} berisi rumus, tidak dikosongkan.")
            ditemukan.add(ref)
            return f'<c r="{ref}"{tanpa_tipe(attr)}/>'
        if rumus:
            f = rumus.group(0).replace("[1]Inputan!", "Inputan!")
            if LINK_LUAR.search(f):
                sys.exit(f"Sel {ref} masih punya tautan luar: {f[:120]}")
            return f'<c r="{ref}"{tanpa_tipe(attr)}>{f}</c>'
        return m.group(0)

    hasil = SEL.sub(ganti, xml)
    hilang = kosongkan - ditemukan
    if hilang:
        sys.exit(f"Sel tidak ditemukan di Inputan: {sorted(hilang)}")
    return hasil


def rapikan_shared_strings(sheets, sst):
    item = re.findall(r"<si>.*?</si>|<si\s*/>", sst, re.S)
    peta, dipakai, jumlah = {}, [], 0

    def ganti(m):
        nonlocal jumlah
        ref, attr, isi = m.group(1), m.group(2), m.group(3)
        if isi is None or 't="s"' not in attr:
            return m.group(0)
        lama = int(NILAI.search(isi).group(1))
        if lama not in peta:
            peta[lama] = len(dipakai)
            dipakai.append(item[lama])
        jumlah += 1
        baru = NILAI.sub(f"<v>{peta[lama]}</v>", isi, count=1)
        return f'<c r="{ref}"{attr}>{baru}</c>'

    sheets = {k: SEL.sub(ganti, v) for k, v in sheets.items()}
    kepala = sst[: sst.index(">", sst.index("<sst")) + 1]
    kepala = re.sub(r'\bcount="\d+"', f'count="{jumlah}"', kepala)
    kepala = re.sub(r'\buniqueCount="\d+"', f'uniqueCount="{len(dipakai)}"', kepala)
    return sheets, kepala + "".join(dipakai) + "</sst>"


def main():
    sumber = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else SUMBER
    tujuan = Path(sys.argv[2]).resolve() if len(sys.argv) > 2 else TUJUAN
    if sumber == tujuan:
        sys.exit("File tujuan harus berbeda dari file sumber.")

    with zipfile.ZipFile(sumber) as z:
        parts = {n: z.read(n) for n in z.namelist()}

    inputan = path_sheet(parts, "Inputan")
    sheets = {
        n: bersihkan_sheet(b.decode("utf-8"), SEL_ISIAN if n == inputan else set())
        for n, b in parts.items()
        if re.fullmatch(r"xl/worksheets/sheet\d+\.xml", n)
    }
    sheets, sst = rapikan_shared_strings(sheets, parts["xl/sharedStrings.xml"].decode("utf-8"))
    parts["xl/sharedStrings.xml"] = sst.encode("utf-8")
    for n, xml in sheets.items():
        parts[n] = xml.encode("utf-8")

    wb = parts["xl/workbook.xml"].decode("utf-8")
    wb = re.sub(r"<externalReferences>.*?</externalReferences>", "", wb, flags=re.S)
    wb = re.sub(r'\s+fullCalcOnLoad="[^"]*"', "", wb)
    wb, n = re.subn(r"<calcPr\b", '<calcPr fullCalcOnLoad="1"', wb)
    if not n:
        sys.exit("Elemen calcPr tidak ditemukan.")
    if LINK_LUAR.search(wb):
        sys.exit("Defined name masih punya tautan luar.")
    parts["xl/workbook.xml"] = wb.encode("utf-8")

    rels = parts["xl/_rels/workbook.xml.rels"].decode("utf-8")
    rels = re.sub(r'<Relationship [^>]*externalLinks/[^>]*/>', "", rels)
    parts["xl/_rels/workbook.xml.rels"] = rels.encode("utf-8")
    ct = parts["[Content_Types].xml"].decode("utf-8")
    ct = re.sub(r'<Override [^>]*/xl/externalLinks/[^>]*/>', "", ct)
    parts["[Content_Types].xml"] = ct.encode("utf-8")

    tujuan.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(tujuan, "w", zipfile.ZIP_DEFLATED) as z:
        for n, b in parts.items():
            if not n.startswith("xl/externalLinks/"):
                z.writestr(n, b)
    print(f"Template kerja dibuat: {tujuan}")

    default = tujuan.parent / "default-surat-pk.json"
    if not default.exists():
        default.write_text(json.dumps(DEFAULT_KLIEN, indent=2) + "\n", encoding="utf-8")
        print(f"Default dev dibuat: {default}")


if __name__ == "__main__":
    main()
