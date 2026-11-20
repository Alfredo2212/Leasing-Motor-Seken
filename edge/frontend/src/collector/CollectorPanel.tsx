import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { prepareCollectorPhoto } from './collectorImage'

type PoolItem = { cif: string; nama: string; norekAktif: string; label: string }
type Latest = {
  jenis: string
  keterangan: string
  submittedAt: string
  submitterName: string
  hasFoto: boolean
}
type CifDetail = {
  cif: string
  nama: string
  norekAktif: string
  latest: Latest | null
  hasDenah: boolean
  hasAngsuran: boolean
}
type DenahPoint = { label: string; lat: number; lng: number; hasFoto: boolean }
type AngsuranRow = {
  norek: string
  noAngsuran: number
  tglJatuhTempo: string
  hariTunggak: number
  sisaPokok: string
  sisaBunga: string
  denda: string
  totalTgk: string
  kolSaatIni: number | null
  kolCif: number | null
  status: string
}
type AngsuranSection = { norek: string; rows: AngsuranRow[] }
type AngsuranView = {
  cif: string
  nama: string
  noHp: string
  alamat: string
  asOf: string
  sections: AngsuranSection[]
}
type PantauFlags = { setoranOn: boolean; nplOn: boolean }
type PantauRow = {
  cif: string
  nama: string
  norek: string
  hariTunggak: number
  saldoTitipan: string
}

type View = 'list' | 'detail' | 'gmap' | 'angsuran' | 'pantau'

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

function jenisLabel(jenis: string | null | undefined): string {
  if (jenis === 'TELEPON') return 'Telepon'
  if (jenis === 'KUNJUNGAN') return 'Kunjungan'
  if (jenis === 'SP') return 'SP'
  return jenis ?? ''
}

function formatWib(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

export function CollectorPanel() {
  const [view, setView] = useState<View>('list')
  const [q, setQ] = useState('')
  const [pool, setPool] = useState<PoolItem[]>([])
  const [detail, setDetail] = useState<CifDetail | null>(null)
  const [jenis, setJenis] = useState('TELEPON')
  const [keterangan, setKeterangan] = useState('')
  const [foto, setFoto] = useState<File | null>(null)
  const [denah, setDenah] = useState<DenahPoint[]>([])
  const [fotoPopup, setFotoPopup] = useState<string | null>(null)
  const [angsuran, setAngsuran] = useState<AngsuranView | null>(null)
  const [flags, setFlags] = useState<PantauFlags | null>(null)
  const [pantauMode, setPantauMode] = useState<'NPL' | 'SETORAN'>('NPL')
  const [pantauRows, setPantauRows] = useState<PantauRow[]>([])
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const pantauVisible = Boolean(flags?.nplOn || flags?.setoranOn)

  const loadPool = async (query = q) => {
    const items = await readJson<PoolItem[]>(
      await fetch(`/api/collector/pool?q=${encodeURIComponent(query)}`, { credentials: 'include' }),
    )
    setPool(items)
  }

  const loadFlags = async () => {
    const data = await readJson<PantauFlags>(
      await fetch('/api/collector/pantau/flags', { credentials: 'include' }),
    )
    setFlags(data)
    if (data.nplOn) setPantauMode('NPL')
    else if (data.setoranOn) setPantauMode('SETORAN')
  }

  useEffect(() => {
    void loadPool('').catch((err) => setError(err instanceof Error ? err.message : 'Gagal memuat pool.'))
    void loadFlags().catch(() => undefined)
  }, [])

  const openCif = async (cif: string) => {
    setError(null)
    const data = await readJson<CifDetail>(
      await fetch(`/api/collector/cif/${encodeURIComponent(cif)}`, { credentials: 'include' }),
    )
    setDetail(data)
    setJenis('TELEPON')
    setKeterangan('')
    setFoto(null)
    setView('detail')
  }

  const onSearch = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    try {
      await loadPool(q)
      setView('list')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal mencari.')
    }
  }

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!detail) return
    if (!keterangan.trim()) {
      setError('Keterangan wajib diisi.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      const form = new FormData()
      form.append('jenis', jenis)
      form.append('keterangan', keterangan.trim())
      if (foto) {
        form.append('foto', await prepareCollectorPhoto(foto))
      }
      await readJson<{ message: string }>(
        await fetch(`/api/collector/cif/${encodeURIComponent(detail.cif)}/feedback`, {
          method: 'POST',
          credentials: 'include',
          body: form,
        }),
      )
      setKeterangan('')
      setFoto(null)
      await openCif(detail.cif)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal mengirim feedback.')
    } finally {
      setBusy(false)
    }
  }

  const openGmap = async () => {
    if (!detail) return
    setError(null)
    try {
      const points = await readJson<DenahPoint[]>(
        await fetch(`/api/collector/cif/${encodeURIComponent(detail.cif)}/denah`, {
          credentials: 'include',
        }),
      )
      setDenah(points)
      if (points.length === 0) {
        setError('Belum ada lokasi dengan koordinat')
        return
      }
      setView('gmap')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal memuat Gmap.')
    }
  }

  const openAngsuran = async () => {
    if (!detail) return
    setError(null)
    try {
      const data = await readJson<AngsuranView>(
        await fetch(`/api/collector/cif/${encodeURIComponent(detail.cif)}/angsuran`, {
          credentials: 'include',
        }),
      )
      setAngsuran(data)
      setView('angsuran')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Tidak ada angsuran jatuh tempo/tunggak')
    }
  }

  const openPantau = async (mode: 'NPL' | 'SETORAN') => {
    setError(null)
    setPantauMode(mode)
    try {
      const rows = await readJson<PantauRow[]>(
        await fetch(`/api/collector/pantau?mode=${mode}`, { credentials: 'include' }),
      )
      setPantauRows(rows)
      setView('pantau')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal memuat Pantau.')
    }
  }

  const openFoto = async (point: DenahPoint) => {
    if (!detail || !point.hasFoto) return
    const url = `/api/collector/cif/${encodeURIComponent(detail.cif)}/denah/foto?label=${encodeURIComponent(point.label)}`
    setFotoPopup(url)
  }

  const defaultPantau = useMemo(() => {
    if (flags?.nplOn) return 'NPL' as const
    if (flags?.setoranOn) return 'SETORAN' as const
    return 'NPL' as const
  }, [flags])

  return (
    <div className="collectorPanel">
      <div className="collectorToolbar">
        <form onSubmit={(e) => void onSearch(e)} className="collectorSearch">
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Cari nama atau norek"
            aria-label="Cari Collector"
          />
          <button type="submit">Cari</button>
        </form>
        {pantauVisible ? (
          <button
            type="button"
            className="ghostBtn"
            title="Pantau"
            onClick={() => void openPantau(defaultPantau)}
          >
            ⚠ Pantau
          </button>
        ) : null}
      </div>

      {error ? <p className="formError">{error}</p> : null}

      {view === 'list' ? (
        <ul className="collectorList">
          {pool.length === 0 ? <li>Tidak ada CIF di pool.</li> : null}
          {pool.map((item) => (
            <li key={item.cif}>
              <button type="button" className="collectorCifBtn" onClick={() => void openCif(item.cif)}>
                {item.label}
              </button>
            </li>
          ))}
        </ul>
      ) : null}

      {view === 'detail' && detail ? (
        <div>
          <button type="button" className="ghostBtn" onClick={() => setView('list')}>
            Kembali
          </button>
          <h2>{detail.nama}</h2>
          <p className="collectorMeta">{detail.norekAktif}</p>
          <div className="collectorActions">
            <button
              type="button"
              disabled={!detail.hasDenah}
              title={!detail.hasDenah ? 'Belum ada lokasi dengan koordinat' : 'Gmap'}
              onClick={() => void openGmap()}
            >
              {detail.hasDenah ? '📍 Gmap' : 'Gmap'}
            </button>
            <button
              type="button"
              disabled={!detail.hasAngsuran}
              title={
                !detail.hasAngsuran
                  ? 'Tidak ada angsuran jatuh tempo/tunggak'
                  : 'Angsuran'
              }
              onClick={() => void openAngsuran()}
            >
              Angsuran
            </button>
          </div>
          {detail.latest ? (
            <div className="collectorLatest">
              <strong>Feedback terakhir</strong>
              <p>
                {jenisLabel(detail.latest.jenis)} · {formatWib(detail.latest.submittedAt)} ·{' '}
                {detail.latest.submitterName}
              </p>
              <p>{detail.latest.keterangan}</p>
              {detail.latest.hasFoto ? (
                <img
                  className="collectorThumb"
                  src={`/api/collector/cif/${encodeURIComponent(detail.cif)}/feedback/latest-foto`}
                  alt="Foto feedback terakhir"
                />
              ) : null}
            </div>
          ) : (
            <p>Belum ada feedback.</p>
          )}
          <form onSubmit={(e) => void onSubmit(e)} className="collectorForm">
            <label>
              Jenis
              <select value={jenis} onChange={(e) => setJenis(e.target.value)}>
                <option value="TELEPON">Telepon</option>
                <option value="KUNJUNGAN">Kunjungan</option>
                <option value="SP">SP</option>
              </select>
            </label>
            <label>
              Keterangan
              <textarea
                value={keterangan}
                maxLength={500}
                required
                onChange={(e) => setKeterangan(e.target.value)}
              />
            </label>
            <label>
              Foto (opsional, maks. 100 KB)
              <input
                type="file"
                accept="image/*"
                onChange={(e) => setFoto(e.target.files?.[0] ?? null)}
              />
            </label>
            <button type="submit" disabled={busy}>
              Kirim
            </button>
          </form>
        </div>
      ) : null}

      {view === 'gmap' && detail ? (
        <div>
          <button type="button" className="ghostBtn" onClick={() => setView('detail')}>
            Kembali
          </button>
          <h2>Gmap — {detail.nama}</h2>
          <ul className="collectorList">
            {denah.map((point) => (
              <li key={point.label} className="collectorDenahRow">
                <button
                  type="button"
                  className="collectorCifBtn"
                  onClick={() =>
                    window.open(
                      `https://www.google.com/maps?q=${point.lat},${point.lng}`,
                      '_blank',
                      'noopener,noreferrer',
                    )
                  }
                >
                  {point.label}
                </button>
                {point.hasFoto && detail ? (
                  <button
                    type="button"
                    className="collectorDenahThumbBtn"
                    title="Lihat foto lokasi"
                    onClick={() => void openFoto(point)}
                  >
                    <img
                      className="collectorDenahThumb"
                      src={`/api/collector/cif/${encodeURIComponent(detail.cif)}/denah/foto?label=${encodeURIComponent(point.label)}`}
                      alt={`Foto ${point.label}`}
                    />
                  </button>
                ) : null}
              </li>
            ))}
          </ul>
        </div>
      ) : null}

      {view === 'angsuran' && angsuran ? (
        <div>
          <button type="button" className="ghostBtn" onClick={() => setView('detail')}>
            Kembali
          </button>
          <h2>Angsuran — {angsuran.nama}</h2>
          <p className="collectorMeta">No HP: {angsuran.noHp || '—'}</p>
          <p className="collectorMeta">{angsuran.alamat || '—'}</p>
          {angsuran.asOf ? <p className="collectorMeta">As of {angsuran.asOf}</p> : null}
          {angsuran.sections.length === 0
            || angsuran.sections.every((section) => section.rows.length === 0) ? (
            <p>Tidak ada angsuran jatuh tempo/tunggak</p>
          ) : (
            angsuran.sections.map((section) => (
              <section key={section.norek} className="collectorAngsuran">
                <h3>{section.norek}</h3>
                <div className="collectorTableWrap">
                  <table>
                    <thead>
                      <tr>
                        <th>No. Angs.</th>
                        <th>Tgl JTO</th>
                        <th>Hari Tunggak</th>
                        <th>Tgk Pokok</th>
                        <th>Tgk Bunga</th>
                        <th>Denda</th>
                        <th>Total Tgk</th>
                        <th>KOL</th>
                        <th>KOL CIF</th>
                      </tr>
                    </thead>
                    <tbody>
                      {section.rows.map((row) => (
                        <tr key={`${row.norek}-${row.noAngsuran}`}>
                          <td>{row.noAngsuran}</td>
                          <td>{row.tglJatuhTempo}</td>
                          <td>{row.hariTunggak}</td>
                          <td>{row.sisaPokok}</td>
                          <td>{row.sisaBunga}</td>
                          <td>{row.denda}</td>
                          <td>{row.totalTgk}</td>
                          <td>{row.kolSaatIni ?? ''}</td>
                          <td>{row.kolCif ?? ''}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            ))
          )}
        </div>
      ) : null}

      {view === 'pantau' ? (
        <div>
          <button type="button" className="ghostBtn" onClick={() => setView('list')}>
            Kembali
          </button>
          <h2>Pantau</h2>
          <div className="collectorActions">
            {flags?.nplOn ? (
              <button
                type="button"
                className={pantauMode === 'NPL' ? 'tab active' : 'tab'}
                onClick={() => void openPantau('NPL')}
              >
                Cek NPL
              </button>
            ) : null}
            {flags?.setoranOn ? (
              <button
                type="button"
                className={pantauMode === 'SETORAN' ? 'tab active' : 'tab'}
                onClick={() => void openPantau('SETORAN')}
              >
                Cek Setoran
              </button>
            ) : null}
          </div>
          <div className="collectorTableWrap">
            <table>
              <thead>
                <tr>
                  <th>Nama</th>
                  <th>Norek</th>
                  {pantauMode === 'SETORAN' ? <th>Saldo titipan</th> : <th>Hari tunggak</th>}
                </tr>
              </thead>
              <tbody>
                {pantauRows.map((row) => (
                  <tr key={`${pantauMode}-${row.norek}`}>
                    <td>
                      <button type="button" className="collectorCifBtn" onClick={() => void openCif(row.cif)}>
                        {row.nama}
                      </button>
                    </td>
                    <td>{row.norek}</td>
                    <td>{pantauMode === 'SETORAN' ? row.saldoTitipan : row.hariTunggak}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : null}

      {fotoPopup ? (
        <div className="collectorFotoModal" onClick={() => setFotoPopup(null)} role="presentation">
          <img src={fotoPopup} alt="Foto lokasi" onClick={(e) => e.stopPropagation()} />
          <button type="button" className="ghostBtn" onClick={() => setFotoPopup(null)}>
            Tutup
          </button>
        </div>
      ) : null}
    </div>
  )
}
