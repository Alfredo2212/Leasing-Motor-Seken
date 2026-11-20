import { useEffect, useState } from 'react'

type Health = {
  status?: string
  product?: string
}

export function App() {
  const [health, setHealth] = useState<Health | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const res = await fetch('/api/health', { credentials: 'include' })
        const body = (await res.json()) as Health & { message?: string }
        if (!res.ok) {
          throw new Error(body.message ?? 'Gagal memuat status Edge.')
        }
        if (!cancelled) {
          setHealth(body)
          setError(null)
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Gagal terhubung ke Edge.')
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <div className="shell">
      <main className="panel">
        <h1 className="brand">
          Xentrix <span>EDGE</span>
        </h1>
        <p className="lead">
          Shell aplikasi lapangan — absensi, BAP, collector, dan otorisasi. Modul bisnis menyusul.
        </p>
        <div className="status">
          <strong>Status backend</strong>
          {error ? (
            <span>{error}</span>
          ) : health ? (
            <span>
              {health.product ?? 'Xentrix EDGE'} — {health.status ?? '…'}
            </span>
          ) : (
            <span>Memuat…</span>
          )}
        </div>
        <p className="hint">
          Cookie sesi Edge: <code>XENTRIX_EDGE_SESSION</code> (terpisah dari CORE{' '}
          <code>MOTOSESSION</code>).
        </p>
      </main>
    </div>
  )
}
