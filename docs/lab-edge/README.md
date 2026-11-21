# Lab & ops EDGE — indeks

Sumber domain: `BLUEPRINT-EDGE-XENTRIX.md` **§6**.  
Eksekusi playbook: **PHASE 19.1–19.3**.

| Dokumen | Phase | Isi |
| --- | --- | --- |
| [01-lab-2pc-checklist.md](./01-lab-2pc-checklist.md) | 19.1 | Checklist lab Fase 1–2 (2 PC LAN + HP) |
| [02-vps-cloudflare-arah.md](./02-vps-cloudflare-arah.md) | 19.2 | Arah deploy Edge (VPS / PC-as-VPS) + Cloudflare |
| [03-vpn-mikrotik-arah.md](./03-vpn-mikrotik-arah.md) | 19.3 | Arah VPN multi-cabang Core (MikroTik) |

**Urutan kerja (§6.3):** lab lokal Fase 1–2 → (opsional) VPS/PC-as-VPS → Cloudflare di depan Edge → VPN multi-cabang Core (terpisah, jalur A).

**Port default monorepo (masih open ops §6.7 bila diubah di lingkungan nyata):**

| Layanan | Port |
| --- | --- |
| CORE API | `8080` |
| CORE UI (Vite) | `5173` |
| EDGE API | `8090` |
| EDGE UI (Vite) | `5174` |

Vendor VPS / domain Cloudflare / port final = **open** (§6.7). Rekomendasi arah: DigitalOcean nanti; lab sekarang boleh 2 PC.
