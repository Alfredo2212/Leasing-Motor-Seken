/**
 * Fire-and-forget audit tracker untuk aksi UI bermakna → POST /api/audit/interface.
 *
 * Instrumentasi (Phase 2):
 * - OPEN_PAGE: setiap perubahan lokasi (InterfaceAuditTracker di AppShell)
 * - LOGIN / LOGOUT: auth.ts setelah login sukses / sebelum logout
 * - SAVE / DELETE / APPROVE / REJECT / SUBMIT / EXPORT: patch window.fetch untuk
 *   mutasi HTTP sukses (POST/PUT/PATCH/DELETE), kecuali endpoint audit sendiri
 * - EXPORT juga saat unduh file audit log (downloadAuditLog)
 *
 * Tidak di-log: hover, scroll, keypress, pagination table, GET biasa.
 */

export type InterfaceAuditPayload = {
  action: string
  page: string
  detail?: string
}

const MUTATING = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

let fetchPatched = false
let lastOpenPage: { key: string; at: number } | null = null

function compact(value: string | undefined, max: number): string {
  if (!value) return ''
  const s = value.replace(/[\r\n|]/g, (ch) => (ch === '|' ? '/' : ' ')).trim()
  return s.length > max ? s.slice(0, max) : s
}

async function postInterfaceAudit(body: InterfaceAuditPayload): Promise<void> {
  const response = await fetch('/api/audit/interface', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      action: body.action,
      page: body.page,
      ...(body.detail ? { detail: body.detail } : {}),
    }),
  })
  if (!response.ok) {
    throw new Error(`audit interface ${response.status}`)
  }
}

/** Kirim event interface; gagal diam-diam agar tidak mengganggu UX. */
export function logInterface(payload: InterfaceAuditPayload): Promise<void> {
  const action = compact(payload.action, 64)
  const page = compact(payload.page, 256)
  if (!action || !page) return Promise.resolve()
  const detail = compact(payload.detail, 500) || undefined
  return postInterfaceAudit({ action, page, detail }).catch((err) => {
    if (import.meta.env.DEV) {
      console.debug('[audit-interface]', err)
    }
  })
}

/** OPEN_PAGE sekali per lokasi; dedupe singkat untuk React StrictMode. */
export function logOpenPage(pathname: string, search?: string): void {
  const page = compact(pathname, 256) || '/'
  const detail = search && search !== '?' ? compact(search, 500) : undefined
  const key = page + (detail ?? '')
  const now = Date.now()
  if (lastOpenPage && lastOpenPage.key === key && now - lastOpenPage.at < 400) {
    return
  }
  lastOpenPage = { key, at: now }
  logInterface({ action: 'OPEN_PAGE', page, detail })
}

function pathOnly(url: string): string {
  try {
    if (url.startsWith('http://') || url.startsWith('https://')) {
      return new URL(url).pathname
    }
    return url.split('?')[0] || url
  } catch {
    return url
  }
}

function inferMutationAction(method: string, path: string, bodyText?: string): string {
  const p = path.toLowerCase()
  const m = method.toUpperCase()

  if (p.includes('/logout')) return 'LOGOUT'
  if (p.includes('/login')) return 'LOGIN'
  if (m === 'DELETE') return 'DELETE'
  if (p.includes('export') || p.includes('download')) return 'EXPORT'
  if (p.includes('setuju') || p.includes('/approve')) return 'APPROVE'
  if (p.includes('tolak') || p.includes('/reject')) return 'REJECT'

  if (p.includes('/putusan') && bodyText) {
    try {
      const parsed = JSON.parse(bodyText) as { aksi?: string }
      const aksi = (parsed.aksi ?? '').toUpperCase()
      if (aksi === 'SETUJU') return 'APPROVE'
      if (aksi === 'TOLAK') return 'REJECT'
      if (aksi === 'REVISI') return 'REVISI'
    } catch {
      // ignore — jangan log body mentah (bisa berisi password)
    }
    return 'SUBMIT'
  }

  if (p.includes('minta-otorisasi') || p.includes('/cabut')) return 'SUBMIT'
  return 'SAVE'
}

function safeMutationDetail(method: string, path: string, bodyText?: string): string {
  let detail = `${method} ${path}`
  if (path.toLowerCase().includes('/putusan') && bodyText) {
    try {
      const parsed = JSON.parse(bodyText) as { aksi?: string }
      if (typeof parsed.aksi === 'string' && parsed.aksi.trim()) {
        detail += ` aksi=${parsed.aksi.trim()}`
      }
    } catch {
      // ignore
    }
  }
  return compact(detail, 500)
}

function shouldSkipAuditUrl(path: string): boolean {
  const p = path.toLowerCase()
  // Anti-rekursi + noise polling / login (LOGIN dicatat eksplisit di auth.ts)
  return (
    p.includes('/api/audit/interface') ||
    p.includes('/api/auth/login') ||
    p.includes('/api/auth/logout') ||
    p.includes('/api/me')
  )
}

/**
 * Patch sekali: mutasi HTTP sukses → logInterface.
 * Dipanggil dari main.tsx.
 */
export function installInterfaceMutationAudit(): void {
  if (fetchPatched || typeof window === 'undefined') return
  fetchPatched = true

  const original = window.fetch.bind(window)
  window.fetch = async (input: RequestInfo | URL, init?: RequestInit): Promise<Response> => {
    const response = await original(input, init)
    try {
      const method = (init?.method ?? (input instanceof Request ? input.method : 'GET')).toUpperCase()
      if (!MUTATING.has(method) || !response.ok) {
        return response
      }

      const rawUrl =
        typeof input === 'string'
          ? input
          : input instanceof URL
            ? input.href
            : input.url
      const path = pathOnly(rawUrl)
      if (shouldSkipAuditUrl(path)) {
        return response
      }

      let bodyText: string | undefined
      const body = init?.body
      if (typeof body === 'string') {
        bodyText = body
      }

      const page =
        typeof window !== 'undefined' && window.location?.pathname
          ? window.location.pathname
          : path

      logInterface({
        action: inferMutationAction(method, path, bodyText),
        page,
        detail: safeMutationDetail(method, path, bodyText),
      })
    } catch {
      // jangan ganggu pemanggilan fetch asli
    }
    return response
  }
}
