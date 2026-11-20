import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { prepareBapPhoto } from './bapImage'

type BapFields = {
  namaDebitur: string
  jenisKendaraan: string
  merk: string
  type: string
  tahunPembuatan: string
  nomorPolisi: string
  nomorMesin: string
  nomorRangka: string
  warna: string
  nomorStnk: string
  tanggalBerlakuStnkMulai: string
  tanggalBerlakuStnkAkhir: string
  bpkbAtasNama: string
  bpkbNomor: string
  bpkbTanggalDikeluarkan: string
  pemilik: string
  nilaiTaksasiHargaPasar: string
  nilaiTaksasiInternet: string
  nilaiTaksasiShowroom: string
  namaShowroom: string
  nilaiTaksasiPenjual: string
  keteranganLainnya: string
}

type ReadyPhoto = { id: string; file: File }

type ListItem = {
  id: number
  namaDebitur: string
  submittedAt: string
  syncStatus: string
}

const EMPTY: BapFields = {
  namaDebitur: '',
  jenisKendaraan: '',
  merk: '',
  type: '',
  tahunPembuatan: '',
  nomorPolisi: '',
  nomorMesin: '',
  nomorRangka: '',
  warna: '',
  nomorStnk: '',
  tanggalBerlakuStnkMulai: '',
  tanggalBerlakuStnkAkhir: '',
  bpkbAtasNama: '',
  bpkbNomor: '',
  bpkbTanggalDikeluarkan: '',
  pemilik: '',
  nilaiTaksasiHargaPasar: '',
  nilaiTaksasiInternet: '',
  nilaiTaksasiShowroom: '',
  namaShowroom: '',
  nilaiTaksasiPenjual: '',
  keteranganLainnya: '',
}

const TEXT_FIELDS: { key: keyof BapFields; label: string }[] = [
  { key: 'jenisKendaraan', label: 'Jenis Kendaraan' },
  { key: 'merk', label: 'Merk' },
  { key: 'type', label: 'Type' },
  { key: 'tahunPembuatan', label: 'Tahun Pembuatan' },
  { key: 'nomorPolisi', label: 'Nomor Polisi' },
  { key: 'nomorMesin', label: 'Nomor Mesin' },
  { key: 'nomorRangka', label: 'Nomor Rangka' },
  { key: 'warna', label: 'Warna' },
  { key: 'nomorStnk', label: 'Nomor STNK' },
  { key: 'bpkbAtasNama', label: 'BPKB Atas Nama' },
  { key: 'bpkbNomor', label: 'BPKB Nomor' },
  { key: 'pemilik', label: 'Pemilik' },
  { key: 'namaShowroom', label: 'Nama Showroom' },
]

const MONEY_FIELDS: { key: keyof BapFields; label: string }[] = [
  { key: 'nilaiTaksasiHargaPasar', label: 'Nilai Taksasi Harga Pasar (Rp)' },
  { key: 'nilaiTaksasiInternet', label: 'Nilai Taksasi Internet (Rp)' },
  { key: 'nilaiTaksasiShowroom', label: 'Nilai Taksasi Showroom (Rp)' },
  { key: 'nilaiTaksasiPenjual', label: 'Nilai Taksasi Penjual (Rp)' },
]

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json().catch(() => ({}))) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

function formatWib(iso: string): string {
  try {
    return new Intl.DateTimeFormat('id-ID', {
      timeZone: 'Asia/Jakarta',
      dateStyle: 'medium',
      timeStyle: 'short',
    }).format(new Date(iso))
  } catch {
    return iso
  }
}

function statusLabel(status: string): string {
  if (status === 'IMPORTED') return 'Sudah masuk kantor'
  if (status === 'IMPORT_FAILED') return 'Gagal tarik'
  return 'Menunggu tarik'
}

function payloadFrom(fields: BapFields): Record<string, string | null> {
  const payload: Record<string, string | null> = {}
  for (const [key, value] of Object.entries(fields)) {
    const text = value.trim()
    payload[key] = text === '' ? null : text
  }
  return payload
}

export function BapPanel() {
  const [fields, setFields] = useState<BapFields>(EMPTY)
  const [photos, setPhotos] = useState<ReadyPhoto[]>([])
  const [items, setItems] = useState<ListItem[]>([])
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [preparing, setPreparing] = useState(false)
  const abortRef = useRef<AbortController | null>(null)

  const totalBytes = useMemo(
    () => photos.reduce((sum, photo) => sum + photo.file.size, 0),
    [photos],
  )

  const load = async () => {
    const body = await readJson<{ items: ListItem[] }>(
      await fetch('/api/bap', { credentials: 'include' }),
    )
    setItems(body.items ?? [])
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await load()
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Gagal memuat daftar BAP.')
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  const setField = (key: keyof BapFields, value: string) => {
    setFields((prev) => ({ ...prev, [key]: value }))
  }

  const onPick = async (list: FileList | null) => {
    if (!list || list.length === 0) return
    setPreparing(true)
    setError(null)
    const next: ReadyPhoto[] = []
    const problems: string[] = []
    for (const file of Array.from(list)) {
      try {
        const prepared = await prepareBapPhoto(file)
        next.push({ id: `${file.name}-${prepared.size}-${Math.random()}`, file: prepared })
      } catch (err) {
        problems.push(
          `${file.name}: ${err instanceof Error ? err.message : 'Foto ditolak.'}`,
        )
      }
    }
    setPhotos((prev) => [...prev, ...next])
    if (problems.length > 0) {
      setError(problems.join(' '))
    }
    setPreparing(false)
  }

  const cancelSend = () => {
    abortRef.current?.abort()
  }

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault()
    if (!fields.namaDebitur.trim()) {
      setError('Nama Debitur wajib diisi.')
      return
    }
    setSubmitting(true)
    setError(null)
    setInfo(null)
    const controller = new AbortController()
    abortRef.current = controller
    try {
      const form = new FormData()
      form.append(
        'payload',
        new Blob([JSON.stringify(payloadFrom(fields))], { type: 'application/json' }),
      )
      for (const photo of photos) {
        form.append('files', photo.file, photo.file.name)
      }
      const body = await readJson<{ message: string }>(
        await fetch('/api/bap', {
          method: 'POST',
          credentials: 'include',
          body: form,
          signal: controller.signal,
        }),
      )
      setInfo(body.message)
      setFields(EMPTY)
      setPhotos([])
      await load()
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') {
        setError('Pengiriman dibatalkan. Batch yang belum selesai tidak disimpan.')
      } else {
        setError(err instanceof Error ? err.message : 'Gagal mengirim BAP.')
      }
    } finally {
      abortRef.current = null
      setSubmitting(false)
    }
  }

  return (
    <div className="bapPanel">
      <h2>Form BAP</h2>
      <p className="faceHint">
        Hanya Nama Debitur yang wajib. Setelah dikirim, BAP tidak bisa diubah — kirim BAP baru jika
        ada koreksi. Waktu submit memakai jam server (WIB).
      </p>
      <form className="bapForm" onSubmit={(event) => void onSubmit(event)}>
        <label>
          Nama Debitur *
          <input
            value={fields.namaDebitur}
            onChange={(event) => setField('namaDebitur', event.target.value)}
            required
            maxLength={160}
          />
        </label>
        <div className="bapGrid">
          {TEXT_FIELDS.map((field) => (
            <label key={field.key}>
              {field.label}
              <input
                value={fields[field.key]}
                onChange={(event) => setField(field.key, event.target.value)}
              />
            </label>
          ))}
          <label>
            Tanggal Berlaku STNK mulai
            <input
              type="date"
              value={fields.tanggalBerlakuStnkMulai}
              onChange={(event) => setField('tanggalBerlakuStnkMulai', event.target.value)}
            />
          </label>
          <label>
            Tanggal Berlaku STNK akhir
            <input
              type="date"
              value={fields.tanggalBerlakuStnkAkhir}
              onChange={(event) => setField('tanggalBerlakuStnkAkhir', event.target.value)}
            />
          </label>
          <label>
            BPKB Tanggal Dikeluarkan
            <input
              type="date"
              value={fields.bpkbTanggalDikeluarkan}
              onChange={(event) => setField('bpkbTanggalDikeluarkan', event.target.value)}
            />
          </label>
          {MONEY_FIELDS.map((field) => (
            <label key={field.key}>
              {field.label}
              <input
                inputMode="decimal"
                value={fields[field.key]}
                onChange={(event) => setField(field.key, event.target.value)}
                placeholder="contoh 15000000"
              />
            </label>
          ))}
        </div>
        <label>
          Keterangan Lainnya
          <textarea
            value={fields.keteranganLainnya}
            onChange={(event) => setField('keteranganLainnya', event.target.value)}
            rows={3}
          />
        </label>

        <div className="bapPhotos">
          <strong>Foto</strong>
          <p className="faceHint">
            Opsional. Beberapa foto sekaligus. JPEG dikecilkan otomatis, maksimal 250 KB per file.
            HEIC dicoba diubah ke JPG.
          </p>
          <input
            type="file"
            accept="image/*,.heic,.heif"
            multiple
            disabled={preparing || submitting}
            onChange={(event) => {
              void onPick(event.target.files)
              event.target.value = ''
            }}
          />
          <p className="bapPhotoMeta">
            {photos.length} foto · {(totalBytes / (1024 * 1024)).toFixed(2)} MB
            {preparing ? ' · menyiapkan foto…' : ''}
          </p>
          {photos.length > 0 ? (
            <ul className="bapPhotoList">
              {photos.map((photo) => (
                <li key={photo.id}>
                  <span>
                    {photo.file.name} ({Math.ceil(photo.file.size / 1024)} KB)
                  </span>
                  <button
                    type="button"
                    className="ghostBtn"
                    onClick={() =>
                      setPhotos((prev) => prev.filter((item) => item.id !== photo.id))
                    }
                    disabled={submitting}
                  >
                    Hapus
                  </button>
                </li>
              ))}
            </ul>
          ) : null}
        </div>

        {error ? <p className="formError">{error}</p> : null}
        {info ? <p className="bapInfo">{info}</p> : null}
        <div className="absensiActions">
          <button type="submit" disabled={submitting || preparing}>
            {submitting ? 'Mengirim…' : 'Kirim'}
          </button>
          {submitting ? (
            <button type="button" className="ghostBtn" onClick={cancelSend}>
              Batal
            </button>
          ) : null}
        </div>
      </form>

      <h2>BAP saya</h2>
      {items.length === 0 ? (
        <p className="faceHint">Belum ada BAP yang Anda kirim.</p>
      ) : (
        <ul className="bapMine">
          {items.map((item) => (
            <li key={item.id}>
              <strong>{item.namaDebitur}</strong>
              <span>
                {formatWib(item.submittedAt)} WIB · {statusLabel(item.syncStatus)}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
