# Arah VPN multi-cabang Core — MikroTik

> **Phase:** 19.3 · **Sumber:** EDGE §6.6 · Cabang multi-office  
> **Sifat:** runbook **arah jaringan** — bukan panduan klik vendor, bukan coding app.  
> **Jalur:** **A** (Core penuh antar kantor) — **terpisah** dari jalur **B** (Edge + Cloudflare).

---

## 1. Kapan dibutuhkan

- Cabang 2 butuh **CORE penuh** (teller, GL, master, laporan) — bukan hanya modul lapangan Edge.
- Kedua situs **wajib online**; tanpa internet tunnel putus → CB2 tidak sampai Core (§6.1).
- VPN **tidak** menggantikan Edge; Cloudflare/VPS Edge **tetap** ada untuk petugas HP.

```text
Cabang 1                         Internet                      Cabang 2
[LAN + PC Core] ── MikroTik ═══ tunnel VPN ═══ MikroTik ── [LAN user Core]
       │
       │  outbound HTTPS (jalur B — terpisah)
       ▼
  Cloudflare ──► VPS/PC Edge  ◄── HP petugas
```

---

## 2. Pola jaringan (MikroTik — arah)

| Item | Arah |
| --- | --- |
| Perangkat | MikroTik di tiap kantor (site-to-site) |
| Tunnel | WireGuard atau IPsec di MikroTik |
| Subnet LAN | **Berbeda** per cabang — contoh `192.168.1.0/24` vs `192.168.2.0/24` |
| Routing | Route saling mengarah ke subnet lawan lewat tunnel |
| Firewall | Izinkan hanya traffic app CORE yang dibutuhkan antar subnet; CORE **tetap** tidak dibuka ke internet publik |
| Latency | ≈ jalur ISP (bukan LAN satu gedung); biasanya cukup app kantor |

**Alternatif cepat (beberapa PC saja, tanpa 2 MikroTik):** ZeroTier di tiap PC — disebut di §6.6; preferensi proyek = **MikroTik** untuk kantor.

---

## 3. Checklist setting jaringan (bukan klik UI)

Isi saat implementasi ops di lapangan:

- [ ] Subnet CB1: `________________` · Subnet CB2: `________________`
- [ ] Tunnel hidup (peer up); ping host CORE dari PC CB2 sukses
- [ ] PC CB2 buka UI/API CORE lewat IP LAN CB1 (bukan lewat internet publik)
- [ ] Tidak ada port-forward CORE ke WAN
- [ ] Jalur Edge (URL CF / VPS) dari CORE tetap outbound terpisah — uji Push/Tarik tidak bergantung VPN cabang
- [ ] Fail-case dicatat: putus ISP → CB2 offline dari CORE (diharapkan)

Detail klik WinBox/RouterOS = **di luar** dokumen app (open ops §6.7 no.4) — dikerjakan teknisi jaringan.

---

## 4. Yang tidak diubah oleh VPN

- Model sync CORE ↔ Edge (§0.1 / §1.7) — tetap pull/push + API key.
- Filter cabang / Master Laporan / pixel §19 — domain Cabang; bukan topologi VPN.
- Lisensi BRANCH / redeem — terpisah dari tunnel.

---

## Cek balik spek

| Item | Sumber |
| --- | --- |
| VPN multi-cabang arah | EDGE §6.6 |
| Dua jalur tidak digabung | EDGE §6.1 |
| Fase 5 dual cabang Core | EDGE §6.3 |
| Runbook klik detail | Open §6.7 no.4 |

**Ditandatangani smoke dokumen:** `scripts/smoke-19.3.sh`  
**Tanggal:** 2026-11-21
