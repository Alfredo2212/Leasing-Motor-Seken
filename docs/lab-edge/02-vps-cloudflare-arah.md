# Arah deploy Edge — VPS / PC-as-VPS + Cloudflare

> **Phase:** 19.2 · **Sumber:** EDGE §6.5–§6.7 · **Prasyarat:** 19.1 (Fase 1–2 hijau)  
> **Sifat:** arah ops + checklist — **bukan** lock vendor/domain/port final (§6.7 tetap open).  
> **DoD spek:** CORE pull lewat URL Edge yang aman (API key); **CORE tidak** expose port publik.

---

## 1. Putusan arah (selaras §6.1 / §6.5)

| Item | Arah |
| --- | --- |
| Apa yang di-deploy publik | **EDGE saja** (API + UI + Postgres Edge + upload/wajah) |
| CORE | Tetap di kantor / mesin buyer; **inbound publik ditutup**; hanya **outbound** HTTPS + API key ke Edge |
| Cloudflare | Front door **Edge saja**: DNS, HTTPS, sembunyikan IP, WAF/rate limit dasar. Bukan hosting Spring |
| Plan CF MVP | Free biasanya cukup |
| Vendor VPS | **Open** (§6.7). Rekomendasi nanti: **DigitalOcean**. Lab sekarang: PC-as-VPS OK |
| Domain | **Open** — isi saat akun CF + zona siap |
| Port final | **Open** — default monorepo di README lab-edge; produksi boleh beda di belakang CF |

**Jangan:** port-forward CORE “asal pakai Cloudflare”. Cloudflare ≠ pengganti Edge.

---

## 2. Topologi lab sekarang (2 PC — sebelum sewa DO)

Sesuai rencana uji lokal sebelum DigitalOcean:

```text
PC-B  = “VPS” lab          → jalankan EDGE (API 8090 + UI 5174 + Postgres Edge)
PC-A  = HQ + buyer CORE    → jalankan CORE (+ nanti artefak HQ); outbound ke PC-B
HP    = lapangan           → UI Edge (LAN dulu; nanti HTTPS CF)
```

| Langkah lab 2 PC | Status template |
| --- | --- |
| PC-B EDGE up; firewall hanya LAN / port yang dibutuhkan | [ ] |
| PC-A CORE: URL Edge = `http://IP-PC-B:8090` + API key sama | [ ] |
| Push User → login Edge → 1 aksi → Tarik sekarang | [ ] |
| Pastikan PC-A **tidak** buka 8080/5173 ke internet | [ ] |

Ini **bukan** produksi. Setelah hijau, naik ke §3 (VPS nyata) lalu §4 (Cloudflare).

---

## 3. Fase 3 — Edge di VPS (arah, vendor open)

Kapan: setelah Fase 1–2 hijau (§6.3 / §6.5).

| Item | Arah MVP |
| --- | --- |
| Spek kasar | 1 vCPU / 1–2 GB RAM (concurrent ≤ 5) |
| Isi VPS | Edge only — Docker atau proses langsung; **bukan** cPanel |
| Rekomendasi vendor (belum lock) | DigitalOcean Droplet / setara budget |
| DB | Postgres **Edge** di VPS (terpisah dari CORE) |
| NTP | Jam VPS → **WIB** |
| CORE Pengaturan | URL sementara `http(s)://IP-atau-hostname-VPS:...` + API key sama |
| Uji | Outbound CORE → Edge lewat internet; pull/push sukses |

Checklist singkat:

- [ ] VPS/PC provisioned; Edge boot; health `/api/health` hidup
- [ ] `/api/core/health` + `/api/core/ping` dengan `X-Edge-Api-Key`
- [ ] CORE URL diganti ke host VPS; Push + Tarik hijau
- [ ] CORE tetap tanpa port publik

---

## 4. Fase 4 — Cloudflare di depan Edge (arah)

| Item | Arah |
| --- | --- |
| DNS | A/CNAME ke origin Edge (VPS); **proxy oranye** |
| TLS | HTTPS di hostname publik |
| CORE URL | Ganti ke `https://<hostname-cf>/...` (base yang sama dipakai bridge) |
| Origin lock (ideal, menyusul) | VPS hanya terima traffic Cloudflare / tunnel |
| Cookie Edge produksi | `EDGE_COOKIE_SECURE=true` (HTTPS) |
| Kamera/GPS HP | Origin HTTPS → hilangkan blok insecure HTTP lab |

Checklist singkat:

- [ ] Domain + zona CF (isi saat siap): `________________`
- [ ] Proxy oranye → origin Edge
- [ ] CORE URL = HTTPS hostname CF + API key
- [ ] Uji login Edge dari HP lewat HTTPS; wajah/GPS
- [ ] Rate limit / WAF dasar login+upload (opsional Free)

---

## 5. Open infra (§6.7) — sengaja belum dikunci

| No | Item | Status di dokumen ini |
| -- | --- | --- |
| 1 | Vendor & ukuran VPS pasti | Open — rekomendasi DO, lab = 2 PC |
| 2 | Nama domain + zona Cloudflare | Open — placeholder |
| 3 | Port pasti lab/prod | Open — default 8090/5174 disebut sebagai acuan monorepo |
| 4 | Runbook klik MikroTik | → 19.3 |
| 5 | SPA Edge deploy terpisah vs monorepo | Belum dikunci (§99) |

---

## Cek balik spek

| Item | EDGE |
| --- | --- |
| VPS & Cloudflare arah | §6.5 |
| Open vendor/domain/port | §6.7 |
| Core outbound only | §0.1 / §6.1 |
| Urutan lab → VPS → CF | §6.3 |

**Ditandatangani smoke dokumen:** `scripts/smoke-19.2.sh`  
**Tanggal:** 2026-11-21
