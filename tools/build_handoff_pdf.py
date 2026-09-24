#!/usr/bin/env python3
"""
Bangun dokumen handoff atasan dari 2 sumber kebenaran:
  - OVERVIEW-MVP-STATUS.md
  - BLUEPRINT-SISTEM-KREDIT.md

PDF/MD hasil generate = cuplikan verbatim. Jangan edit hasil; edit sumber lalu regenerate.
"""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OVERVIEW_PATH = ROOT / "OVERVIEW-MVP-STATUS.md"
BLUEPRINT_PATH = ROOT / "BLUEPRINT-SISTEM-KREDIT.md"
OUT_MD = ROOT / "MVP-HANDOFF-ATASAN-v0.18.md"
OUT_PDF = ROOT / "MVP-HANDOFF-ATASAN-v0.18.pdf"
CSS_PATH = ROOT / "tools" / "handoff.css"

VERSION = "v0.18"


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def split_by_heading(text: str, level: int = 2) -> list[tuple[str, str]]:
    """Split markdown into (heading_line, body) where heading is ## or ### etc."""
    prefix = "#" * level + " "
    lines = text.splitlines()
    sections: list[tuple[str, str]] = []
    current_h: str | None = None
    buf: list[str] = []
    for line in lines:
        if line.startswith(prefix) and not line.startswith("#" * (level + 1) + " "):
            if current_h is not None:
                sections.append((current_h, "\n".join(buf).rstrip() + "\n"))
            current_h = line
            buf = []
        else:
            if current_h is not None:
                buf.append(line)
            # preamble before first heading ignored for level splits of body
    if current_h is not None:
        sections.append((current_h, "\n".join(buf).rstrip() + "\n"))
    return sections


def get_section(text: str, heading_startswith: str, level: int = 2) -> str:
    for h, body in split_by_heading(text, level):
        if h.startswith(heading_startswith) or h[level + 1 :].startswith(
            heading_startswith.lstrip("#").strip()
        ):
            return f"{h}\n\n{body}".rstrip() + "\n"
        # also match by title without hashes
        title = h.lstrip("#").strip()
        key = heading_startswith.lstrip("#").strip()
        if title.startswith(key) or key in title[: len(key) + 20]:
            if title.startswith(key) or re.match(
                rf"^{re.escape(key)}(\s|$)", title
            ):
                return f"{h}\n\n{body}".rstrip() + "\n"
    # fallback: find line that equals/starts with heading
    lines = text.splitlines()
    start = None
    heading_line = None
    for i, line in enumerate(lines):
        stripped = line.lstrip("#").strip()
        key = heading_startswith.lstrip("#").strip()
        if line.startswith("#") and (
            stripped == key or stripped.startswith(key + " ") or stripped.startswith(key)
        ):
            # prefer exact-ish match on section numbers like "5.8 "
            if key[0].isdigit():
                if not (stripped == key or stripped.startswith(key)):
                    continue
            start = i
            heading_line = line
            break
    if start is None:
        raise KeyError(f"Section not found: {heading_startswith}")
    # end at next heading of same or higher level
    level_found = len(heading_line) - len(heading_line.lstrip("#"))
    end = len(lines)
    for j in range(start + 1, len(lines)):
        if lines[j].startswith("#"):
            lvl = len(lines[j]) - len(lines[j].lstrip("#"))
            if lvl <= level_found and lines[j].lstrip("#").startswith(" "):
                end = j
                break
    return "\n".join(lines[start:end]).rstrip() + "\n"


def get_overview_section(ov: str, title: str) -> str:
    return get_section(ov, title, level=2)


def filter_table_rows(section: str, keywords: list[str]) -> str:
    """Keep header separator + rows whose cells match any keyword (case-insensitive)."""
    lines = section.splitlines()
    out: list[str] = []
    # keep heading + intro until first table
    i = 0
    while i < len(lines) and not lines[i].startswith("|"):
        out.append(lines[i])
        i += 1
    if i >= len(lines):
        return section  # no table — return whole (caller shouldn't filter)
    # header + separator
    header_block: list[str] = []
    while i < len(lines) and lines[i].startswith("|"):
        header_block.append(lines[i])
        i += 1
        if len(header_block) >= 2 and re.match(r"^\|[\s\-:|]+\|$", header_block[-1].replace(" ", "")):
            break
        # also break after 2 lines typical header+sep
        if len(header_block) == 2 and "---" in header_block[1]:
            break
    out.extend(header_block)
    keys = [k.lower() for k in keywords]
    matched = 0
    while i < len(lines):
        line = lines[i]
        if line.startswith("|"):
            low = line.lower()
            if any(k in low for k in keys):
                out.append(line)
                matched += 1
            i += 1
            continue
        # after table: stop (don't pull unrelated paragraphs unless no match yet)
        break
    if matched == 0:
        return (
            "\n".join(out[:2]).rstrip()
            + "\n\n> _(Tidak ada baris overview spesifik modul ini di tabel sumber — lihat Ringkasan.)_\n"
        )
    return "\n".join(out).rstrip() + "\n"


def filter_bullet_block(section: str, keywords: list[str]) -> str:
    lines = section.splitlines()
    out: list[str] = []
    keys = [k.lower() for k in keywords]
    # keep heading
    if lines and lines[0].startswith("#"):
        out.append(lines[0])
        out.append("")
        body = lines[1:]
    else:
        body = lines
    for line in body:
        if re.match(r"^(\s*[-*]|\s*\d+\.)\s+", line) or line.strip().startswith("|"):
            if any(k in line.lower() for k in keys):
                out.append(line)
        elif line.startswith("```"):
            # skip code fences in filtered mode unless keywords in fence — rare
            continue
    if len(out) <= 2:
        return (
            (out[0] + "\n\n" if out else "")
            + "> _(Tidak ada poin overview spesifik modul ini — lihat Ringkasan.)_\n"
        )
    return "\n".join(out).rstrip() + "\n"


def extract_alur_snippets(ov: str, keywords: list[str]) -> str:
    """From Alur besar: keep matching fence lines + paragraphs/bullets (verbatim)."""
    sec = get_overview_section(ov, "Alur besar (happy path)")
    lines = sec.splitlines()
    keys = [k.lower() for k in keywords]
    out: list[str] = ["### Cuplikan alur (Overview)", ""]
    in_fence = False
    matched_fence: list[str] = []
    for line in lines:
        if line.startswith("```"):
            if not in_fence:
                in_fence = True
                matched_fence = []
            else:
                if matched_fence:
                    out.append("```")
                    out.extend(matched_fence)
                    out.append("```")
                    out.append("")
                in_fence = False
            continue
        if in_fence:
            if any(k in line.lower() for k in keys):
                matched_fence.append(line)
            continue
        if any(k in line.lower() for k in keys):
            out.append(line)
    if len(out) <= 2:
        return "> _(Tidak ada cuplikan alur spesifik — lihat Ringkasan.)_\n"
    return "\n".join(out).rstrip() + "\n"


def extract_keputusan_rows(bp: str, keywords: list[str]) -> str:
    sec = get_section(bp, "0. Keputusan yang sudah dikunci", level=2)
    # only the main table (before ### Catatan)
    if "### Catatan" in sec:
        sec = sec.split("### Catatan", 1)[0]
    return (
        "### Keputusan terkunci terkait (Blueprint §0 — cuplikan baris)\n\n"
        + filter_table_rows(sec, keywords)
    )


def extract_menu_rows(bp: str, keywords: list[str]) -> str:
    sec = get_section(bp, "7.3 Mapping label", level=3)
    return (
        "### Mapping menu (Blueprint §7.3 — cuplikan baris)\n\n"
        + filter_table_rows(sec, keywords)
    )


def source_banner(src: str) -> str:
    return f"> **Sumber:** `{src}` — cuplikan verbatim, jangan dianggap keputusan baru.\n\n"


def chapter(
    title: str,
    overview_parts: list[str],
    blueprint_parts: list[str],
) -> str:
    blocks = [
        f"# Modul: {title}\n",
        "## Overview\n",
        source_banner("OVERVIEW-MVP-STATUS.md"),
        *overview_parts,
        "\n---\n",
        "## Detail teknis\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        *blueprint_parts,
        "\n\\newpage\n",
    ]
    return "\n".join(blocks)


MODULES: list[dict] = [
    {
        "title": "Setting & Akses (User, Menu, HAK, Limit, Penomoran)",
        "ov_keys": [
            "setting",
            "penomoran",
            "hak",
            "limit",
            "user",
            "session",
            "sa",
            "admin",
            "menu",
            "phase 1",
            "foundation",
            "{kode}",
            "{prefix}",
            "setting_penomoran",
        ],
        "bp_sections": [
            ("5.1a Pengaturan Penomoran", 3),
            ("5.2 User & akses", 3),
            ("12.9 Pengaturan Penomoran", 3),
        ],
        "bp_keys_keputusan": [
            "hak",
            "limit",
            "menu",
            "penomoran",
            "session",
            "sa",
            "akses",
            "nomor kontrak",
            "rekening kredit",
            "prefix",
            "otorisasi",
        ],
        "bp_keys_menu": ["setting", "penomoran", "user", "limit", "aktifkan"],
    },
    {
        "title": "Master Data",
        "ov_keys": ["master", "phase 1", "pusat", "produk", "bank"],
        "bp_sections": [("5.1 Master data dasar", 3)],
        "bp_keys_keputusan": ["cabang", "pusat", "master", "wilayah"],
        "bp_keys_menu": ["master"],
    },
    {
        "title": "Nasabah",
        "ov_keys": ["nasabah", "perorangan", "phase 2", "wizard"],
        "bp_sections": [
            ("5.3 Nasabah", 3),
            ("12.1 Input nasabah", 3),
        ],
        "bp_keys_keputusan": ["nasabah", "perorangan", "alamat", "badan usaha", "wizard"],
        "bp_keys_menu": ["nasabah"],
    },
    {
        "title": "Kredit",
        "ov_keys": [
            "kredit",
            "kontrak",
            "plafon",
            "flat",
            "phase 3",
            "active",
            "ditolak",
            "draft",
        ],
        "bp_sections": [
            ("5.5 Input data kredit", 3),
            ("12.2 Input data kredit", 3),
        ],
        "bp_keys_keputusan": [
            "kredit",
            "kontrak",
            "flat",
            "bunga",
            "tenor",
            "ltv",
            "admin",
            "provisi",
            "status setelah",
            "preview jadwal",
            "rekening kredit",
            "nomor kontrak",
        ],
        "bp_keys_menu": ["kredit", "dropping"],
    },
    {
        "title": "Dropping & Otorisasi",
        "ov_keys": [
            "dropping",
            "otorisasi",
            "otor",
            "assignee",
            "revisi",
            "setuju",
            "tolak",
            "hak",
            "minta otorisasi",
        ],
        "bp_sections": [
            ("5.6 Otorisasi", 3),
            ("12.6 Otorisasi", 3),
        ],
        "bp_keys_keputusan": [
            "otorisasi",
            "dropping",
            "hak",
            "revisi",
            "assignee",
            "self-authorize",
            "window",
        ],
        "bp_keys_menu": ["dropping", "otorisasi", "inbox", "outbox"],
    },
    {
        "title": "Agunan",
        "ov_keys": ["agunan", "gps", "taksasi", "1 kredit", "n:n"],
        "bp_sections": [
            ("5.4 Kendaraan / agunan", 3),
            ("12.3 Input agunan", 3),
        ],
        "bp_keys_keputusan": ["agunan", "gps", "foto", "ltv", "kardinalitas"],
        "bp_keys_menu": ["agunan"],
    },
    {
        "title": "Jadwal Angsuran",
        "ov_keys": [
            "jadwal",
            "anniversary",
            "clamp",
            "jt",
            "angsuran",
            "flat",
            "denda",
            "auto debet",
            "eod",
            "4b",
        ],
        "bp_sections": [
            ("5.7 Jadwal angsuran", 3),
            ("12.7 Jadwal angsuran", 3),
        ],
        "bp_keys_keputusan": [
            "jadwal",
            "anniversary",
            "clamp",
            "tanggal jatuh",
            "alokasi",
            "denda",
            "pembulatan",
            "preview",
        ],
        "bp_keys_menu": ["jadwal"],
    },
    {
        "title": "Teller",
        "ov_keys": [
            "teller",
            "setoran",
            "reversal",
            "rekening kredit",
            "saldo",
            "4a",
            "tunai",
            "transfer",
            "overlimit",
            "limit_teller",
            "limit_reversal",
            "otor_teller",
            "otor_reversal",
            "teller_setoran",
            "teller_reversal",
        ],
        "bp_sections": [
            ("5.8 Payment / Teller", 3),
            ("12.8 Teller", 3),
        ],
        "bp_keys_keputusan": [
            "teller",
            "setoran",
            "reversal",
            "saldo",
            "overlimit",
            "limit",
            "tunai",
            "transfer",
            "coa teller",
            "pelunasan",
            "rekening kredit",
        ],
        "bp_keys_menu": ["teller", "setoran", "reversal"],
    },
    {
        "title": "Collection",
        "ov_keys": ["collection", "jto", "dpd", "ptp", "phase 5"],
        "bp_sections": [("5.9 Collection", 3)],
        "bp_keys_keputusan": ["collection"],
        "bp_keys_menu": ["collection"],
    },
    {
        "title": "Pembukuan (Accounting)",
        "ov_keys": ["pembukuan", "accounting", "jurnal", "coa", "gl", "phase 6"],
        "bp_sections": [("5.10 Accounting", 3)],
        "bp_keys_keputusan": ["accounting", "coa", "laporan", "loan_disbursed"],
        "bp_keys_menu": ["pembukuan"],
    },
]


def build_module_overview(ov: str, keys: list[str]) -> list[str]:
    parts: list[str] = []
    parts.append(extract_alur_snippets(ov, keys))
    parts.append("")
    # Progress row
    prog = get_overview_section(ov, "Progress per phase")
    parts.append("### Status phase (Overview — cuplikan baris)\n")
    parts.append(filter_table_rows(prog, keys))
    parts.append("")
    # Brand/stack rows if any
    brand = get_overview_section(ov, "Brand & stack")
    filtered_brand = filter_table_rows(brand, keys)
    if "Tidak ada baris" not in filtered_brand:
        parts.append("### Brand & stack terkait (Overview)\n")
        parts.append(filtered_brand)
        parts.append("")
    # In vs Out
    inv = get_overview_section(ov, "In vs Out")
    parts.append("### In vs Out terkait (Overview — cuplikan baris)\n")
    parts.append(filter_table_rows(inv, keys))
    parts.append("")
    # Keputusan kunci
    kep = get_overview_section(ov, "Keputusan kunci")
    parts.append("### Keputusan kunci terkait (Overview — cuplikan poin)\n")
    parts.append(filter_bullet_block(kep, keys))
    parts.append("")
    # Salah arah
    salah = get_overview_section(ov, "Salah arah")
    parts.append("### Salah arah terkait (Overview — cuplikan baris)\n")
    parts.append(filter_table_rows(salah, keys))
    return parts


def build_module_blueprint(bp: str, mod: dict) -> list[str]:
    parts: list[str] = []
    parts.append(extract_keputusan_rows(bp, mod["bp_keys_keputusan"]))
    parts.append("")
    parts.append(extract_menu_rows(bp, mod["bp_keys_menu"]))
    parts.append("")
    for title, level in mod["bp_sections"]:
        parts.append(get_section(bp, title, level=level))
        parts.append("")
    return parts


def blueprint_preamble(bp: str) -> str:
    """Header meta blueprint (sebelum §0) — verbatim."""
    lines = bp.splitlines()
    out: list[str] = []
    for line in lines:
        if line.startswith("## 0."):
            break
        out.append(line)
    return "\n".join(out).rstrip() + "\n"


def build_cover(ov: str, bp: str) -> str:
    blocks = [
        f"# MotoKredit — Handoff MVP untuk Atasan ({VERSION})\n",
        "> Dokumen ini **dihasilkan otomatis** dari dua sumber kebenaran:\n"
        "> 1. `OVERVIEW-MVP-STATUS.md`\n"
        "> 2. `BLUEPRINT-SISTEM-KREDIT.md`\n"
        ">\n"
        "> Susunan: **Ringkasan lengkap** → **per modul** (Overview dulu, Detail di bawah) → **lampiran sisa section**.\n"
        "> Semua heading H2/H3 dari kedua sumber wajib ikut. Jika bentrok dengan chat/PDF lama: **abaikan**.\n",
        "\\newpage\n",
        "# Ringkasan (Overview — lengkap)\n",
        source_banner("OVERVIEW-MVP-STATUS.md"),
        get_overview_section(ov, "Posisi sekarang"),
        "\n---\n",
        get_overview_section(ov, "Brand & stack"),
        "\n---\n",
        get_overview_section(ov, "Alur besar (happy path)"),
        "\n---\n",
        get_overview_section(ov, "Progress per phase"),
        "\n---\n",
        get_overview_section(ov, "Checklist cepat Phase 1"),
        "\n---\n",
        get_overview_section(ov, "Sidebar (ringkas"),
        "\n---\n",
        get_overview_section(ov, "In vs Out"),
        "\n---\n",
        get_overview_section(ov, "Keputusan kunci"),
        "\n---\n",
        get_overview_section(ov, "Salah arah"),
        "\n---\n",
        get_overview_section(ov, "Modul vs phase"),
        "\n---\n",
        get_overview_section(ov, "Catatan update"),
        "\n\\newpage\n",
        "# Ringkasan Blueprint — meta, keputusan, visi, alur, scope, stack\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        blueprint_preamble(bp),
        "\n---\n",
        get_section(bp, "0. Keputusan yang sudah dikunci", level=2),
        "\n\\newpage\n",
        get_section(bp, "1. Visi MVP", level=2),
        "\n---\n",
        get_section(bp, "2. Alur bisnis MVP", level=2),
        "\n---\n",
        get_section(bp, "3. Scope MVP", level=2),
        "\n---\n",
        get_section(bp, "4. Stack teknologi", level=2),
        "\n\\newpage\n",
    ]
    return "\n".join(blocks)


def section5_intro(bp: str) -> str:
    """Teks antara ## 5 dan ### 5.1 (jika ada)."""
    after = bp.split("## 5. Modul MVP (ringkas)", 1)[1]
    intro = after.split("### 5.1 Master", 1)[0].strip()
    return "## 5. Modul MVP (ringkas)\n\n" + (intro + "\n" if intro else "")


def build_lampiran(ov: str, bp: str) -> str:
    blocks = [
        "# Lampiran A — Rumus flat & denda\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        get_section(bp, "13. Rumus flat", level=2),
        "\n\\newpage\n",
        "# Lampiran B — Skema database (logis)\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        get_section(bp, "6. Struktur database", level=2),
        "\n\\newpage\n",
        "# Lampiran C — Menu & IA lengkap\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        get_section(bp, "7. Struktur menu", level=2),
        "\n\\newpage\n",
        "# Lampiran D — Roadmap phase & sanity check\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        get_section(bp, "8. Roadmap phase", level=2),
        "\n---\n",
        get_section(bp, "14. Sanity check", level=2),
        "\n\\newpage\n",
        "# Lampiran E — Ditunda, open items, prinsip form, langkah kerja\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        section5_intro(bp),
        "\n> Katalog §5.1–§5.10 ada di bab **Modul** masing-masing.\n\n",
        get_section(bp, "5.11 Ditunda", level=3),
        "\n---\n",
        get_section(bp, "9. Yang sengaja belum dirinci", level=2),
        "\n---\n",
        get_section(bp, "10. Rencana pecah dokumen", level=2),
        "\n---\n",
        get_section(bp, "11. Langkah kerja segera", level=2),
        "\n---\n",
        "## 12. Katalog field form (draft v0.18)\n\n"
        "> §12.1–§12.3 / §12.6–§12.9 ada di bab **Modul**. Di bawah: §12.0 + §12.4 + §12.5.\n\n",
        get_section(bp, "12.0 Prinsip yang mengikat form", level=3),
        "\n---\n",
        get_section(bp, "12.4 Keputusan open items", level=3),
        "\n---\n",
        get_section(bp, "12.5 Masih bisa dibahas nanti", level=3),
        "\n\\newpage\n",
        "# Lampiran F — Riwayat revisi Blueprint\n",
        source_banner("BLUEPRINT-SISTEM-KREDIT.md"),
        get_section(bp, "Riwayat revisi", level=2),
    ]
    return "\n".join(blocks)


def assert_full_coverage(ho: str, ov: str, bp: str) -> None:
    """Gagal jika ada heading H2/H3 sumber yang tidak muncul di handoff."""
    misses: list[str] = []

    def collect(text: str, label: str, max_level: int = 3) -> None:
        for line in text.splitlines():
            m = re.match(r"^(#{1,6})\s+(.*)$", line)
            if not m:
                continue
            lvl = len(m.group(1))
            if lvl < 2 or lvl > max_level:
                continue
            title = m.group(2).strip()
            # heading line or bare title must appear
            if line in ho or title in ho:
                continue
            # parent containers that we rewrite with same title text
            if title.startswith("5. Modul MVP") and "## 5. Modul MVP (ringkas)" in ho:
                continue
            if title.startswith("12. Katalog field") and "## 12. Katalog field form" in ho:
                continue
            misses.append(f"{label}: {line}")

    collect(ov, "OVERVIEW")
    collect(bp, "BLUEPRINT")
    if misses:
        msg = "Coverage GAGAL — heading belum masuk handoff:\n- " + "\n- ".join(misses)
        raise SystemExit(msg)
    print(f"Coverage OK — semua H2/H3 overview+blueprint ada di handoff.")


def build_md() -> str:
    ov = read(OVERVIEW_PATH)
    bp = read(BLUEPRINT_PATH)
    parts = [build_cover(ov, bp)]
    for mod in MODULES:
        ov_parts = build_module_overview(ov, mod["ov_keys"])
        bp_parts = build_module_blueprint(bp, mod)
        parts.append(chapter(mod["title"], ov_parts, bp_parts))
    parts.append(build_lampiran(ov, bp))
    md = "\n".join(parts).replace(
        "\n\\newpage\n", '\n\n<div style="page-break-after: always;"></div>\n\n'
    )
    assert_full_coverage(md, ov, bp)
    return md


def write_css() -> None:
    CSS_PATH.write_text(
        """
@page { margin: 18mm 16mm; }
body {
  font-family: "Segoe UI", "Helvetica Neue", Arial, sans-serif;
  font-size: 10.5pt;
  line-height: 1.45;
  color: #1a1a1a;
}
h1 { font-size: 18pt; border-bottom: 2px solid #222; padding-bottom: 6px; margin-top: 0; }
h2 { font-size: 14pt; color: #111; margin-top: 1.4em; }
h3 { font-size: 12pt; color: #222; }
blockquote {
  background: #f5f5f5;
  border-left: 4px solid #444;
  margin: 0.8em 0;
  padding: 0.5em 0.8em;
  font-size: 9.5pt;
}
table { border-collapse: collapse; width: 100%; font-size: 9pt; margin: 0.6em 0 1em; }
th, td { border: 1px solid #ccc; padding: 4px 6px; vertical-align: top; }
th { background: #eee; }
code, pre { font-family: Consolas, "Courier New", monospace; font-size: 8.5pt; }
pre {
  background: #f7f7f7;
  border: 1px solid #ddd;
  padding: 8px;
  overflow-x: auto;
  white-space: pre-wrap;
}
hr { border: none; border-top: 1px solid #ddd; margin: 1.2em 0; }
""",
        encoding="utf-8",
    )


def render_pdf() -> None:
    write_css()
    cmd = [
        "npx",
        "--yes",
        "md-to-pdf",
        str(OUT_MD),
        "--stylesheet",
        str(CSS_PATH),
        "--pdf-options",
        '{"format":"A4","margin":{"top":"16mm","right":"14mm","bottom":"16mm","left":"14mm"},"printBackground":true}',
        "--document-title",
        f"MotoKredit MVP Handoff Atasan {VERSION}",
    ]
    print("Menjalankan:", " ".join(cmd))
    subprocess.run(cmd, cwd=str(ROOT), check=True, shell=(sys.platform == "win32"))
    # md-to-pdf writes next to md by default
    generated = OUT_MD.with_suffix(".pdf")
    if generated.exists() and generated != OUT_PDF:
        generated.replace(OUT_PDF)
    if not OUT_PDF.exists():
        raise SystemExit(f"PDF tidak terbentuk: {OUT_PDF}")


def main() -> None:
    md = build_md()
    OUT_MD.write_text(md, encoding="utf-8")
    print(f"MD ditulis: {OUT_MD} ({len(md)} chars)")
    render_pdf()
    print(f"PDF ditulis: {OUT_PDF} ({OUT_PDF.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
