import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  Alert,
  Button,
  Dropdown,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import {
  getNominatifKreditDetail,
  type NominatifAgunan,
  type NominatifDetail,
} from '../../api/nominatifKredit'
import {
  exportNominatifDetailExcel,
  exportNominatifDetailPdf,
} from '../../utils/nominatifExport'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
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

export function NominatifKreditDetailPage() {
  const { loanContractId: rawId } = useParams()
  const navigate = useNavigate()
  const loanContractId = Number(rawId)
  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<NominatifDetail | null>(null)

  useEffect(() => {
    if (!Number.isFinite(loanContractId) || loanContractId <= 0) {
      message.error('ID kredit tidak valid')
      return
    }
    let cancelled = false
    const run = async () => {
      setLoading(true)
      try {
        const detail = await getNominatifKreditDetail(loanContractId)
        if (!cancelled) setData(detail)
      } catch (err) {
        if (!cancelled) {
          setData(null)
          message.error(err instanceof Error ? err.message : 'Gagal memuat detail nominatif')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    return () => {
      cancelled = true
    }
  }, [loanContractId])

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!data) return
        try {
          exportNominatifDetailExcel(data)
          message.success('Excel detail nominatif berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: () => {
        if (!data) return
        try {
          exportNominatifDetailPdf(data)
          message.success('PDF detail nominatif berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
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
      align: 'right',
      render: (v: number | null) => formatRp(v),
    },
  ]

  return (
    <div className={styles.page}>
      <Spin spinning={loading}>
        {!loading && data == null ? (
          <Alert
            type="warning"
            showIcon
            message="Detail tidak tersedia"
            description="Kredit tidak ditemukan, masih draft, atau Anda tidak memiliki akses."
            action={
              <Button onClick={() => navigate('/pelaporan/nominatif-kredit')}>Kembali</Button>
            }
          />
        ) : data ? (
          <>
            <div className={styles.header}>
              <div>
                <Title level={3} className={styles.title}>
                  Nominatif Kredit — Detail Rekening
                </Title>
                <p className={styles.subtitle}>
                  Posisi per tanggal sistem {formatDateId(data.tanggalSistem)}. Mutasi rekening ada di
                  Laporan Nasabah.
                </p>
              </div>
              <Space wrap>
                <Tag color={labelStatus(data.status).color}>{labelStatus(data.status).text}</Tag>
                {data.kolSaatIni != null ? <Tag color="blue">KOL {data.kolSaatIni}</Tag> : null}
                <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
                  <Button type="primary">Export</Button>
                </Dropdown>
              </Space>
            </div>

            <div className={styles.summary}>
              <div className={styles.detailCard}>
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
                    <div className={styles.fieldValue}>{formatRp(data.hargaKendaraan)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Uang Muka</span>
                    <div className={styles.fieldValue}>{formatRp(data.uangMuka)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Plafon Kredit</span>
                    <div className={styles.fieldValue}>{formatRp(data.plafon)}</div>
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

              <div className={styles.kpiGrid}>
                <div className={`${styles.kpi} ${styles.kpiPrimary}`}>
                  <span className={styles.kpiLabel}>Outstanding</span>
                  <div className={styles.kpiValue}>{formatRp(data.saldoBerjalan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Sisa Pokok</span>
                  <div className={styles.kpiValue}>{formatRp(data.sisaPokok)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Sisa Bunga</span>
                  <div className={styles.kpiValue}>{formatRp(data.sisaBunga)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Denda</span>
                  <div className={styles.kpiValue}>{formatRp(data.denda)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Saldo Titipan</span>
                  <div className={styles.kpiValue}>{formatRp(data.saldoTitipan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>PPKA Tercatat</span>
                  <div className={styles.kpiValue}>{formatRp(data.saldoPpkaTercatat)}</div>
                </div>
              </div>
            </div>

            <div className={styles.tableCard} style={{ marginBottom: 16 }}>
              <p className={styles.sectionTitle}>Ringkasan Jadwal Angsuran</p>
              <div className={styles.detailGrid} style={{ marginBottom: 12 }}>
                <div>
                  <span className={styles.fieldLabel}>Total Angsuran</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.totalAngsuran}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Lunas</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.lunas}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Belum Jatuh Tempo</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.belumJatuhTempo}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Jatuh Tempo</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.jatuhTempo}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Tunggak</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.tunggak}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Sebagian</span>
                  <div className={styles.fieldValue}>{data.jadwalRingkas.sebagian}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Angsuran Pokok / Bulan</span>
                  <div className={styles.fieldValue}>
                    {formatRp(data.jadwalRingkas.angsuranPokokBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Angsuran Bunga / Bulan</span>
                  <div className={styles.fieldValue}>
                    {formatRp(data.jadwalRingkas.angsuranBungaBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Total Angsuran / Bulan</span>
                  <div className={styles.fieldValue}>
                    {formatRp(data.jadwalRingkas.totalAngsuranBulan)}
                  </div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Total Kewajiban Angsuran</span>
                  <div className={styles.fieldValue}>
                    {formatRp(data.jadwalRingkas.totalKewajibanAngsuran)}
                  </div>
                </div>
              </div>
              <Text type="secondary">
                Tabel jadwal penuh ada di menu Jadwal Angsuran / Laporan Angsuran — bukan di nominatif.
              </Text>
            </div>

            <div className={styles.tableCard}>
              <p className={styles.sectionTitle}>Agunan (status Complete)</p>
              {data.agunan.length === 0 ? (
                <Alert
                  type="info"
                  showIcon
                  message="Tidak ada agunan complete"
                  description="Agunan draft tidak ditampilkan di laporan ini."
                />
              ) : (
                <Table
                  rowKey="id"
                  size="middle"
                  pagination={false}
                  columns={agunanColumns}
                  dataSource={data.agunan}
                  scroll={{ x: 900 }}
                />
              )}
            </div>

            <div className={styles.footerBar}>
              <Button onClick={() => navigate('/pelaporan/nominatif-kredit')}>Kembali</Button>
              <Text type="secondary" style={{ marginLeft: 12 }}>
                Atau buka{' '}
                <Link to="/pelaporan/nominatif-kredit">console nominatif</Link>
              </Text>
            </div>
          </>
        ) : null}
      </Spin>
    </div>
  )
}
