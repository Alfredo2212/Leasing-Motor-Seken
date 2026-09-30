import { useEffect, useState } from 'react'
import { Alert, Modal, Spin, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { getJadwalPreview, type JadwalPreview, type JadwalPreviewAngsuranRow } from '../api/kredit'
import styles from './JadwalNotebookPreview.module.css'

const { Title, Text } = Typography

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) {
    // LocalDate "YYYY-MM-DD"
    const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
    if (!m) return iso
    return `${m[3]}/${m[2]}/${m[1]}`
  }
  return d.toLocaleDateString('id-ID')
}

type Props = {
  open: boolean
  loanId: number | null
  onClose: () => void
}

export function JadwalNotebookPreview({ open, loanId, onClose }: Props) {
  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<JadwalPreview | null>(null)

  useEffect(() => {
    if (!open || loanId == null) {
      setData(null)
      return
    }
    let cancelled = false
    const run = async () => {
      setLoading(true)
      try {
        const preview = await getJadwalPreview(loanId)
        if (!cancelled) setData(preview)
      } catch (err) {
        if (!cancelled) {
          setData(null)
          message.error(err instanceof Error ? err.message : 'Gagal memuat preview')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    return () => {
      cancelled = true
    }
  }, [open, loanId])

  const columns: ColumnsType<JadwalPreviewAngsuranRow> = [
    { title: 'No.', dataIndex: 'noAngsuran', width: 64, align: 'center' },
    {
      title: 'Tanggal Jatuh Tempo',
      dataIndex: 'tglJatuhTempo',
      render: (v: string) => formatDate(v),
    },
    {
      title: 'Angsuran Pokok (Rp)',
      dataIndex: 'pokok',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Angsuran Bunga (Rp)',
      dataIndex: 'bunga',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total Angsuran (Rp)',
      dataIndex: 'total',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa Pokok (Rp)',
      dataIndex: 'sisaPokokSetelah',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Status',
      dataIndex: 'statusLabel',
      render: (v: string) => <Tag color="blue">{v}</Tag>,
    },
  ]

  const agunan = data?.agunan?.[0]
  const merkTipe =
    agunan == null
      ? null
      : [agunan.merk, agunan.tipe].filter(Boolean).join(' ') || null

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width="min(1120px, 96vw)"
      destroyOnClose
      title={null}
      zIndex={1100}
      styles={{ body: { paddingTop: 12 } }}
    >
      <Spin spinning={loading}>
        {!loading && data == null ? (
          <Alert
            type="warning"
            showIcon
            message="Preview tidak tersedia"
            description="Pastikan plafon, tenor, suku bunga, dan tanggal mulai sudah diisi."
          />
        ) : data ? (
          <div className={styles.shell}>
            <div className={styles.watermark} aria-hidden>
              <span className={styles.watermarkText}>PREVIEW</span>
            </div>

            <div className={styles.header}>
              <div>
                <Title level={3} className={styles.title}>
                  Jadwal Angsuran Kredit
                </Title>
                <p className={styles.subtitle}>
                  Estimasi jadwal berdasarkan data draft — belum resmi setelah otorisasi.
                </p>
              </div>
              <div className={styles.badgeRow}>
                <Tag color="gold">PREVIEW</Tag>
                <Tag>{data.loanStatus}</Tag>
              </div>
            </div>

            <div className={styles.summary}>
              <div className={styles.detailCard}>
                <div className={styles.detailGrid}>
                  <div>
                    <span className={styles.fieldLabel}>No. Referensi</span>
                    <div className={styles.fieldValue}>{data.noReferensiInternal}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Nomor Kontrak</span>
                    <div className={`${styles.fieldValue} ${styles.muted}`}>
                      {data.nomorKontrakNote}
                    </div>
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
                        ? `${data.sukuBungaFlat} % p.a. (${data.metodeBunga || 'FLAT'})`
                        : '—'}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Tanggal Mulai / JT Pertama</span>
                    <div className={styles.fieldValue}>{formatDate(data.tanggalMulai)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Tanggal Pengajuan</span>
                    <div className={styles.fieldValue}>{formatDate(data.tanggalPengajuan)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Target Pencairan</span>
                    <div className={styles.fieldValue}>{formatDate(data.targetPencairan)}</div>
                  </div>
                </div>

                {merkTipe || agunan?.nomorPolisi ? (
                  <div className={styles.agunanLine}>
                    <Text strong>Agunan: </Text>
                    {merkTipe ?? '—'}
                    {agunan?.nomorPolisi ? ` · ${agunan.nomorPolisi}` : ''}
                    {agunan?.jenisKendaraan ? ` · ${agunan.jenisKendaraan}` : ''}
                  </div>
                ) : null}

                {data.biaya.length > 0 ? (
                  <div className={styles.agunanLine}>
                    <Text strong>Biaya</Text>
                    <ul className={styles.biayaList}>
                      {data.biaya.map((b, i) => (
                        <li key={`${b.nama ?? 'biaya'}-${i}`}>
                          <span>{b.nama ?? 'Biaya'}</span>
                          <span>{formatRp(b.nominal)}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ) : null}
              </div>

              <div className={styles.kpiGrid}>
                <div className={`${styles.kpi} ${styles.kpiPrimary}`}>
                  <span className={styles.kpiLabel}>Total Angsuran</span>
                  <div className={styles.kpiValue}>{formatRp(data.totalAngsuran)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Angsuran Pokok / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.angsuranPokokBulan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Angsuran Bunga / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.angsuranBungaBulan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Total Angsuran / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.totalAngsuranBulan)}</div>
                </div>
              </div>
            </div>

            <div className={styles.tableCard}>
              <h4 className={styles.tableTitle}>Tabel Angsuran (Estimasi)</h4>
              <Table
                size="small"
                rowKey="noAngsuran"
                columns={columns}
                dataSource={data.jadwal}
                pagination={{ pageSize: 12, showSizeChanger: false }}
                scroll={{ x: 900 }}
              />
            </div>

            <p className={styles.note}>{data.catatan}</p>
          </div>
        ) : (
          <div style={{ minHeight: 160 }} />
        )}
      </Spin>
    </Modal>
  )
}
