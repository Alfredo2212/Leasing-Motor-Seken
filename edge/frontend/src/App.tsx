import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { AbsensiPanel } from './absensi/AbsensiPanel'
import { BapPanel } from './bap/BapPanel'
import { CollectorPanel } from './collector/CollectorPanel'
import { FaceGate } from './face/FaceGate'
import { OtorisasiPanel } from './otorisasi/OtorisasiPanel'

type EdgeSession = {
  authenticated: boolean
  coreUserId?: number | null
  username?: string | null
  fullName?: string | null
  edgeMenuCodes?: string[]
  faceEnrolled?: boolean
  faceVerifiedToday?: boolean
  message?: string
}

type TabDef = { code: string; label: string }

const ALL_TABS: TabDef[] = [
  { code: 'EDGE_ABSENSI', label: 'Absensi' },
  { code: 'EDGE_BAP', label: 'BAP' },
  { code: 'EDGE_COLLECTOR', label: 'Collector' },
  { code: 'EDGE_OTORISASI', label: 'Otorisasi' },
]

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

export function App() {
  const [session, setSession] = useState<EdgeSession | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [activeTab, setActiveTab] = useState(() => {
    const params = new URLSearchParams(window.location.search)
    const tab = params.get('tab')
    return tab && ALL_TABS.some((t) => t.code === tab) ? tab : 'EDGE_ABSENSI'
  })
  const [pendingDeepLinkTab, setPendingDeepLinkTab] = useState<string | null>(() => {
    const params = new URLSearchParams(window.location.search)
    const tab = params.get('tab')
    return tab && ALL_TABS.some((t) => t.code === tab) ? tab : null
  })

  const faceOk = Boolean(session?.faceVerifiedToday)
  const grantedTabs = useMemo(() => {
    const codes = new Set(session?.edgeMenuCodes ?? [])
    return ALL_TABS.filter((t) => codes.has(t.code))
  }, [session])

  const refreshSession = async () => {
    const body = await readJson<EdgeSession>(
      await fetch('/api/auth/session', { credentials: 'include' }),
    )
    setSession(body)
    setError(null)
    const codes = body.edgeMenuCodes ?? []
    const deep = pendingDeepLinkTab
    if (deep && codes.includes(deep) && body.faceVerifiedToday) {
      setActiveTab(deep)
      setPendingDeepLinkTab(null)
      const url = new URL(window.location.href)
      url.searchParams.delete('tab')
      window.history.replaceState({}, '', url.pathname + url.search)
    } else if (!deep) {
      if (codes.includes(activeTab)) {
        /* keep */
      } else if (codes.includes('EDGE_ABSENSI')) {
        setActiveTab('EDGE_ABSENSI')
      } else if (codes[0]) {
        setActiveTab(codes[0])
      }
    }
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await refreshSession()
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Gagal memuat sesi Edge.')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  // Lewat 00:00 WIB → cek ulang face (poll tiap menit)
  useEffect(() => {
    if (!session?.authenticated) return
    const id = window.setInterval(() => {
      void refreshSession().catch(() => undefined)
    }, 60_000)
    return () => window.clearInterval(id)
  }, [session?.authenticated])

  const onLogin = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      const body = await readJson<EdgeSession>(
        await fetch('/api/auth/login', {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ username, password }),
        }),
      )
      setSession(body)
      setPassword('')
      const deep = pendingDeepLinkTab
      if (deep && (body.edgeMenuCodes ?? []).includes(deep)) {
        // Deep link tetap; FaceGate wajib dulu sebelum tab Otorisasi tampil.
        setActiveTab(body.faceVerifiedToday ? deep : 'EDGE_ABSENSI')
      } else {
        setActiveTab('EDGE_ABSENSI')
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login gagal.')
    } finally {
      setSubmitting(false)
    }
  }

  const onLogout = async () => {
    try {
      await fetch('/api/auth/logout', { method: 'POST', credentials: 'include' })
    } finally {
      setSession({
        authenticated: false,
        edgeMenuCodes: [],
        faceEnrolled: false,
        faceVerifiedToday: false,
        message: 'Belum login ke Edge.',
      })
      setActiveTab('EDGE_ABSENSI')
    }
  }

  if (loading) {
    return (
      <div className="shell">
        <main className="panel">
          <h1 className="brand">
            Xentrix <span>EDGE</span>
          </h1>
          <p className="lead">Memuat sesi…</p>
        </main>
      </div>
    )
  }

  if (!session?.authenticated) {
    return (
      <div className="shell">
        <main className="panel">
          <h1 className="brand">
            Xentrix <span>EDGE</span>
          </h1>
          <p className="lead">Login sekali per perangkat — cache permanen sampai logout / kill-switch.</p>
          <form className="loginForm" onSubmit={(e) => void onLogin(e)}>
            <label>
              Username
              <input
                value={username}
                onChange={(ev) => setUsername(ev.target.value)}
                autoComplete="username"
                required
              />
            </label>
            <label>
              Password
              <input
                type="password"
                value={password}
                onChange={(ev) => setPassword(ev.target.value)}
                autoComplete="current-password"
                required
              />
            </label>
            {error ? <p className="formError">{error}</p> : null}
            <button type="submit" disabled={submitting}>
              {submitting ? 'Masuk…' : 'Masuk'}
            </button>
          </form>
          <p className="hint">
            Cookie: <code>XENTRIX_EDGE_SESSION</code>. Kamera wajah membutuhkan HTTPS (kecuali
            localhost).
          </p>
        </main>
      </div>
    )
  }

  return (
    <div className="shell shellWide">
      <main className="panel panelWide">
        <header className="topBar">
          <div>
            <h1 className="brand brandCompact">
              Xentrix <span>EDGE</span>
            </h1>
            <p className="userLine">
              {session.fullName} (@{session.username})
              {faceOk ? ' · wajah OK' : ' · wajah terkunci'}
            </p>
          </div>
          <button type="button" className="ghostBtn" onClick={() => void onLogout()}>
            Keluar
          </button>
        </header>

        {grantedTabs.length === 0 ? (
          <p className="lead">
            Tidak ada menu Edge yang di-grant. Minta administrator CORE mengaktifkan Menu Edge.
          </p>
        ) : (
          <>
            <nav className="tabBar" aria-label="Menu Edge">
              {grantedTabs.map((tab) => {
                const isAbsensi = tab.code === 'EDGE_ABSENSI'
                const disabled = !faceOk && !isAbsensi
                return (
                  <button
                    key={tab.code}
                    type="button"
                    className={activeTab === tab.code ? 'tab active' : 'tab'}
                    disabled={disabled}
                    title={disabled ? 'Verifikasi wajah dulu' : undefined}
                    onClick={() => {
                      if (!disabled) setActiveTab(tab.code)
                    }}
                  >
                    {tab.label}
                  </button>
                )
              })}
            </nav>

            {activeTab === 'EDGE_ABSENSI' || !faceOk ? (
              <section className="tabBody">
                {!faceOk ? (
                  <FaceGate
                    enrolled={Boolean(session.faceEnrolled)}
                    onSuccess={(status) => {
                      setSession((prev) =>
                        prev
                          ? {
                              ...prev,
                              faceEnrolled: status.enrolled,
                              faceVerifiedToday: status.verifiedToday,
                              message: status.message,
                            }
                          : prev,
                      )
                      if (pendingDeepLinkTab && (session?.edgeMenuCodes ?? []).includes(pendingDeepLinkTab)) {
                        setActiveTab(pendingDeepLinkTab)
                        setPendingDeepLinkTab(null)
                        const url = new URL(window.location.href)
                        url.searchParams.delete('tab')
                        window.history.replaceState({}, '', url.pathname + url.search)
                      }
                    }}
                  />
                ) : (
                  <AbsensiPanel />
                )}
              </section>
            ) : activeTab === 'EDGE_BAP' ? (
              <section className="tabBody">
                <BapPanel />
              </section>
            ) : activeTab === 'EDGE_COLLECTOR' ? (
              <section className="tabBody">
                <CollectorPanel />
              </section>
            ) : activeTab === 'EDGE_OTORISASI' ? (
              <section className="tabBody">
                <OtorisasiPanel />
              </section>
            ) : (
              <section className="tabBody">
                <strong>{grantedTabs.find((t) => t.code === activeTab)?.label ?? 'Modul'}</strong>
                <p>Modul bisnis menyusul. Gate wajah sesi ini sudah OK.</p>
              </section>
            )}
          </>
        )}
      </main>
    </div>
  )
}
