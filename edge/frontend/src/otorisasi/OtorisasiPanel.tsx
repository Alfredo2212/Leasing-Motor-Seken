import { FormEvent, useEffect, useRef, useState } from 'react'

type PendingItem = {
  coreRequestId: number
  jenis: string
  pengajuNama: string
  assigneeNama: string
  loanContractId: number | null
  noReferensi: string | null
  plafon: string | null
  snapshotRingkas: string | null
  createdAtCore: string
  localStatus: string
  decidedAksi: string | null
  confirmMessage: string | null
  confirmOk: boolean | null
}

type PutusanResult = {
  coreRequestId: number
  localStatus: string
  message: string
}

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

function formatJenis(jenis: string): string {
  return jenis.replace(/_/g, ' ')
}

export function OtorisasiPanel() {
  const [items, setItems] = useState<PendingItem[]>([])
  const [error, setError] = useState<string | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [dismissed, setDismissed] = useState<Set<number>>(() => new Set())
  const [password, setPassword] = useState('')
  const [keterangan, setKeterangan] = useState('')
  const [acting, setActing] = useState(false)
  const [loadingConfirm, setLoadingConfirm] = useState(false)
  const [statusMsg, setStatusMsg] = useState<string | null>(null)
  const autoOpened = useRef(false)

  const load = async () => {
    const rows = await readJson<PendingItem[]>(
      await fetch('/api/otorisasi/pending', { credentials: 'include' }),
    )
    setItems(rows)
    setError(null)
    return rows
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const rows = await load()
        if (cancelled) return
        if (!autoOpened.current) {
          const first = rows.find((r) => r.localStatus === 'PENDING' && !dismissed.has(r.coreRequestId))
          if (first) {
            setSelectedId(first.coreRequestId)
            autoOpened.current = true
          }
        }
      } catch (err) {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Gagal memuat antrian.')
      }
    })()
    const id = window.setInterval(() => {
      void load().catch(() => undefined)
    }, 4000)
    return () => {
      cancelled = true
      window.clearInterval(id)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (!loadingConfirm || selectedId == null) return
    const id = window.setInterval(() => {
      void (async () => {
        try {
          const rows = await load()
          const row = rows.find((r) => r.coreRequestId === selectedId)
          if (!row) {
            setLoadingConfirm(false)
            setStatusMsg('Konfirmasi CORE diterima. Antrian diperbarui.')
            setSelectedId(null)
            setPassword('')
            setKeterangan('')
            return
          }
          if (row.localStatus === 'CONFIRMED') {
            setLoadingConfirm(false)
            setStatusMsg(
              row.confirmOk === false
                ? row.confirmMessage ?? 'Otorisasi Gagal.'
                : row.confirmMessage ?? 'Otorisasi berhasil.',
            )
            setSelectedId(null)
            setPassword('')
            setKeterangan('')
          }
        } catch {
          /* ignore poll errors */
        }
      })()
    }, 2000)
    return () => window.clearInterval(id)
  }, [loadingConfirm, selectedId])

  const selected = items.find((r) => r.coreRequestId === selectedId) ?? null
  const visible = items.filter(
    (r) => r.localStatus === 'PENDING' || r.localStatus === 'DECIDED' || r.localStatus === 'CONFIRMED',
  )

  const submit = async (aksi: 'SETUJU' | 'TOLAK' | 'REVISI') => {
    if (selectedId == null || acting || loadingConfirm) return
    if (!password.trim()) {
      setError('Password wajib diisi.')
      return
    }
    if ((aksi === 'TOLAK' || aksi === 'REVISI') && !keterangan.trim()) {
      setError('Keterangan wajib untuk Tolak dan Revisi.')
      return
    }
    setActing(true)
    setError(null)
    setStatusMsg(null)
    try {
      await readJson<PutusanResult>(
        await fetch(`/api/otorisasi/pending/${selectedId}/putusan`, {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            aksi,
            password,
            keterangan: keterangan.trim() || undefined,
          }),
        }),
      )
      setLoadingConfirm(true)
      setStatusMsg('Putusan dicatat. Menunggu konfirmasi CORE…')
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal memutus otorisasi.')
    } finally {
      setActing(false)
    }
  }

  const onDismiss = () => {
    if (selectedId != null) {
      setDismissed((prev) => new Set(prev).add(selectedId))
    }
    setSelectedId(null)
    setPassword('')
    setKeterangan('')
  }

  return (
    <div className="otorisasiPanel">
      <header className="otorisasiHeader">
        <h2>Antrian Otorisasi</h2>
        <p>Hanya permintaan pending yang ditugaskan kepada Anda. Tidak ada Cabut di Edge.</p>
      </header>

      {error ? <p className="formError">{error}</p> : null}
      {statusMsg ? <p className="otorisasiStatus">{statusMsg}</p> : null}

      {visible.length === 0 ? (
        <p className="lead">Tidak ada antrian otorisasi.</p>
      ) : (
        <ul className="otorisasiList">
          {visible.map((row) => (
            <li key={row.coreRequestId}>
              <button
                type="button"
                className="otorisasiRow"
                disabled={loadingConfirm}
                onClick={() => {
                  setSelectedId(row.coreRequestId)
                  setError(null)
                  setStatusMsg(null)
                }}
              >
                <strong>#{row.coreRequestId}</strong> · {formatJenis(row.jenis)}
                <span>
                  {row.pengajuNama}
                  {row.noReferensi ? ` · ${row.noReferensi}` : ''}
                </span>
                <em>{row.localStatus}</em>
              </button>
            </li>
          ))}
        </ul>
      )}

      {selected &&
      (selected.localStatus === 'PENDING' ||
        (loadingConfirm &&
          (selected.localStatus === 'DECIDED' || selected.localStatus === 'CONFIRMED'))) ? (
        <div className="otorisasiModal" role="dialog" aria-modal="true">
          <div className="otorisasiModalCard">
            <header>
              <h3>
                Putusan #{selected.coreRequestId}
              </h3>
              <button type="button" className="ghostBtn" onClick={onDismiss} disabled={loadingConfirm}>
                ✕
              </button>
            </header>
            <p>
              <strong>{formatJenis(selected.jenis)}</strong>
              <br />
              Pengaju: {selected.pengajuNama}
              {selected.noReferensi ? (
                <>
                  <br />
                  Ref: {selected.noReferensi}
                </>
              ) : null}
              {selected.plafon ? (
                <>
                  <br />
                  Plafon: {selected.plafon}
                </>
              ) : null}
            </p>
            {selected.snapshotRingkas ? (
              <pre className="otorisasiSnapshot">{selected.snapshotRingkas}</pre>
            ) : null}
            <form
              className="loginForm"
              onSubmit={(e: FormEvent) => {
                e.preventDefault()
              }}
            >
              <label>
                Password
                <input
                  type="password"
                  value={password}
                  onChange={(ev) => setPassword(ev.target.value)}
                  autoComplete="current-password"
                  disabled={acting || loadingConfirm}
                  required
                />
              </label>
              <label>
                Keterangan
                <textarea
                  value={keterangan}
                  onChange={(ev) => setKeterangan(ev.target.value)}
                  rows={3}
                  disabled={acting || loadingConfirm}
                  placeholder="Opsional untuk Setuju; wajib Tolak & Revisi"
                />
              </label>
              {loadingConfirm || selected.localStatus === 'DECIDED' ? (
                <p className="otorisasiLoading">Menunggu konfirmasi CORE…</p>
              ) : (
                <div className="otorisasiActions">
                  <button type="button" disabled={acting} onClick={() => void submit('SETUJU')}>
                    Setuju
                  </button>
                  <button type="button" disabled={acting} onClick={() => void submit('TOLAK')}>
                    Tolak
                  </button>
                  <button type="button" disabled={acting} onClick={() => void submit('REVISI')}>
                    Revisi
                  </button>
                </div>
              )}
            </form>
          </div>
        </div>
      ) : null}
    </div>
  )
}
