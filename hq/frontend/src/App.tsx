import { useEffect, useState, type FormEvent } from 'react'

type HqSession = {
  authenticated: boolean
  userId?: number | null
  username?: string | null
  fullName?: string | null
  message?: string
}

type Company = {
  id: number
  nama: string
  notes?: string | null
  aktif: boolean
}

type SeatOption = { seat: number; kodeCabang: string; issued: boolean }

type LicenseRow = {
  id: number
  companyId: number
  companyNama: string
  kind: string
  mid: string
  seat?: number | null
  kodeCabang?: string | null
  issuedAt: string
  issuedByUsername: string
  notes?: string | null
  token?: string | null
}

type Tab = 'companies' | 'licenses' | 'packages'

type CatalogItem = {
  versionLabel: string
  source: string
  fromHint?: string | null
  artifactHint?: string
}

type PackageHistory = {
  id: number
  companyNama: string
  kind: string
  versionLabel: string
  artifactName?: string | null
  issuedAt: string
  issuedByUsername: string
}

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

export function App() {
  const [session, setSession] = useState<HqSession | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [tab, setTab] = useState<Tab>('companies')

  const [companies, setCompanies] = useState<Company[]>([])
  const [editId, setEditId] = useState<number | null>(null)
  const [nama, setNama] = useState('')
  const [notes, setNotes] = useState('')
  const [aktif, setAktif] = useState(true)
  const [saving, setSaving] = useState(false)

  const [licCompanyId, setLicCompanyId] = useState<number | ''>('')
  const [licKind, setLicKind] = useState<'CORE' | 'EDGE' | 'BRANCH'>('CORE')
  const [licMid, setLicMid] = useState('')
  const [licSeat, setLicSeat] = useState<number>(2)
  const [licNotes, setLicNotes] = useState('')
  const [seats, setSeats] = useState<SeatOption[]>([{ seat: 2, kodeCabang: '002', issued: false }])
  const [lastToken, setLastToken] = useState<string | null>(null)
  const [history, setHistory] = useState<LicenseRow[]>([])
  const [filterKind, setFilterKind] = useState('')
  const [issuing, setIssuing] = useState(false)

  const [pkgCompanyId, setPkgCompanyId] = useState<number | ''>('')
  const [pkgKind, setPkgKind] = useState<'DELTA' | 'FULL'>('DELTA')
  const [pkgVersion, setPkgVersion] = useState('')
  const [pkgNotes, setPkgNotes] = useState('')
  const [catalogDelta, setCatalogDelta] = useState<CatalogItem[]>([])
  const [catalogFull, setCatalogFull] = useState<CatalogItem[]>([])
  const [pkgHistory, setPkgHistory] = useState<PackageHistory[]>([])
  const [pkgInstruction, setPkgInstruction] = useState('')
  const [pkgDownloading, setPkgDownloading] = useState(false)

  const refreshSession = async () => {
    const body = await readJson<HqSession>(
      await fetch('/api/auth/session', { credentials: 'include' }),
    )
    setSession(body)
    setError(null)
    return body
  }

  const loadCompanies = async () => {
    const rows = await readJson<Company[]>(
      await fetch('/api/companies', { credentials: 'include' }),
    )
    setCompanies(rows)
    if (rows.length > 0) {
      const firstAktif = rows.find((c) => c.aktif) ?? rows[0]
      if (licCompanyId === '') setLicCompanyId(firstAktif.id)
      if (pkgCompanyId === '') setPkgCompanyId(firstAktif.id)
    }
  }

  const loadPackageCatalog = async () => {
    const body = await readJson<{ delta: CatalogItem[]; full: CatalogItem[] }>(
      await fetch('/api/packages/catalog', { credentials: 'include' }),
    )
    setCatalogDelta(body.delta)
    setCatalogFull(body.full)
    const list = pkgKind === 'DELTA' ? body.delta : body.full
    if (list.length > 0 && !list.some((i) => i.versionLabel === pkgVersion)) {
      setPkgVersion(list[0].versionLabel)
    }
    const instr = await readJson<{ message: string }>(
      await fetch('/api/packages/instruction-full', { credentials: 'include' }),
    )
    setPkgInstruction(instr.message)
  }

  const loadPackageHistory = async () => {
    const qs = new URLSearchParams()
    if (pkgCompanyId !== '') qs.set('companyId', String(pkgCompanyId))
    const rows = await readJson<PackageHistory[]>(
      await fetch(`/api/packages?${qs}`, { credentials: 'include' }),
    )
    setPkgHistory(rows)
  }

  const loadHistory = async (companyId: number | '') => {
    const qs = new URLSearchParams()
    if (companyId !== '') qs.set('companyId', String(companyId))
    if (filterKind) qs.set('kind', filterKind)
    const rows = await readJson<LicenseRow[]>(
      await fetch(`/api/licenses?${qs}`, { credentials: 'include' }),
    )
    setHistory(rows)
  }

  const loadSeats = async (companyId: number, mid: string) => {
    if (!mid.trim()) {
      setSeats([{ seat: 2, kodeCabang: '002', issued: false }])
      return
    }
    const qs = new URLSearchParams({
      companyId: String(companyId),
      mid,
    })
    const body = await readJson<{ seats: SeatOption[] }>(
      await fetch(`/api/licenses/branch-seats?${qs}`, { credentials: 'include' }),
    )
    setSeats(body.seats)
    if (body.seats.length > 0 && !body.seats.some((s) => s.seat === licSeat)) {
      const next = body.seats.find((s) => !s.issued) ?? body.seats[body.seats.length - 1]
      setLicSeat(next.seat)
    }
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const body = await refreshSession()
        if (body.authenticated) {
          await loadCompanies()
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Gagal memuat sesi HQ.')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!session?.authenticated || tab !== 'licenses') return
    ;(async () => {
      try {
        await loadHistory(licCompanyId)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Gagal memuat riwayat lisensi.')
      }
    })()
  }, [session?.authenticated, tab, licCompanyId, filterKind])

  useEffect(() => {
    if (!session?.authenticated || tab !== 'packages') return
    ;(async () => {
      try {
        await loadPackageCatalog()
        await loadPackageHistory()
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Gagal memuat katalog package.')
      }
    })()
  }, [session?.authenticated, tab, pkgCompanyId])

  useEffect(() => {
    const list = pkgKind === 'DELTA' ? catalogDelta : catalogFull
    if (list.length > 0 && !list.some((i) => i.versionLabel === pkgVersion)) {
      setPkgVersion(list[0].versionLabel)
    }
    if (list.length === 0) setPkgVersion('')
  }, [pkgKind, catalogDelta, catalogFull])

  useEffect(() => {
    if (!session?.authenticated || licKind !== 'BRANCH' || licCompanyId === '') return
    ;(async () => {
      try {
        await loadSeats(licCompanyId, licMid)
      } catch {
        /* MID belum valid — biarkan default */
        setSeats([{ seat: 2, kodeCabang: '002', issued: false }])
      }
    })()
  }, [session?.authenticated, licKind, licCompanyId, licMid])

  const onLogin = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await readJson<HqSession>(
        await fetch('/api/auth/login', {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ username, password }),
        }),
      )
      await refreshSession()
      await loadCompanies()
      setPassword('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login gagal.')
    } finally {
      setSubmitting(false)
    }
  }

  const onLogout = async () => {
    setError(null)
    try {
      await readJson<{ message: string }>(
        await fetch('/api/auth/logout', { method: 'POST', credentials: 'include' }),
      )
      setSession({ authenticated: false, message: 'Sesi HQ diakhiri.' })
      setCompanies([])
      setHistory([])
      resetForm()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Logout gagal.')
    }
  }

  const resetForm = () => {
    setEditId(null)
    setNama('')
    setNotes('')
    setAktif(true)
  }

  const startEdit = (c: Company) => {
    setEditId(c.id)
    setNama(c.nama)
    setNotes(c.notes ?? '')
    setAktif(c.aktif)
  }

  const onSaveCompany = async (e: FormEvent) => {
    e.preventDefault()
    setSaving(true)
    setError(null)
    try {
      const payload = { nama, notes, aktif }
      if (editId == null) {
        await readJson<Company>(
          await fetch('/api/companies', {
            method: 'POST',
            credentials: 'include',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
          }),
        )
      } else {
        await readJson<Company>(
          await fetch(`/api/companies/${editId}`, {
            method: 'PUT',
            credentials: 'include',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
          }),
        )
      }
      resetForm()
      await loadCompanies()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal menyimpan perusahaan.')
    } finally {
      setSaving(false)
    }
  }

  const onDeactivate = async (id: number) => {
    if (!window.confirm('Nonaktifkan perusahaan ini?')) return
    setError(null)
    try {
      await readJson<Company>(
        await fetch(`/api/companies/${id}`, { method: 'DELETE', credentials: 'include' }),
      )
      if (editId === id) resetForm()
      await loadCompanies()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal menonaktifkan perusahaan.')
    }
  }

  const onIssueLicense = async (e: FormEvent) => {
    e.preventDefault()
    if (licCompanyId === '') {
      setError('Perusahaan wajib dipilih.')
      return
    }
    setIssuing(true)
    setError(null)
    setLastToken(null)
    try {
      const body = {
        companyId: licCompanyId,
        kind: licKind,
        mid: licMid,
        seat: licKind === 'BRANCH' ? licSeat : null,
        notes: licNotes,
      }
      const res = await readJson<LicenseRow>(
        await fetch('/api/licenses/issue', {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(body),
        }),
      )
      setLastToken(res.token ?? null)
      await loadHistory(licCompanyId)
      if (licKind === 'BRANCH') {
        await loadSeats(licCompanyId, licMid)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal generate lisensi.')
    } finally {
      setIssuing(false)
    }
  }

  const onExport = () => {
    const qs = new URLSearchParams()
    if (licCompanyId !== '') qs.set('companyId', String(licCompanyId))
    if (filterKind) qs.set('kind', filterKind)
    window.open(`/api/licenses/export?${qs}`, '_blank')
  }

  const copyToken = async () => {
    if (!lastToken) return
    try {
      await navigator.clipboard.writeText(lastToken)
    } catch {
      setError('Gagal menyalin token. Salin manual dari kotak di bawah.')
    }
  }

  const onDownloadPackage = async (e: FormEvent) => {
    e.preventDefault()
    if (pkgCompanyId === '') {
      setError('Perusahaan wajib dipilih.')
      return
    }
    if (!pkgVersion) {
      setError('Versi package wajib dipilih. Pastikan arsip ada di releases/patches.')
      return
    }
    setPkgDownloading(true)
    setError(null)
    try {
      const res = await fetch('/api/packages/download', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          companyId: pkgCompanyId,
          kind: pkgKind,
          versionLabel: pkgVersion,
          notes: pkgNotes,
        }),
      })
      if (!res.ok) {
        const body = (await res.json().catch(() => ({}))) as { message?: string }
        throw new Error(body.message ?? 'Gagal mengunduh package.')
      }
      const blob = await res.blob()
      const cd = res.headers.get('Content-Disposition') ?? ''
      const match = /filename="([^"]+)"/.exec(cd)
      const filename =
        match?.[1] ??
        (pkgKind === 'FULL' ? 'Xentrix.zip' : `Xentrix-update-${pkgVersion}.zip`)
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = filename
      a.click()
      URL.revokeObjectURL(url)
      await loadPackageHistory()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal mengunduh package.')
    } finally {
      setPkgDownloading(false)
    }
  }

  if (loading) {
    return (
      <div className="shell">
        <p className="lead">Memuat Xentrix HQ…</p>
      </div>
    )
  }

  if (!session?.authenticated) {
    return (
      <div className="shell">
        <div className="panel">
          <h1 className="brand">
            Xentrix <span>HQ</span>
          </h1>
          <p className="lead">Tool internal — lisensi & paket (bukan aplikasi buyer).</p>
          {error ? <p className="error">{error}</p> : null}
          <form onSubmit={onLogin}>
            <label htmlFor="username">Username</label>
            <input
              id="username"
              autoComplete="username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
            <button className="btn-primary" type="submit" disabled={submitting}>
              {submitting ? 'Masuk…' : 'Masuk'}
            </button>
          </form>
        </div>
      </div>
    )
  }

  return (
    <div className="app">
      <header className="topbar">
        <h1>
          Xentrix <span>HQ</span>
        </h1>
        <div className="topbar-meta">
          <nav className="tabs">
            <button
              type="button"
              className={tab === 'companies' ? 'tab active' : 'tab'}
              onClick={() => setTab('companies')}
            >
              Perusahaan
            </button>
            <button
              type="button"
              className={tab === 'licenses' ? 'tab active' : 'tab'}
              onClick={() => setTab('licenses')}
            >
              Lisensi
            </button>
            <button
              type="button"
              className={tab === 'packages' ? 'tab active' : 'tab'}
              onClick={() => setTab('packages')}
            >
              Package
            </button>
          </nav>
          <span>{session.fullName ?? session.username}</span>
          <button type="button" className="btn-ghost" onClick={onLogout}>
            Keluar
          </button>
        </div>
      </header>

      <main className="main">
        {error ? <p className="error">{error}</p> : null}

        {tab === 'companies' ? (
          <>
            <div className="section-head">
              <div>
                <h2>Master perusahaan</h2>
                <p>Nama + catatan. Wajib dipilih saat issue lisensi / package.</p>
              </div>
            </div>
            <div className="grid">
              <div className="card">
                <h3>Daftar</h3>
                {companies.length === 0 ? (
                  <p className="empty">Belum ada perusahaan. Tambah di formulir sebelah.</p>
                ) : (
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Nama</th>
                        <th>Status</th>
                        <th>Aksi</th>
                      </tr>
                    </thead>
                    <tbody>
                      {companies.map((c) => (
                        <tr key={c.id}>
                          <td>
                            <strong>{c.nama}</strong>
                            {c.notes ? (
                              <div
                                style={{
                                  color: 'var(--hq-muted)',
                                  fontSize: '0.85rem',
                                  marginTop: 4,
                                }}
                              >
                                {c.notes}
                              </div>
                            ) : null}
                          </td>
                          <td>
                            <span className={`badge ${c.aktif ? 'aktif' : 'nonaktif'}`}>
                              {c.aktif ? 'Aktif' : 'Nonaktif'}
                            </span>
                          </td>
                          <td>
                            <div className="row-actions">
                              <button type="button" className="btn-ghost" onClick={() => startEdit(c)}>
                                Ubah
                              </button>
                              {c.aktif ? (
                                <button
                                  type="button"
                                  className="btn-danger"
                                  onClick={() => onDeactivate(c.id)}
                                >
                                  Nonaktifkan
                                </button>
                              ) : null}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
              <div className="card">
                <h3>{editId == null ? 'Tambah perusahaan' : `Ubah #${editId}`}</h3>
                <form onSubmit={onSaveCompany}>
                  <label htmlFor="nama">Nama perusahaan</label>
                  <input
                    id="nama"
                    value={nama}
                    onChange={(e) => setNama(e.target.value)}
                    required
                    maxLength={200}
                  />
                  <label htmlFor="notes">Kontak / catatan (opsional)</label>
                  <textarea
                    id="notes"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    maxLength={1000}
                  />
                  <label htmlFor="aktif" className="check-label">
                    <input
                      id="aktif"
                      type="checkbox"
                      checked={aktif}
                      onChange={(e) => setAktif(e.target.checked)}
                    />
                    Aktif
                  </label>
                  <div className="form-actions">
                    <button className="btn-primary" type="submit" disabled={saving}>
                      {saving ? 'Menyimpan…' : 'Simpan'}
                    </button>
                    {editId != null ? (
                      <button type="button" className="btn-ghost" onClick={resetForm}>
                        Batal
                      </button>
                    ) : null}
                  </div>
                </form>
              </div>
            </div>
          </>
        ) : tab === 'licenses' ? (
          <>
            <div className="section-head">
              <div>
                <h2>Generate lisensi</h2>
                <p>
                  Token v2 bertanda tangan (1 jam). CORE/EDGE longgar; BRANCH seat ketat. Private key
                  hanya di mesin HQ.
                </p>
              </div>
              <button type="button" className="btn-ghost" onClick={onExport}>
                Export CSV
              </button>
            </div>

            <div className="grid">
              <div className="card">
                <h3>Issue baru</h3>
                <form onSubmit={onIssueLicense}>
                  <label htmlFor="licCompany">Perusahaan</label>
                  <select
                    id="licCompany"
                    value={licCompanyId === '' ? '' : String(licCompanyId)}
                    onChange={(e) =>
                      setLicCompanyId(e.target.value ? Number(e.target.value) : '')
                    }
                    required
                  >
                    <option value="">— pilih —</option>
                    {companies
                      .filter((c) => c.aktif)
                      .map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.nama}
                        </option>
                      ))}
                  </select>

                  <label htmlFor="licMid">Kode permintaan (MID) dari CORE</label>
                  <input
                    id="licMid"
                    value={licMid}
                    onChange={(e) => setLicMid(e.target.value)}
                    placeholder="XXXXX-XXXXX-XXXXX-XXXXX-XXXXX"
                    required
                  />

                  <label htmlFor="licKind">Jenis</label>
                  <select
                    id="licKind"
                    value={licKind}
                    onChange={(e) => setLicKind(e.target.value as 'CORE' | 'EDGE' | 'BRANCH')}
                  >
                    <option value="CORE">CORE</option>
                    <option value="EDGE">EDGE</option>
                    <option value="BRANCH">BRANCH</option>
                  </select>

                  {licKind === 'BRANCH' ? (
                    <>
                      <label htmlFor="licSeat">Seat cabang</label>
                      <select
                        id="licSeat"
                        value={licSeat}
                        onChange={(e) => setLicSeat(Number(e.target.value))}
                      >
                        {seats.map((s) => (
                          <option key={s.seat} value={s.seat}>
                            {s.kodeCabang} {s.issued ? '(sudah di-generate)' : '(belum)'}
                          </option>
                        ))}
                      </select>
                      <div className="seat-chips">
                        {seats.map((s) => (
                          <button
                            key={s.seat}
                            type="button"
                            className={`seat-chip ${s.issued ? 'hijau' : 'merah'} ${
                              licSeat === s.seat ? 'selected' : ''
                            }`}
                            onClick={() => setLicSeat(s.seat)}
                          >
                            {s.kodeCabang}
                          </button>
                        ))}
                      </div>
                      <p className="hint-inline">
                        Merah = belum pernah di-generate di HQ · Hijau = sudah ≥1 kali. Regenerasi seat
                        hijau = baris riwayat baru.
                      </p>
                    </>
                  ) : null}

                  <label htmlFor="licNotes">Catatan (opsional)</label>
                  <textarea
                    id="licNotes"
                    value={licNotes}
                    onChange={(e) => setLicNotes(e.target.value)}
                    maxLength={1000}
                  />

                  <button className="btn-primary" type="submit" disabled={issuing}>
                    {issuing ? 'Generate…' : 'Generate'}
                  </button>
                </form>

                {lastToken ? (
                  <div className="token-box">
                    <div className="token-head">
                      <strong>Token (salin ke buyer)</strong>
                      <button type="button" className="btn-ghost" onClick={copyToken}>
                        Salin
                      </button>
                    </div>
                    <textarea readOnly value={lastToken} rows={4} />
                    <p className="hint-inline">
                      Format: payload.sig v2 (claim kind di JSON). Redeem di CORE tab Lisensi.
                    </p>
                  </div>
                ) : null}
              </div>

              <div className="card">
                <div className="card-head-row">
                  <h3>Riwayat</h3>
                  <select
                    value={filterKind}
                    onChange={(e) => setFilterKind(e.target.value)}
                    aria-label="Filter jenis"
                  >
                    <option value="">Semua jenis</option>
                    <option value="CORE">CORE</option>
                    <option value="EDGE">EDGE</option>
                    <option value="BRANCH">BRANCH</option>
                  </select>
                </div>
                {history.length === 0 ? (
                  <p className="empty">Belum ada issue untuk filter ini.</p>
                ) : (
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Waktu</th>
                        <th>Jenis</th>
                        <th>MID / seat</th>
                        <th>Issuer</th>
                      </tr>
                    </thead>
                    <tbody>
                      {history.map((h) => (
                        <tr key={h.id}>
                          <td>{new Date(h.issuedAt).toLocaleString('id-ID')}</td>
                          <td>
                            <span className="badge">{h.kind}</span>
                          </td>
                          <td>
                            <code className="mono">{h.mid.slice(0, 5)}…</code>
                            {h.kodeCabang ? ` · ${h.kodeCabang}` : ''}
                          </td>
                          <td>{h.issuedByUsername}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>
          </>
        ) : (
          <>
            <div className="section-head">
              <div>
                <h2>Package zip</h2>
                <p>
                  Delta = pilih versi patch dari arsip. Full = pilih versi Y (init/loncat/repair). Tidak
                  ada git-diff live per request.
                </p>
              </div>
            </div>

            <div className="grid">
              <div className="card">
                <h3>Request unduh</h3>
                <form onSubmit={onDownloadPackage}>
                  <label htmlFor="pkgCompany">Perusahaan</label>
                  <select
                    id="pkgCompany"
                    value={pkgCompanyId === '' ? '' : String(pkgCompanyId)}
                    onChange={(e) =>
                      setPkgCompanyId(e.target.value ? Number(e.target.value) : '')
                    }
                    required
                  >
                    <option value="">— pilih —</option>
                    {companies
                      .filter((c) => c.aktif)
                      .map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.nama}
                        </option>
                      ))}
                  </select>

                  <label htmlFor="pkgKind">Jenis</label>
                  <select
                    id="pkgKind"
                    value={pkgKind}
                    onChange={(e) => setPkgKind(e.target.value as 'DELTA' | 'FULL')}
                  >
                    <option value="DELTA">Delta (update berurutan)</option>
                    <option value="FULL">Full (init / loncat / repair)</option>
                  </select>

                  <label htmlFor="pkgVersion">
                    {pkgKind === 'DELTA' ? 'Versi patch (to)' : 'Versi full Y'}
                  </label>
                  <select
                    id="pkgVersion"
                    value={pkgVersion}
                    onChange={(e) => setPkgVersion(e.target.value)}
                    required
                  >
                    <option value="">— pilih arsip —</option>
                    {(pkgKind === 'DELTA' ? catalogDelta : catalogFull).map((i) => (
                      <option key={i.versionLabel} value={i.versionLabel}>
                        {i.versionLabel}
                        {i.fromHint ? ` (from ${i.fromHint})` : ''} [{i.source}]
                      </option>
                    ))}
                  </select>

                  {(pkgKind === 'DELTA' ? catalogDelta : catalogFull).length === 0 ? (
                    <p className="hint-inline">
                      Belum ada arsip di{' '}
                      <code>releases/patches/archive/</code>
                      {pkgKind === 'DELTA'
                        ? ' (Xentrix-update-*.zip) atau staging/&lt;ver&gt;/.'
                        : ' (Xentrix-full-*.zip). Unduhan buyer = Xentrix.zip.'}
                    </p>
                  ) : null}

                  {pkgKind === 'FULL' && pkgInstruction ? (
                    <p className="hint-inline">{pkgInstruction}</p>
                  ) : null}

                  <label htmlFor="pkgNotes">Catatan (opsional)</label>
                  <textarea
                    id="pkgNotes"
                    value={pkgNotes}
                    onChange={(e) => setPkgNotes(e.target.value)}
                    maxLength={1000}
                  />

                  <button className="btn-primary" type="submit" disabled={pkgDownloading}>
                    {pkgDownloading ? 'Menyiapkan zip…' : 'Generate / unduh zip'}
                  </button>
                </form>
              </div>

              <div className="card">
                <h3>Riwayat request</h3>
                {pkgHistory.length === 0 ? (
                  <p className="empty">Belum ada request package.</p>
                ) : (
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Waktu</th>
                        <th>Jenis</th>
                        <th>Versi</th>
                        <th>Issuer</th>
                      </tr>
                    </thead>
                    <tbody>
                      {pkgHistory.map((h) => (
                        <tr key={h.id}>
                          <td>{new Date(h.issuedAt).toLocaleString('id-ID')}</td>
                          <td>
                            <span className="badge">{h.kind}</span>
                          </td>
                          <td>{h.versionLabel}</td>
                          <td>{h.issuedByUsername}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>
          </>
        )}
      </main>
    </div>
  )
}
