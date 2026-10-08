# frontend

React + Vite + TypeScript + Ant Design — MotoKredit UI.

## Jalankan

```bash
cd frontend
npm install
npm run dev
```

Buka http://localhost:5173

Dev server mem-proxy `/api` + `/actuator` → `http://localhost:8080` agar session cookie jalan.

## Section 1.2 (skeleton)

- `/login` — form username/password (Ant Design default)
- Setelah login — shell (sidebar stub) + Dashboard notebook kosong
- Route guard: belum login → `/login`; sudah login → shell
- Brand label: dari Pengaturan Sistem (`namaSistem`), fallback **MotoKredit**

Smoke UI: lihat checklist di `scripts/smoke-1.2.2.sh`.
