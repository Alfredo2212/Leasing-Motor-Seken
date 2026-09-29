# UI Look & Feel — keputusan terkunci

> Dokumen tipis: token + aturan elemen + urutan polish.  
> Spec visual per layar = **screenshot di chat**, bukan wireframe di MD.  
> Update terakhir: 29 September 2026

## Prinsip

- Desktop only (mobile belum wajib)
- Mirip screenshot (layout, hierarki, warna, spacing)
- Stack: **Ant Design 5** + theme token bersama
- Teks UI / pesan: **Bahasa Indonesia**
- Auth & API: jangan diubah saat `[UI polish]` kecuali field UI sudah tersedia di backend

## Token (sumber: `frontend/src/theme/motokreditTheme.ts`)

| Token | Nilai |
|-------|--------|
| Primary | `#1967D2` |
| Navy | `#002D62` / deep `#001A3A` |
| Accent (logo “Kredit”) | `#5BA3F0` |
| Font | Plus Jakarta Sans |
| Radius kartu | 16px |

CSS mirror: `frontend/src/styles/global.css` (`--mk-*`).

## Login — keputusan elemen (29 Sep 2026)

| Elemen | Keputusan |
|--------|-----------|
| Login Akun Perusahaan | **Skip** (tidak ditampilkan) |
| Lupa password? | Pesan **Hubungi Administrator** (belum ada flow reset) |
| Ingat saya | **UI saja** (belum persist) |
| Bahasa Indonesia | **Dekoratif** |
| Footer (Privasi / Syarat / Bantuan) | **Dekoratif** |
| Hero foto | Placeholder `public/images/login-hero.jpg` (boleh diganti asset final) |

## Urutan polish berikutnya

1. Login ✅ (sesi ini)
2. AppShell (sidebar / header) — pakai token yang sama
3. Satu page CRUD sebagai pola (mis. Nasabah)
4. Page lain mengikuti pola

## Asset

| Asset | Path / status |
|-------|----------------|
| Hero login | `frontend/public/images/login-hero.jpg` (placeholder) |
| Logo | Inline SVG di `LoginPage` (sementara) |
