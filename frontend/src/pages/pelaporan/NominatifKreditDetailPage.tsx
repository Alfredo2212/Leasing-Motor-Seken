import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Dropdown,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import {
  getNominatifKreditDetail,
  isNominatifPosisi,
  type NominatifAgunan,
  type NominatifAngsuranRiwayat,
  type NominatifDetail,
  type NominatifJadwalBerjalanBaris,
  type NominatifJadwalRingkas,
} from '../../api/nominatifKredit'
import {
  labelStatusAngsuran,
  statusTagColorAngsuran,
} from '../../components/JadwalNotebookPreview'
import {
  exportNominatifDetailExcel,
  exportNominatifDetailPdf,
  exportNominatifJadwalBerjalanExcel,
  exportNominatifJadwalBerjalanPdf,
} from '../../utils/nominatifExport'
import { formatRp } from '../../utils/formatMoney'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography

const EMPTY_JADWAL: NominatifJadwalRingkas = {
  totalAngsuran: 0,
  lunas: 0,
  belumJatuhTempo: 0,
  jatuhTempo: 0,
  tunggak: 0,
  sebagian: 0,
  angsuranPokokBulan: 0,
  angsuranBungaBulan: 0,
  totalAngsuranBulan: 0,
  totalKewajibanAngsuran: 0,
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function labelStatus(status: string) {
  switch (status) {
    case 'ACTIVE':
      return { text: 'Aktif', color: 'green' }
    case 'PAID_OFF':
      return { text: 'Lunas', color: 'blue' }
    case 'MENUNGGU_OTORISASI_DROPPING':
      return { text: 'Menunggu Otorisasi', color: 'gold' }
    case 'DITOLAK':
      return { text: 'Ditolak', color: 'red' }
    default:
      return { text: status, color: 'default' }
  }
}

function labelSumberAlokasi(sumber: string | null | undefined) {
  switch ((sumber ?? '').toUpperCase()) {
    case 'AUTO_DEBET':
      return 'Auto Debet'
    case 'MANUAL_DEBET':
      return 'Manual Debet'
    case 'PELUNASAN_DIPERCEPAT':
      return 'Pelunasan Dipercepat'
    default:
      return sumber && sumber.trim() !== '' ? sumber : '—'
  }
}

function classifyLoadError(msg: string): { type: 'warning' | 'error'; title: string } {
  const lower = msg.toLowerCase()
  if (lower.includes('draft')) {
    return { type: 'warning', title: 'Kredit draft tidak ditampilkan' }
  }
  if (lower.includes('tidak ditemukan') || lower.includes('not found')) {
    return { type: 'error', title: 'Kredit tidak ditemukan' }
  }
  if (lower.includes('akses') || lower.includes('izin') || lower.includes('forbidden')) {
    return { type: 'error', title: 'Akses ditolak' }
  }
  return { type: 'error', title: 'Gagal memuat detail' }
}

export function NominatifKreditDetailPage() {
  const { message } = App.useApp()
  const { loanContractId: rawId } = useParams()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const loanContractId = Number(rawId)
  const idValid = Number.isFinite(loanContractId) && loanContractId > 0
  const posisiQueryRaw = searchParams.get('posisi')
  const posisiQuery = isNominatifPosisi(posisiQueryRaw) ? posisiQueryRaw : null
  const cabangQuery = searchParams.get('cabang')?.trim() || null
  const consoleHref = (() => {
    const qs = new URLSearchParams()
    if (posisiQuery) qs.set('posisi', posisiQuery)
    if (cabangQuery) qs.set('cabang', cabangQuery)
    const suffix = qs.toString()
    return suffix ? `/pelaporan/nominatif-kredit?${suffix}` : '/pelaporan/nominatif-kredit'
  })()

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<NominatifDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(async () => {
    if (!idValid) {
      setData(null)
      setLoadError('ID kredit tidak valid.')
      return
    }
    setLoading(true)
    setLoadError(null)
    try {
      const detail = await getNominatifKreditDetail(loanContractId, posisiQuery)
      setData(detail)
    } catch (err) {
      setData(null)
      const msg = err instanceof Error ? err.message : 'Gagal memuat detail nominatif'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [idValid, loanContractId, posisiQuery, message])

  useEffect(() => {
    void load()
  }, [load])

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: () => {
        if (!data) return
        void (async () => {
          try {
            await exportNominatifDetailExcel(data)
            message.success('Excel detail nominatif berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: () => {
        if (!data) return
        void (async () => {
          try {
            await exportNominatifDetailPdf(data)
            message.success('PDF detail nominatif berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  const jadwalBerjalanExportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: () => {
        if (!data) return
        void (async () => {
          try {
            await exportNominatifJadwalBerjalanExcel(data)
            message.success('Excel jadwal angsuran berjalan berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: () => {
        if (!data) return
        void (async () => {
          try {
            await exportNominatifJadwalBerjalanPdf(data)
            message.success('PDF jadwal angsuran berjalan berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  const agunanColumns: ColumnsType<NominatifAgunan> = [
    {
      title: 'Jenis',
      dataIndex: 'jenisKendaraan',
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Merk / Tipe',
      render: (_, r) => [r.merk, r.tipe].filter(Boolean).join(' ') || '—',
    },
    {
      title: 'Tahun',
      dataIndex: 'tahunPembuatan',
      width: 80,
      align: 'center',
      render: (v: number | null) => (v == null ? '—' : v),
    },
    {
      title: 'No. Polisi',
      dataIndex: 'nomorPolisi',
      render: (v: string | null) => v || '—',
    },
    {
      title: 'No. Mesin',
      dataIndex: 'nomorMesin',
      ellipsis: true,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'No. Rangka',
      dataIndex: 'nomorRangka',
      ellipsis: true,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Nilai Taksasi',
      dataIndex: 'nilaiTaksasi',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
  ]

  const jadwalBerjalanColumns: ColumnsType<NominatifJadwalBerjalanBaris> = [
    {
      title: 'No.',
      dataIndex: 'noAngsuran',
      width: 56,
      align: 'center',
    },
    {
      title: 'Tgl Jatuh Tempo',
      dataIndex: 'tglJatuhTempo',
      width: 120,
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Pokok',
      dataIndex: 'pokok',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Bunga',
      dataIndex: 'bunga',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total',
      dataIndex: 'total',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa Pokok',
      dataIndex: 'sisaPokok',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa Bunga',
      dataIndex: 'sisaBunga',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'denda',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Hari Tunggak',
      dataIndex: 'hariTunggak',
      width: 100,
      align: 'center',
      render: (v: number) => v ?? 0,
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 140,
      render: (v: string) => (
        <Tag color={statusTagColorAngsuran(v)}>{labelStatusAngsuran(v)}</Tag>
      ),
    },
  ]

  const riwayatColumns: ColumnsType<NominatifAngsuranRiwayat> = [
    {
      title: 'Tanggal',
      dataIndex: 'businessDate',
      width: 100,
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Sumber',
      dataIndex: 'sumber',
      width: 140,
      render: (v: string) => labelSumberAlokasi(v),
    },
    {
      title: 'Potong Pokok',
      dataIndex: 'potongPokok',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Bunga',
      dataIndex: 'potongBunga',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'potongDenda',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total',
      dataIndex: 'totalPotong',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Titipan sblm/sdh',
      key: 'titipan',
      width: 280,
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_, r) =>
        `${formatRp(r.saldoTitipanSebelum)} → ${formatRp(r.saldoTitipanSesudah)}`,
    },
    {
      title: 'Status sblm→sdh',
      key: 'statusTransisi',
      width: 160,
      render: (_, r) =>
        `${labelStatusAngsuran(r.statusBarisSebelum)} → ${labelStatusAngsuran(r.statusBarisSesudah)}`,
    },
    {
      title: 'Keterangan',
      dataIndex: 'keterangan',
      ellipsis: true,
      render: (v: string | null) => v || '—',
    },
  ]

  const jadwal = data?.jadwalRingkas ?? EMPTY_JADWAL
  const jadwalBerjalan = data?.jadwalBerjalan
  const barisJadwal = jadwalBerjalan?.baris ?? []
  const posisiJadwal = jadwalBerjalan?.posisi ?? null
  const agunan = data?.agunan ?? []
  const errMeta = loadError ? classifyLoadError(loadError) : null

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Nominatif Kredit — Detail Rekening
          </Title>
          <p className={styles.subtitle}>
            Satu rekening/kontrak kredit. Mutasi rekening ada di Laporan Nasabah.
          </p>
        </div>
        <Space wrap>
          {data ? (
            <>
              <Tag color={labelStatus(data.status).color}>{labelStatus(data.status).text}</Tag>
              {data.kolSaatIni != null ? <Tag color="blue">KOL {data.kolSaatIni}</Tag> : null}
              {data.kolCif != null ? <Tag color="geekblue">KOL CIF {data.kolCif}</Tag> : null}
            </>
          ) : null}
          <Dropdown menu={{ items: exportMenu }} placement="bottomRight" disabled={!data}>
            <Button type="primary" disabled={!data}>
              Export
            </Button>
          </Dropdown>
        </Space>
      </div>

      {data?.posisi && data.tanggalTutupBuku ? (
        <Alert
          type="info"
          showIcon
          className={styles.posisiAlert}
          message={`Posisi awal hari ${formatDateId(data.posisi)}. Angka setelah tutup buku ${formatDateId(data.tanggalTutupBuku)}.`}
          description="Sisa Pokok Efektif = sisa pokok yang belum dibayar dengan jatuh tempo setelah tanggal posisi."
        />
      ) : null}

      {loadError && !loading ? (
        <Alert
          type={errMeta?.type ?? 'error'}
          showIcon
          className={styles.errorAlert}
          message={errMeta?.title ?? 'Gagal memuat detail'}
          description={loadError}
          action={
            <Space wrap>
              {idValid ? (
                <Button size="small" onClick={() => void load()}>
                  Coba lagi
                </Button>
              ) : null}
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
            <div className={styles.summary}>
              <div className={styles.detailCard}>
                <p className={styles.sectionTitle}>Identitas Rekening & Nasabah</p>
                <div className={styles.detailGrid}>
                  <div>
                    <span className={styles.fieldLabel}>No. Rekening Kredit</span>
                    <div className={styles.fieldValue}>{data.nomorRekeningKredit ?? '—'}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Nomor Kontrak</span>
                    <div className={styles.fieldValue}>{data.nomorKontrak ?? '—'}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>No. Referensi</span>
                    <div className={styles.fieldValue}>{data.noReferensiInternal}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Nama Nasabah</span>
                    <div className={styles.fieldValue}>
                      {data.debtorNama ?? '—'}
                      {data.debtorCif ? (
                        <Text type="secondary"> · {data.debtorCif}</Text>
                      ) : null}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>NIK</span>
                    <div className={styles.fieldValue}>{data.debtorNik ?? '—'}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Status / KOL / KOL CIF</span>
                    <div className={styles.fieldValue}>
                      {labelStatus(data.status).text}
                      {data.kolSaatIni != null ? ` · KOL ${data.kolSaatIni}` : ''}
                      {data.kolCif != null ? ` · KOL CIF ${data.kolCif}` : ''}
                    </div>
                  </div>
                </div>
              </div>

              <div className={styles.kpiGrid}>
                <div className={`${styles.kpi} ${styles.kpiPrimary}`}>
                  <span className={styles.kpiLabel}>Sisa Pokok Ef.</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.sisaPokokEff)}
                  </div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Sisa Pokok</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.sisaPokok)}
                  </div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Sisa Bunga</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.sisaBunga)}
                  </div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Denda</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.denda)}
                  </div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Saldo Titipan</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {data.saldoTitipan == null ? '—' : formatRp(data.saldoTitipan)}
                  </div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>PPKA Tercatat</span>
                  <div className={`${styles.kpiValue} ${journalDenseStyles.amountCell}`}>
                    {data.saldoPpkaTercatat == null ? '—' : formatRp(data.saldoPpkaTercatat)}
                  </div>
                </div>
              </div>
            </div>

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Informasi Kredit</p>
              <div className={styles.detailGrid}>
                <div>
                  <span className={styles.fieldLabel}>Produk</span>
                  <div className={styles.fieldValue}>
                    {data.productNama ?? '—'}
                    {data.productKode ? (
                      <Text type="secondary"> ({data.productKode})</Text>
                    ) : null}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Harga Kendaraan</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.hargaKendaraan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Uang Muka</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.uangMuka)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Plafon Kredit</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(data.plafon)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Jangka Waktu</span>
                  <div className={styles.fieldValue}>
                    {data.tenorBulan != null ? `${data.tenorBulan} Bulan` : '—'}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Suku Bunga</span>
                  <div className={styles.fieldValue}>
                    {data.sukuBungaFlat != null
                      ? `${data.sukuBungaFlat}% (${data.metodeBunga || 'FLAT'})`
                      : '—'}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Tanggal Mulai</span>
                  <div className={styles.fieldValue}>{formatDateId(data.tanggalMulai)}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Tanggal Pengajuan</span>
                  <div className={styles.fieldValue}>{formatDateId(data.tanggalPengajuan)}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Target Pencairan</span>
                  <div className={styles.fieldValue}>{formatDateId(data.targetPencairan)}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Tujuan Penggunaan</span>
                  <div className={styles.fieldValue}>{data.tujuanPenggunaan ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Max Hari Tunggak</span>
                  <div className={styles.fieldValue}>{data.maxHariTunggak}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>LTV</span>
                  <div className={styles.fieldValue}>
                    {data.ltvPercent != null ? `${data.ltvPercent}%` : '—'}
                  </div>
                </div>
              </div>
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Ringkasan Jadwal Angsuran</p>
              <div className={styles.ringkasGrid}>
                <div>
                  <span className={styles.fieldLabel}>Total Angsuran</span>
                  <div className={styles.fieldValue}>{jadwal.totalAngsuran}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Lunas</span>
                  <div className={styles.fieldValue}>{jadwal.lunas}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Belum Jatuh Tempo</span>
                  <div className={styles.fieldValue}>{jadwal.belumJatuhTempo}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Jatuh Tempo</span>
                  <div className={styles.fieldValue}>{jadwal.jatuhTempo}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Tunggak</span>
                  <div className={styles.fieldValue}>{jadwal.tunggak}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Sebagian</span>
                  <div className={styles.fieldValue}>{jadwal.sebagian}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Angsuran Pokok / Bulan</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(jadwal.angsuranPokokBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Angsuran Bunga / Bulan</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(jadwal.angsuranBungaBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Total Angsuran / Bulan</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(jadwal.totalAngsuranBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Total Kewajiban Angsuran</span>
                  <div className={`${styles.fieldValue} ${journalDenseStyles.amountCell}`}>
                    {formatRp(jadwal.totalKewajibanAngsuran)}
                  </div>
                </div>
              </div>
              <p className={styles.hintText}>
                Jadwal hidup (sisa, denda, status, riwayat) ada di bawah. Menu Jadwal Angsuran
                menampilkan snapshot kontrak (pokok/bunga/total/JT).
              </p>
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <div
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 8,
                  marginBottom: 4,
                }}
              >
                <p className={styles.sectionTitle} style={{ marginBottom: 0 }}>
                  Jadwal Angsuran Berjalan
                </p>
                <Dropdown
                  menu={{ items: jadwalBerjalanExportMenu }}
                  placement="bottomRight"
                  disabled={!data}
                >
                  <Button disabled={!data}>Export Jadwal Berjalan</Button>
                </Dropdown>
              </div>
              {posisiJadwal?.ringkas ? (
                <Alert
                  type="info"
                  showIcon
                  className={styles.jadwalBerjalanAlert}
                  message={posisiJadwal.ringkas}
                />
              ) : (
                <Alert
                  type="success"
                  showIcon
                  className={styles.jadwalBerjalanAlert}
                  message="Tidak ada angsuran aktif — semua angsuran sudah lunas."
                />
              )}
              {barisJadwal.length === 0 ? (
                <Alert
                  type="info"
                  showIcon
                  message="Belum ada jadwal angsuran"
                  description="Jadwal akan muncul setelah kredit memiliki installment schedule."
                />
              ) : (
                <Table
                  rowKey="id"
                  size="small"
                  pagination={false}
                  columns={jadwalBerjalanColumns}
                  dataSource={barisJadwal}
                  scroll={{ x: 1400 }}
                  rowClassName={(row) => (row.aktif ? styles.jadwalAktifRow : '')}
                  expandable={{
                    expandedRowRender: (row) => {
                      const riwayat = row.riwayat ?? []
                      if (riwayat.length === 0) {
                        return (
                          <div className={styles.riwayatNested}>
                            <p className={styles.riwayatEmpty}>
                              Belum ada riwayat pembayaran untuk angsuran ini.
                            </p>
                          </div>
                        )
                      }
                      return (
                        <div className={styles.riwayatNested}>
                          <Table
                            rowKey="id"
                            size="small"
                            pagination={false}
                            columns={riwayatColumns}
                            dataSource={riwayat}
                            scroll={{ x: 1280 }}
                          />
                        </div>
                      )
                    },
                    rowExpandable: () => true,
                  }}
                />
              )}
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Agunan (status Complete)</p>
              {data.agunanTersedia === false ? (
                <Alert
                  type="info"
                  showIcon
                  message="Agunan tidak tersimpan pada posisi ini."
                />
              ) : agunan.length === 0 ? (
                <Alert
                  type="info"
                  showIcon
                  message="Tidak ada agunan complete"
                  description="Hanya agunan berstatus Complete yang ditampilkan. Agunan draft tidak termasuk."
                />
              ) : (
                <Table
                  rowKey="id"
                  size="middle"
                  pagination={false}
                  columns={agunanColumns}
                  dataSource={agunan}
                  scroll={{ x: 960 }}
                />
              )}
            </div>

            <div className={styles.footerBar}>
              <Button onClick={() => navigate(consoleHref)}>Kembali</Button>
              <Text type="secondary">
                Atau buka <Link to={consoleHref}>console nominatif</Link>
              </Text>
            </div>
          </>
        ) : loading ? (
          <div className={styles.loadingPlaceholder}>
            <Text type="secondary">Memuat detail nominatif…</Text>
          </div>
        ) : null}
      </Spin>
    </div>
  )
}
