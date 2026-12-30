"""Menyiapkan template Surat PK dari workbook COBA.

- Mengosongkan sel isian di sheet Inputan.
- Mengarahkan rumus [1]Inputan! ke Inputan! dan menghapus external link.
- Membuang sisa data contoh di sheet lain.
- Membuat tahun nomor surat mengikuti J8 dan menghitung tabel angsuran Kwitansi.
- Membetulkan salah ketik terbilang, rentang lookup, dan format yang bergantung locale.
- Membuang shared string yang tidak terpakai, cache hasil rumus, dan calcChain.
- Mengaktifkan fullCalcOnLoad.
- Membuat default-surat-pk.json di samping template bila belum ada.

File sumber tidak diubah. Hanya memakai pustaka standar Python. Skrip ini khusus untuk
tata letak workbook COBA dan berhenti bila isi sel yang diubah tidak sesuai harapan.

Pemakaian (dari root repo):
    python scripts/suratpk/siapkan_template.py [sumber.xlsx] [tujuan.xlsx]
"""

import json
import re
import sys
import zipfile
from pathlib import Path
from xml.sax.saxutils import escape, unescape

ROOT = Path(__file__).resolve().parents[2]
SUMBER = ROOT / "Surat-surat FINAL MSN COBA.xlsx"
TUJUAN = ROOT / "data" / "suratpk" / "template-surat-pk.xlsx"

# Default khusus klien. Masuk ke aplikasi lewat tools/addon/buat_paket.py.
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

BARIS_ANGSURAN = range(7, 43)  # Kwitansi!X7:AF42, 36 angsuran

# Sisa data contoh di sheet selain Inputan.
SEL_CONTOH = {
    "Kwitansi": {"L11", "G125", "G127", "H179"}
    | {f"{k}{b}" for k in ("Z", "AE") for b in BARIS_ANGSURAN},
    "Persetujuan_SB": {f"{k}{b}" for k in ("N", "P") for b in [*range(17, 26), 27, 29, 30]},
    "Kw_kosong": {"G6", "G8", "G11", "H15"},
}

# Perbaikan rumus: sheet -> sel -> (potongan lama, potongan baru).
PERBAIKAN_RUMUS = {
    "Inputan": {
        "R8": ('TEXT(J8,"mmmm")', 'TEXT(J8,"[$-421]mmmm")'),
        "R10": ('TEXT(J8,"dd mmmm yyyy")', 'TEXT(J8,"[$-421]dd mmmm yyyy")'),
    },
    "Kwitansi": {
        # Tanpa angsuran terpilih, terbilang G9 butuh angka dan bukan spasi.
        "H13": ('8,FALSE)," ")', "8,FALSE),0)"),
        "H14": ("X5:AF40", "X7:AF42"),
        "H15": ("X7:AF41", "X7:AF42"),
    },
}

SALAH_KETIK = ('"sembilan AE6belas"', '"sembilan belas"')
FORMAT_TANGGAL_BAST = (15, 167, "[$-421]d-mmm-yy")  # numFmt bawaan, numFmt baru, format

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


def bersihkan_sheet(xml, kosongkan, wajib=True):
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
            f = rumus.group(0).replace("[1]Inputan!", "Inputan!").replace(*SALAH_KETIK)
            if LINK_LUAR.search(f):
                sys.exit(f"Sel {ref} masih punya tautan luar: {f[:120]}")
            return f'<c r="{ref}"{tanpa_tipe(attr)}>{f}</c>'
        return m.group(0)

    hasil = SEL.sub(ganti, xml)
    hilang = kosongkan - ditemukan
    if wajib and hilang:
        sys.exit(f"Sel tidak ditemukan di Inputan: {sorted(hilang)}")
    return hasil


def urutan_kolom(ref):
    n = 0
    for huruf in re.match(r"[A-Z]+", ref).group(0):
        n = n * 26 + ord(huruf) - 64
    return n


def ubah_sel(xml, perubahan, style_baru=None):
    """Mengganti isi sel dengan rumus. perubahan: ref -> fungsi(rumus lama atau None) -> rumus baru."""
    style_baru = style_baru or {}
    sisa = dict(perubahan)

    def isi_baru(ref, attr, lama):
        return f'<c r="{ref}"{tanpa_tipe(attr)}><f>{escape(sisa.pop(ref)(lama))}</f></c>'

    def ganti(m):
        ref, attr, isi = m.group(1), m.group(2), m.group(3)
        if ref not in sisa:
            return m.group(0)
        rumus = re.search(r"<f\b([^>]*)>(.*?)</f>", isi or "", re.S)
        lama = unescape(rumus.group(2)) if rumus else None
        return isi_baru(ref, attr, lama)

    xml = SEL.sub(ganti, xml)

    # Sel yang belum ada di sheet disisipkan sesuai urutan kolom.
    for ref in list(sisa):
        baris = re.search(r"\d+", ref).group(0)
        row = re.search(r'(<row r="%s"[^>]*>)(.*?)</row>' % baris, xml, re.S)
        if not row or ref not in style_baru:
            sys.exit(f"Sel {ref} tidak ditemukan.")
        sel = isi_baru(ref, f' s="{style_baru[ref]}"', None)
        isi = row.group(2)
        posisi = next(
            (c.start() for c in SEL.finditer(isi) if urutan_kolom(c.group(1)) > urutan_kolom(ref)),
            len(isi),
        )
        xml = xml[: row.start(2)] + isi[:posisi] + sel + isi[posisi:] + xml[row.end(2):]
    return xml


def ganti_rumus(ref, lama, baru):
    def ubah(rumus):
        if rumus is None or lama not in rumus:
            sys.exit(f"Rumus {ref} tidak sesuai harapan: {rumus}")
        return rumus.replace(lama, baru)

    return ubah


def rumus_tetap(rumus):
    return lambda _lama: rumus


def rumus_ribuan(sel):
    """Contoh 10.500.000. Pemisah ribuan locale Excel diganti titik."""
    return f'SUBSTITUTE(FIXED({sel},0),MID(FIXED(1000,0),2,1),".")'


def rumus_tanggal(tahun, bulan):
    """Tanggal pada hari AD8, dibatasi akhir bulan."""
    return f"DATE({tahun},{bulan},MIN(Inputan!$AD$8,DAY(DATE({tahun},{bulan}+1,0))))"


def rumus_jatuh_tempo_pertama():
    hari, tahun = "Inputan!$AD$8", "VALUE(Inputan!$AJ$8)"
    teks = "LOWER(TRIM(Inputan!$AF$8))"
    awal = f'SUBSTITUTE(SUBSTITUTE(SUBSTITUTE(LEFT({teks},3),"ags","agu"),"agt","agu"),"nop","nov")'
    daftar = '"|jan|feb|mar|apr|mei|jun|jul|agu|sep|okt|nov|des|"'
    # Bulan di luar 1-12 menghasilkan #N/A, jadi hasilnya kosong.
    bulan = (
        f"IFERROR((FIND(\"|\"&{awal}&\"|\",{daftar})+3)/4,"
        f"MATCH(VALUE({teks}),{{1,2,3,4,5,6,7,8,9,10,11,12}},0))"
    )
    syarat = f"OR(Inputan!$J$51<1,{hari}<1,{hari}>31,{tahun}<1900,{tahun}>9999)"
    return f'IFERROR(IF({syarat},"",{rumus_tanggal(tahun, bulan)}),"")'


def tabel_angsuran():
    perubahan = {}
    for ke, b in enumerate(BARIS_ANGSURAN, start=1):
        aktif = f"{ke}<=Inputan!$J$51"
        if ke == 1:
            tanggal = rumus_jatuh_tempo_pertama()
        else:
            lanjut = rumus_tanggal("YEAR($Y$7)", f"MONTH($Y$7)+{ke - 1}")
            tanggal = f'IF(OR($Y$7="",NOT({aktif})),"",{lanjut})'
        perubahan[f"Y{b}"] = rumus_tetap(tanggal)
        perubahan[f"AA{b}"] = rumus_tetap(f'IF(OR(Y{b}="",Z{b}=""),0,Z{b}-Y{b})')
        perubahan[f"AB{b}"] = rumus_tetap(f"IF({aktif},Inputan!$K$52,0)")
    return perubahan


def rapikan_rumus(nama, xml):
    perubahan = {ref: ganti_rumus(f"{nama}!{ref}", *p) for ref, p in PERBAIKAN_RUMUS.get(nama, {}).items()}
    style_baru = {}
    if nama == "Inputan":
        for b in (45, 46, 47, 48, 49, 50, 52):
            perubahan[f"R{b}"] = ganti_rumus(f"R{b}", f'TEXT(K{b},"0.00")', rumus_ribuan(f"K{b}"))
    elif nama == "SPSB_Baru":
        perubahan["O4"] = rumus_tetap('" /SPSB/MSN/"&YEAR(Inputan!J8)')
    elif nama == "Kwitansi":
        perubahan.update(tabel_angsuran())
        style = re.search(r'<c r="Y7"[^>]*\bs="(\d+)"', xml)
        if not style:
            sys.exit("Sel Kwitansi!Y7 tidak ditemukan.")
        style_baru = {f"Y{b}": style.group(1) for b in BARIS_ANGSURAN}
    return ubah_sel(xml, perubahan, style_baru) if perubahan else xml


def format_tanggal_bast(xml, styles):
    """Memberi kode bahasa Indonesia pada format tanggal BPKB dan faktur."""
    lama, baru, kode = FORMAT_TANGGAL_BAST
    blok = re.search(r'(<cellXfs count=")(\d+)(">)(.*?)(</cellXfs>)', styles, re.S)
    xfs = re.findall(r"<xf\b[^>]*?(?:/>|>.*?</xf>)", blok.group(4), re.S)
    if len(xfs) != int(blok.group(2)) or f'numFmtId="{baru}"' in styles:
        sys.exit("Daftar style workbook tidak sesuai harapan.")
    peta, tambahan = {}, []
    for ref in ("J20", "J22"):
        m = re.search(r'<c r="%s"([^>]*?)\bs="(\d+)"' % ref, xml)
        if not m or f'numFmtId="{lama}"' not in xfs[int(m.group(2))]:
            sys.exit(f"Format BAST_BPKB!{ref} tidak sesuai harapan.")
        asal = m.group(2)
        if asal not in peta:
            peta[asal] = len(xfs) + len(tambahan)
            tambahan.append(xfs[int(asal)].replace(f'numFmtId="{lama}"', f'numFmtId="{baru}"'))
        xml = xml.replace(m.group(0), f'<c r="{ref}"{m.group(1)}s="{peta[asal]}"')
    styles = (
        styles[: blok.start()]
        + f"{blok.group(1)}{len(xfs) + len(tambahan)}{blok.group(3)}{blok.group(4)}{''.join(tambahan)}{blok.group(5)}"
        + styles[blok.end():]
    )
    styles = re.sub(r'<numFmts count="(\d+)">', lambda m: f'<numFmts count="{int(m.group(1)) + 1}">', styles)
    return xml, styles.replace("</numFmts>", f'<numFmt numFmtId="{baru}" formatCode="{kode}"/></numFmts>')


def kosongkan_kotak_teks(parts, sheet):
    rels = parts.get(sheet.replace("worksheets/", "worksheets/_rels/") + ".rels", b"").decode("utf-8")
    for target in re.findall(r'Target="\.\./(drawings/[^"]+)"', rels):
        path = "xl/" + target
        xml = parts[path].decode("utf-8")
        xml = re.sub(r"<a:r>(?:<a:rPr([^>]*?)/>)?<a:t>.*?</a:t></a:r>", r"<a:endParaRPr\1/>", xml, flags=re.S)
        if "<a:t>" in xml:
            sys.exit("Teks di kotak teks Persetujuan_SB tidak dapat dikosongkan.")
        parts[path] = xml.encode("utf-8")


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
    nama_sheet = {
        path_sheet(parts, nama): nama
        for nama in ("Inputan", "Kwitansi", "Persetujuan_SB", "SPSB_Baru", "BAST_BPKB", "Kw_kosong")
    }
    sheets = {}
    for n, b in parts.items():
        if not re.fullmatch(r"xl/worksheets/sheet\d+\.xml", n):
            continue
        nama = nama_sheet.get(n)
        xml = b.decode("utf-8")
        if n == inputan:
            xml = bersihkan_sheet(xml, SEL_ISIAN)
        else:
            xml = bersihkan_sheet(xml, SEL_CONTOH.get(nama, set()), wajib=False)
        sheets[n] = rapikan_rumus(nama, xml)

    bast = path_sheet(parts, "BAST_BPKB")
    sheets[bast], styles = format_tanggal_bast(sheets[bast], parts["xl/styles.xml"].decode("utf-8"))
    parts["xl/styles.xml"] = styles.encode("utf-8")
    kosongkan_kotak_teks(parts, path_sheet(parts, "Persetujuan_SB"))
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
    rels = re.sub(r'<Relationship [^>]*(?:externalLinks/|calcChain\.xml)[^>]*/>', "", rels)
    parts["xl/_rels/workbook.xml.rels"] = rels.encode("utf-8")
    ct = parts["[Content_Types].xml"].decode("utf-8")
    ct = re.sub(r'<Override [^>]*/xl/(?:externalLinks/|calcChain\.xml)[^>]*/>', "", ct)
    parts["[Content_Types].xml"] = ct.encode("utf-8")

    tujuan.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(tujuan, "w", zipfile.ZIP_DEFLATED) as z:
        for n, b in parts.items():
            if not n.startswith("xl/externalLinks/") and n != "xl/calcChain.xml":
                z.writestr(n, b)
    print(f"Template dibuat: {tujuan}")

    default = tujuan.parent / "default-surat-pk.json"
    if not default.exists():
        default.write_text(json.dumps(DEFAULT_KLIEN, indent=2) + "\n", encoding="utf-8")
        print(f"Default klien dibuat: {default}")


if __name__ == "__main__":
    main()
