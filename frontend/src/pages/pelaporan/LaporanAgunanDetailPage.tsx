import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Dropdown,
  Modal,
  Space,
  Spin,
  Tag,
  Typography,
} from 'antd'
import type { MenuProps } from 'antd'
import {
  fetchLaporanAgunanFotoBlob,
  getLaporanAgunanDetail,
  type LaporanAgunanDetail,
  type LaporanAgunanFotoItem,
} from '../../api/laporanAgunan'
import {
  exportLaporanAgunanDetailExcel,
  exportLaporanAgunanDetailPdf,
} from '../../utils/laporanAgunanExport'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const [y, m, d] = datePart.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatDateTimeId(iso: string | null | undefined) {
  if (!iso) return '—'
  try {
    const dt = new Date(iso)
    if (Number.isNaN(dt.getTime())) return iso
    return dt.toLocaleString('id-ID', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return iso
  }
}

function dash(v: string | number | null | undefined) {
  if (v == null || v === '') return '—'
  return String(v)
}

function classifyLoadError(msg: string): { type: 'warning' | 'error'; title: string } {
  const lower = msg.toLowerCase()
  if (lower.includes('draft') || lower.includes('tidak complete')) {
    return { type: 'warning', title: 'Agunan tidak dapat ditampilkan' }
  }
  if (lower.includes('tidak ditemukan') || lower.includes('not found')) {
    return { type: 'error', title: 'Agunan tidak ditemukan' }
  }
  if (lower.includes('akses') || lower.includes('izin') || lower.includes('forbidden')) {
    return { type: 'error', title: 'Akses ditolak' }
  }
  return { type: 'error', title: 'Gagal memuat detail' }
}

type FotoBlobState = {
  url: string | null
  error: string | null
  loading: boolean
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <span className={styles.fieldLabel}>{label}</span>
      <div className={styles.fieldValue}>{children}</div>
    </div>
  )
}

export function LaporanAgunanDetailPage() {
  const { message } = App.useApp()
  const { agunanId: rawId } = useParams()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const cabangQuery = searchParams.get('cabang')?.trim() || null
  const consoleHref = cabangQuery
    ? `/pelaporan/agunan?cabang=${encodeURIComponent(cabangQuery)}`
    : '/pelaporan/agunan'
  const agunanId = Number(rawId)
  const idValid = Number.isFinite(agunanId) && agunanId > 0

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<LaporanAgunanDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)

  const [fotoBlobs, setFotoBlobs] = useState<Record<number, FotoBlobState>>({})
  const [preview, setPreview] = useState<{
    url: string
    title: string
  } | null>(null)

  const load = useCallback(async () => {
    if (!idValid) {
      setData(null)
      setLoadError('ID agunan tidak valid.')
      return
    }
    setLoading(true)
    setLoadError(null)
    try {
      const detail = await getLaporanAgunanDetail(agunanId)
      setData(detail)
    } catch (err) {
      setData(null)
      const msg = err instanceof Error ? err.message : 'Gagal memuat detail agunan'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [idValid, agunanId])

  useEffect(() => {
    void load()
  }, [load])

  // Muat binary foto via credentials → object URL (bukan hanya jumlah).
  useEffect(() => {
    if (!data?.foto?.length || !idValid) {
      setFotoBlobs({})
      return
    }

    let cancelled = false
    const createdUrls: string[] = []
    const fotoList = data.foto

    setFotoBlobs(
      Object.fromEntries(
        fotoList.map((f) => [f.id, { url: null, error: null, loading: true }]),
      ),
    )

    void (async () => {
      await Promise.all(
        fotoList.map(async (f: LaporanAgunanFotoItem) => {
          try {
            const blob = await fetchLaporanAgunanFotoBlob(agunanId, f.id)
            if (cancelled) return
            const url = URL.createObjectURL(blob)
            if (cancelled) {
              URL.revokeObjectURL(url)
              return
            }
            createdUrls.push(url)
            setFotoBlobs((prev) => ({
              ...prev,
              [f.id]: { url, error: null, loading: false },
            }))
          } catch (err) {
            if (cancelled) return
            const msg = err instanceof Error ? err.message : 'Gagal memuat foto'
            setFotoBlobs((prev) => ({
              ...prev,
              [f.id]: { url: null, error: msg, loading: false },
            }))
          }
        }),
      )
    })()

    return () => {
      cancelled = true
      for (const u of createdUrls) URL.revokeObjectURL(u)
    }
  }, [data?.foto, agunanId, idValid])

  const errMeta = loadError ? classifyLoadError(loadError) : null

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Data detail belum tersedia untuk diekspor')
          return
        }
        try {
          await exportLaporanAgunanDetailExcel(data)
          message.success('Excel detail agunan berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Data detail belum tersedia untuk diekspor')
          return
        }
        try {
          await exportLaporanAgunanDetailPdf(data)
          message.success('PDF detail agunan berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Agunan — Detail
          </Title>
          <p className={styles.subtitle}>
            Ringkasan data agunan Complete (read-only) beserta foto terlampir.
          </p>
        </div>
        <Space wrap>
          {data?.status ? <Tag color="blue">{data.status}</Tag> : null}
          {data?.nomorPolisi ? (
            <Tag color="default">{data.nomorPolisi}</Tag>
          ) : null}
          <Dropdown
            menu={{ items: exportMenu }}
            placement="bottomRight"
            disabled={!data}
          >
            <Button type="primary" disabled={!data}>
              Export
            </Button>
          </Dropdown>
        </Space>
      </div>

      {!idValid && !loading ? (
        <Alert
          type="error"
          showIcon
          className={styles.errorAlert}
          message="ID agunan tidak valid"
          description="Parameter ID pada URL kosong atau bukan angka yang valid. Buka ulang dari console laporan agunan."
          action={
            <Button size="small" onClick={() => navigate(consoleHref)}>
              Kembali
            </Button>
          }
        />
      ) : null}

      {loadError && idValid && !loading ? (
        <Alert
          type={errMeta?.type ?? 'error'}
          showIcon
          className={styles.errorAlert}
          message={errMeta?.title ?? 'Gagal memuat detail'}
          description={loadError}
          action={
            <Space wrap>
              <Button size="small" onClick={() => void load()}>
                Coba lagi
              </Button>
              <Button size="small" onClick={() => navigate(consoleHref)}>
                Kembali
              </Button>
            </Space>
          }
        />
      ) : null}

      <Spin spinning={loading}>
        {data ? (
          <>
            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Ringkasan</p>
              <div className={styles.detailGrid}>
                <Field label="No. Rekening Kredit">
                  {dash(data.nomorRekeningKredit)}
                </Field>
                <Field label="Status">{dash(data.status)}</Field>
                <Field label="ID Agunan">{data.id}</Field>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Data Kendaraan</p>
              <div className={styles.detailGrid}>
                <Field label="Jenis Kendaraan">{dash(data.jenisKendaraan)}</Field>
                <Field label="Merk">{dash(data.merk)}</Field>
                <Field label="Type">{dash(data.tipe)}</Field>
                <Field label="Tahun Pembuatan">{dash(data.tahunPembuatan)}</Field>
                <Field label="Nomor Polisi">{dash(data.nomorPolisi)}</Field>
                <Field label="Warna">{dash(data.warna)}</Field>
                <Field label="Nomor Mesin">{dash(data.nomorMesin)}</Field>
                <Field label="Nomor Rangka">{dash(data.nomorRangka)}</Field>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>STNK</p>
              <div className={styles.detailGrid}>
                <Field label="Nomor STNK">{dash(data.stnkNomor)}</Field>
                <Field label="Tanggal Berlaku (mulai)">
                  {formatDateId(data.stnkBerlakuMulai)}
                </Field>
                <Field label="s/d (Tanggal berakhir)">
                  {formatDateId(data.stnkBerlakuSampai)}
                </Field>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>BPKB</p>
              <div className={styles.detailGrid}>
                <Field label="Atas Nama">{dash(data.bpkbAtasNama)}</Field>
                <Field label="Nomor BPKB">{dash(data.bpkbNomor)}</Field>
                <Field label="Tanggal Dikeluarkan">
                  {formatDateId(data.bpkbTanggalDikeluarkan)}
                </Field>
                <Field label="Pemilik">{dash(data.bpkbPemilik)}</Field>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Nilai Taksasi & Keterangan</p>
              <div className={styles.detailGrid}>
                <Field label="Nilai Taksasi">{formatRp(data.nilaiTaksasi)}</Field>
                <Field label="Keterangan">{dash(data.keterangan)}</Field>
                <Field label="Dibuat">{formatDateTimeId(data.createdAt)}</Field>
                <Field label="Diperbarui">{formatDateTimeId(data.updatedAt)}</Field>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Foto Agunan</p>
              {!data.foto?.length ? (
                <Alert
                  type="info"
                  showIcon
                  message="Tidak ada foto"
                  description="Agunan ini belum memiliki foto terlampir."
                />
              ) : (
                <>
                  <p className={styles.hintText}>
                    {data.foto.length} foto. Klik gambar untuk memperbesar.
                  </p>
                  <div className={styles.fotoGrid}>
                    {data.foto.map((f) => {
                      const state = fotoBlobs[f.id]
                      const title = f.originalFilename ?? `Foto ${f.urutan + 1}`
                      return (
                        <button
                          key={f.id}
                          type="button"
                          className={styles.fotoCard}
                          disabled={!state?.url}
                          onClick={() => {
                            if (!state?.url) return
                            setPreview({ url: state.url, title })
                          }}
                          title={state?.url ? `Perbesar: ${title}` : title}
                        >
                          {state?.loading || !state ? (
                            <div className={styles.fotoPlaceholder}>Memuat…</div>
                          ) : state.error ? (
                            <div className={styles.fotoPlaceholder}>{state.error}</div>
                          ) : state.url ? (
                            <>
                              <img src={state.url} alt={title} />
                              <div className={styles.fotoName}>{title}</div>
                            </>
                          ) : (
                            <div className={styles.fotoPlaceholder}>Foto tidak tersedia</div>
                          )}
                        </button>
                      )
                    })}
                  </div>
                </>
              )}
            </div>

            <div className={styles.footerBar}>
              <Button onClick={() => navigate(consoleHref)}>Kembali</Button>
              <Text type="secondary">
                Atau buka <Link to={consoleHref}>console laporan agunan</Link>
              </Text>
            </div>
          </>
        ) : loading ? (
          <div className={styles.loadingPlaceholder}>
            <Text type="secondary">Memuat detail agunan…</Text>
          </div>
        ) : null}
      </Spin>

      <Modal
        open={Boolean(preview)}
        title={preview?.title ?? 'Foto'}
        footer={null}
        onCancel={() => setPreview(null)}
        width="min(880px, 96vw)"
        centered
        destroyOnClose
      >
        {preview ? (
          <img
            src={preview.url}
            alt={preview.title}
            className={styles.fotoPreviewImg}
          />
        ) : null}
      </Modal>
    </div>
  )
}
