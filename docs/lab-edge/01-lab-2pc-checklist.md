# Checklist lab Fase 1–2 — 2 PC LAN + HP

> **Phase:** 19.1 · **Sumber:** EDGE §6.1–§6.4  
> **Tujuan:** uji sync CORE ↔ EDGE di LAN sebelum bayar/operasi VPS & Cloudflare.  
> **Out of scope:** VPS/Cloudflare (19.2); VPN multi-cabang (19.3); vendor final.

Centang saat menjalankan lab. Isi kolom **Catatan** dengan IP / hasil aktual.

---

## 0. Peran mesin (lab)

| Peran | Mesin tipikal blueprint | Alternatif lab 2 PC |
| --- | --- | --- |
| **CORE** | MacBook (PC Core) | PC-A: CORE (+ nanti juga peran HQ/buyer) |
| **EDGE** | Windows (PC Edge) | PC-B: EDGE (simulasi “VPS” lokal) |
| **HP** | Satu Wi‑Fi yang sama | Browser ke UI Edge via IP PC-B |

Jalur A (VPN Core multi-cabang) **tidak** digabung di lab ini — lihat §6.1 / dokumen 03.

---

## Fase 1 — 2 PC / LAN (wajib)

### A. Jaringan

- [ ] Satu Wi‑Fi/LAN (hindari **guest AP** dengan client isolation)
- [ ] Catat IP mesin EDGE: `________________` (contoh `192.168.x.y`)
- [ ] Ping CORE ↔ EDGE sukses
- [ ] Firewall mesin EDGE: izinkan inbound **8090** (API) dan **5174** (UI lab) dari LAN
- [ ] Di CORE → Pengaturan → Jadwal Otomatisasi: **URL Edge (base)** = `http://IP-EDGE:8090` — **bukan** `localhost` / `127.0.0.1`
- [ ] API key CORE = `EDGE_API_KEY` di mesin EDGE (sama string)

### B. Software — mesin CORE

- [ ] JDK + Maven + Postgres CORE + Node (UI CORE)
- [ ] CORE API up (`http://localhost:8080`)
- [ ] CORE UI up (`http://localhost:5173`)
- [ ] Jam OS wajar (lebih baik sinkron NTP)

### C. Software — mesin EDGE

- [ ] JDK + Maven + Postgres **EDGE terpisah** + Node (UI EDGE)
- [ ] EDGE API up (`http://IP-EDGE:8090` dari mesin CORE)
- [ ] EDGE UI up (`http://IP-EDGE:5174`)
- [ ] Jam OS / NTP → target **WIB** (§6.4 / §1.3.1)
- [ ] (Opsional wajah) `npm run download-face-models` di `edge/frontend`

### D. Data lab minimal + alur sync

- [ ] 1 user CORE: **Akses Edge = ON** + grant menu `EDGE_*` yang diuji
- [ ] Manual **Push User** (Jadwal Otomatisasi / Jalankan sekarang)
- [ ] Login di UI EDGE (mesin EDGE / browser Windows) sukses
- [ ] Gate **wajah** lulus (enroll/verify hari ini WIB)
- [ ] Satu aksi lapangan (Absensi / BAP draft→complete / Collector — pilih satu)
- [ ] Di CORE: **Tarik sekarang** / pull → data masuk
- [ ] (Opsional) 1 pending otorisasi → poll Edge ~**10 dtk** terlihat

### E. Smoke bridge cepat (opsional CLI)

Dari mesin CORE (ganti IP + key):

```bash
curl -sS -H "X-Edge-Api-Key: <KEY>" http://IP-EDGE:8090/api/core/health
curl -sS -X POST -H "X-Edge-Api-Key: <KEY>" http://IP-EDGE:8090/api/core/ping
```

- [ ] Health/ping 200; key salah → 401 pesan Indonesia

**Fase 1 hijau?** [ ] Ya · Catatan: ________________________________

---

## Fase 2 — HP di LAN yang sama

### A. Akses UI Edge dari HP

- [ ] HP satu Wi‑Fi dengan kedua PC
- [ ] Buka `http://IP-EDGE:5174` (UI) — catat hasil: ________
- [ ] Login user Edge yang sudah di-push

### B. Kamera + GPS nyata

- [ ] Izin kamera + lokasi di browser HP
- [ ] Uji wajah / absen / fitur yang butuh kamera
- [ ] Uji lokasi (GPS) bila modul terkait

### C. Peringatan HTTP insecure origin (§6.4)

Browser sering **blok** `getUserMedia` / lokasi pada `http://IP` (bukan HTTPS, bukan localhost).

Urutan aman lab:

1. Uji wajah dulu di browser mesin EDGE (`http://localhost:5174`)
2. HP menyusul dengan trik lab (flag Chrome *insecure origin as secure*, atau HTTPS lokal `mkcert`)
3. Produksi = HTTPS lewat Cloudflare (19.2)

- [ ] Tim paham batasan HTTP di HP; catatan trik yang dipakai: ________

**Fase 2 hijau?** [ ] Ya · Catatan: ________________________________

---

## Cek balik spek

| Item | EDGE |
| --- | --- |
| Dua jalur tidak digabung | §6.1 |
| Fase lab 1–2 sebelum VPS/CF | §6.3 |
| Checklist 2 laptop + HP | §6.4 |
| Core tidak expose port publik | §0.1 / §6.1 |

**Ditandatangani smoke dokumen:** `scripts/smoke-19.1.sh`  
**Tanggal checklist dibuat:** 2026-11-21
