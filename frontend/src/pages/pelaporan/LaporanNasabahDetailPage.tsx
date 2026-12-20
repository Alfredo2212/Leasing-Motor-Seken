import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  Select,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import {
  getLaporanNasabahDetail,
  getLaporanNasabahMutasi,
  type LaporanNasabahDetail,
  type LaporanNasabahMutasiItem,
  type LaporanNasabahRekeningKredit,
} from '../../api/laporanNasabah'
import {
  exportLaporanNasabahDetailExcel,
  exportLaporanNasabahDetailPdf,
  exportLaporanNasabahMutasiExcel,
  exportLaporanNasabahMutasiPdf,
} from '../../utils/laporanNasabahExport'
import { renderClampedText } from '../../components/table/ClampedText'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography
const { RangePicker } = DatePicker

type MutasiFilterValues = {
  range?: [Dayjs, Dayjs]
  norek?: string
}

/** Norek default = loanContractId terkecil (kontrak paling awal). */
function defaultNorek(rekening: LaporanNasabahRekeningKredit[]): string | undefined {
  const withNorek = rekening.filter(
    (r) => r.nomorRekeningKredit && r.nomorRekeningKredit.trim(),
  )
  if (!withNorek.length) return undefined
  const earliest = [...withNorek].sort((a, b) => a.loanContractId - b.loanContractId)[0]
  return earliest.nomorRekeningKredit!.trim()
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

/** HH:MM:SS:cs (centisecond 2 digit), Asia/Jakarta. */
function formatWaktuMutasi(iso: string | null | undefined) {
  if (!iso) return '—'
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return '—'
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(dt)
  const get = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === type)?.value ?? '00'
  const cs = String(Math.floor(dt.getMilliseconds() / 10)).padStart(2, '0')
  return `${get('hour')}:${get('minute')}:${get('second')}:${cs}`
}

function renderMutasiAmount(v: number | null | undefined) {
  return (
    <span className={journalDenseStyles.amountCell} style={{ display: 'inline-block' }}>
      {formatRp(v)}
    </span>
  )
}

function labelStatusKredit(status: string) {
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

function classifyLoadError(msg: string): { type: 'warning' | 'error'; title: string } {
  const lower = msg.toLowerCase()
  if (lower.includes('draft')) {
    return { type: 'warning', title: 'Nasabah draft tidak ditampilkan' }
  }
  if (lower.includes('tidak ditemukan') || lower.includes('not found')) {
    return { type: 'error', title: 'Nasabah tidak ditemukan' }
  }
  if (lower.includes('akses') || lower.includes('izin') || lower.includes('forbidden')) {
    return { type: 'error', title: 'Akses ditolak' }
  }
  return { type: 'error', title: 'Gagal memuat detail' }
}

export function LaporanNasabahDetailPage() {
  const { message } = App.useApp()
  const { debiturId: rawId } = useParams()
  const navigate = useNavigate()
  const debiturId = Number(rawId)
  const idValid = Number.isFinite(debiturId) && debiturId > 0

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<LaporanNasabahDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)

  const [mutasiForm] = Form.useForm<MutasiFilterValues>()
  const [mutasiLoading, setMutasiLoading] = useState(false)
  const [mutasiRows, setMutasiRows] = useState<LaporanNasabahMutasiItem[]>([])
  const [mutasiError, setMutasiError] = useState<string | null>(null)
  const [mutasiMeta, setMutasiMeta] = useState<{ from: string; to: string } | null>(null)
  const [mutasiReady, setMutasiReady] = useState(false)

  const load = useCallback(async () => {
    if (!idValid) {
      setData(null)
      setLoadError('ID nasabah tidak valid.')
      return
    }
    setLoading(true)
    setLoadError(null)
    try {
      const detail = await getLaporanNasabahDetail(debiturId)
      setData(detail)
    } catch (err) {
      setData(null)
      const msg = err instanceof Error ? err.message : 'Gagal memuat detail nasabah'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [idValid, debiturId])

  const loadMutasi = useCallback(
    async (values?: MutasiFilterValues) => {
      if (!idValid) return
      const range = values?.range ?? mutasiForm.getFieldValue('range')
      const norekRaw = values?.norek ?? mutasiForm.getFieldValue('norek')
      const from = range?.[0]?.isValid() ? range[0].format('YYYY-MM-DD') : undefined
      const to = range?.[1]?.isValid() ? range[1].format('YYYY-MM-DD') : undefined
      const norek =
        typeof norekRaw === 'string' && norekRaw.trim() ? norekRaw.trim() : undefined

      if (!from || !to) {
        setMutasiError('Rentang tanggal wajib diisi.')
        return
      }
      if (from > to) {
        setMutasiError('Tanggal dari tidak boleh setelah tanggal sampai.')
        return
      }
      if (!norek) {
        setMutasiError('Nomor rekening wajib dipilih.')
        setMutasiRows([])
        setMutasiMeta(null)
        setMutasiReady(false)
        return
      }

      setMutasiLoading(true)
      setMutasiError(null)
      try {
        const res = await getLaporanNasabahMutasi(debiturId, { from, to, norek })
        setMutasiRows(res.items)
        setMutasiMeta({ from: res.from, to: res.to })
        setMutasiReady(true)
      } catch (err) {
        setMutasiRows([])
        setMutasiMeta(null)
        const msg = err instanceof Error ? err.message : 'Gagal memuat mutasi'
        setMutasiError(msg)
        message.error(msg)
      } finally {
        setMutasiLoading(false)
      }
    },
    [idValid, debiturId, mutasiForm],
  )

  useEffect(() => {
    void load()
  }, [load])

  // Setelah identitas siap: default from=to=tanggal sistem, norek = loanId terkecil.
  useEffect(() => {
    if (!data?.tanggalSistem) return
    const tgl = dayjs(data.tanggalSistem)
    const norek = defaultNorek(data.rekeningKredit ?? [])
    mutasiForm.setFieldsValue({
      range: [tgl, tgl],
      norek,
    })
    if (norek) {
      void loadMutasi({ range: [tgl, tgl], norek })
    } else {
      setMutasiRows([])
      setMutasiMeta(null)
      setMutasiReady(false)
      setMutasiError(null)
    }
    // Hanya saat detail (CIF) berubah — jangan ikut filter mutasi.
    // eslint-disable-next-line react-hooks/exhaustive-deps -- sengaja hanya data.tanggalSistem / debiturId
  }, [data?.tanggalSistem, debiturId])

  const norekOptions = useMemo(() => {
    const list = [...(data?.rekeningKredit ?? [])]
      .filter((r) => r.nomorRekeningKredit && r.nomorRekeningKredit.trim())
      .sort((a, b) => a.loanContractId - b.loanContractId)
    const seen = new Set<string>()
    const opts: { value: string; label: string }[] = []
    for (const r of list) {
      const n = r.nomorRekeningKredit!.trim()
      if (seen.has(n)) continue
      seen.add(n)
      opts.push({ value: n, label: n })
    }
    return opts
  }, [data?.rekeningKredit])

  const rekeningColumns: ColumnsType<LaporanNasabahRekeningKredit> = [
    {
      title: 'No. Rekening Kredit',
      dataIndex: 'nomorRekeningKredit',
      width: 180,
      render: (v: string | null) => (
        <span className={styles.nasabahNama}>{v || '—'}</span>
      ),
    },
    {
      title: 'Nomor Kontrak',
      dataIndex: 'nomorKontrak',
      width: 160,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Produk',
      render: (_, r) => {
        if (!r.produkNama && !r.produkKode) return '—'
        return (
          <>
            {r.produkNama ?? '—'}
            {r.produkKode ? <Text type="secondary"> ({r.produkKode})</Text> : null}
          </>
        )
      },
    },
    {
      title: 'Status',
      dataIndex: 'statusKredit',
      width: 160,
      render: (v: string) => {
        const s = labelStatusKredit(v)
        return <Tag color={s.color}>{s.text}</Tag>
      },
    },
  ]

  const mutasiColumns: ColumnsType<LaporanNasabahMutasiItem> = [
    {
      title: 'Tanggal',
      dataIndex: 'tanggal',
      width: 96,
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Waktu',
      dataIndex: 'waktu',
      width: 118,
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: string | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : formatWaktuMutasi(v),
    },
    {
      title: 'No. Transaksi',
      dataIndex: 'noBukti',
      width: 170,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : renderClampedText(v),
    },
    {
      title: 'Keterangan Sistem',
      dataIndex: 'keteranganSistem',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v?.trim() || '—'),
    },
    {
      title: 'Keterangan User',
      dataIndex: 'keteranganUser',
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : renderClampedText(v),
    },
    {
      title: 'Debet',
      dataIndex: 'debet',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : renderMutasiAmount(v),
    },
    {
      title: 'Kredit',
      dataIndex: 'kredit',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : renderMutasiAmount(v),
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null, r) =>
        r.source === 'SALDO_AWAL' ? '—' : renderMutasiAmount(v),
    },
    {
      title: 'Saldo',
      dataIndex: 'saldo',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => (v == null ? '—' : renderMutasiAmount(v)),
    },
  ]

  const identitas = data?.identitas
  const rekening = data?.rekeningKredit ?? []
  const errMeta = loadError ? classifyLoadError(loadError) : null

  const currentNorekFilter = (): string | null => {
    const norekRaw = mutasiForm.getFieldValue('norek') as string | null | undefined
    if (typeof norekRaw === 'string' && norekRaw.trim()) {
      return norekRaw.trim()
    }
    return null
  }

  const dataNasabahExportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: () => {
        if (!data) return
        void (async () => {
          try {
            await exportLaporanNasabahDetailExcel(data)
            message.success('Excel data nasabah berhasil diunduh')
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
            await exportLaporanNasabahDetailPdf(data)
            message.success('PDF data nasabah berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  const mutasiExportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data || !mutasiMeta,
      onClick: () => {
        if (!data || !mutasiMeta) return
        if (!mutasiRows.length) {
          message.warning('Tidak ada mutasi untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportLaporanNasabahMutasiExcel(data, mutasiRows, {
              from: mutasiMeta.from,
              to: mutasiMeta.to,
              norekFilter: currentNorekFilter(),
            })
            message.success('Excel mutasi berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data || !mutasiMeta,
      onClick: () => {
        if (!data || !mutasiMeta) return
        if (!mutasiRows.length) {
          message.warning('Tidak ada mutasi untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportLaporanNasabahMutasiPdf(data, mutasiRows, {
              from: mutasiMeta.from,
              to: mutasiMeta.to,
              norekFilter: currentNorekFilter(),
            })
            message.success('PDF mutasi berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Nasabah — Detail
          </Title>
          <p className={styles.subtitle}>
            Ringkasan identitas, daftar rekening kredit, dan mutasi gabungan milik satu CIF.
          </p>
        </div>
        <Space wrap>
          {identitas ? (
            identitas.aktif ? (
              <Tag color="green">Aktif</Tag>
            ) : (
              <Tag color="default">Tidak aktif</Tag>
            )
          ) : null}
          {identitas?.status ? <Tag color="blue">{identitas.status}</Tag> : null}
          <Dropdown
            menu={{ items: dataNasabahExportMenu }}
            placement="bottomRight"
            disabled={!data}
          >
            <Button type="primary" disabled={!data}>
              Export Data Nasabah
            </Button>
          </Dropdown>
        </Space>
      </div>

      {data ? (
        <Alert
          type="info"
          showIcon
          className={styles.posisiAlert}
          message={`Posisi per tanggal sistem: ${formatDateId(data.tanggalSistem)}`}
          description="Data identitas dan rekening mengikuti kondisi terkini di database. Filter mutasi default = tanggal sistem."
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
              <Button size="small" onClick={() => navigate('/pelaporan/nasabah')}>
                Kembali
              </Button>
            </Space>
          }
        />
      ) : null}

      <Spin spinning={loading}>
        {data && identitas ? (
          <>
            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Data Nasabah</p>
              <div className={styles.detailGrid}>
                <div>
                  <span className={styles.fieldLabel}>CIF</span>
                  <div className={styles.fieldValue}>{identitas.cif ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Nama</span>
                  <div className={styles.fieldValue}>{identitas.nama ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>NIK</span>
                  <div className={styles.fieldValue}>{identitas.nik ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>No. Handphone</span>
                  <div className={styles.fieldValue}>{identitas.hp ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Alamat</span>
                  <div className={styles.fieldValue}>{identitas.alamatRingkas ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Status aktif</span>
                  <div className={styles.fieldValue}>
                    {identitas.aktif ? 'Aktif' : 'Tidak aktif'}
                    {identitas.status ? (
                      <Text type="secondary"> · {identitas.status}</Text>
                    ) : null}
                  </div>
                </div>
              </div>
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Rekening Kredit</p>
              {rekening.length === 0 ? (
                <Alert
                  type="info"
                  showIcon
                  message="Belum ada rekening kredit"
                  description="Nasabah ini belum memiliki rekening kredit (bukan draft). Mutasi juga akan kosong."
                />
              ) : (
                <Table
                  rowKey="loanContractId"
                  size="middle"
                  pagination={false}
                  columns={rekeningColumns}
                  dataSource={rekening}
                  scroll={{ x: 720 }}
                />
              )}
              <p className={styles.hintText}>
                Daftar norek saja — detail penuh rekening ada di Nominatif Kredit.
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
                  Mutasi
                </p>
                <Dropdown
                  menu={{ items: mutasiExportMenu }}
                  placement="bottomRight"
                  disabled={!data || !mutasiMeta}
                >
                  <Button disabled={!data || !mutasiMeta}>Export Mutasi</Button>
                </Dropdown>
              </div>
              <p className={styles.hintText}>
                Mutasi saldo titipan per nomor rekening kredit (satu norek). Hanya arus yang
                menyentuh titipan: pencairan, biaya via titipan, setoran/penarikan, transfer,
                pendapatan/biaya titipan, pelunasan, auto debet, manual debet, reversal terkait.
                PPKA tidak masuk. Kolom Saldo = posisi setelah tiap transaksi (histori penuh).
                Default rentang = tanggal sistem; default norek = rekening paling awal.
              </p>

              <Form
                form={mutasiForm}
                layout="vertical"
                onFinish={(v) => void loadMutasi(v)}
                style={{ marginBottom: 8 }}
              >
                <div className={styles.filterGrid}>
                  <Form.Item
                    name="range"
                    label="Tanggal"
                    className={styles.filterItemWide}
                    rules={[{ required: true, message: 'Rentang tanggal wajib diisi' }]}
                  >
                    <RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
                  </Form.Item>
                  <Form.Item
                    name="norek"
                    label="No. Rekening"
                    className={styles.filterItem}
                    rules={[{ required: true, message: 'Nomor rekening wajib dipilih' }]}
                  >
                    <Select
                      placeholder="Pilih nomor rekening"
                      options={norekOptions}
                      optionFilterProp="label"
                      showSearch
                      allowClear={false}
                    />
                  </Form.Item>
                  <Form.Item label=" " className={styles.filterActions}>
                    <Space wrap>
                      <Button type="primary" htmlType="submit" loading={mutasiLoading}>
                        Terapkan
                      </Button>
                      <Button
                        disabled={!data.tanggalSistem}
                        onClick={() => {
                          const tgl = dayjs(data.tanggalSistem)
                          const norek = defaultNorek(data.rekeningKredit ?? [])
                          const reset: MutasiFilterValues = {
                            range: [tgl, tgl],
                            norek,
                          }
                          mutasiForm.setFieldsValue(reset)
                          if (norek) void loadMutasi(reset)
                        }}
                      >
                        Reset
                      </Button>
                    </Space>
                  </Form.Item>
                </div>
              </Form>

              {mutasiError ? (
                <Alert
                  type="error"
                  showIcon
                  className={styles.errorAlert}
                  message="Gagal memuat mutasi"
                  description={mutasiError}
                  action={
                    <Button size="small" onClick={() => void loadMutasi()}>
                      Coba lagi
                    </Button>
                  }
                />
              ) : null}

              {mutasiMeta && !mutasiError ? (
                <Text type="secondary" style={{ display: 'block', marginBottom: 8 }}>
                  Periode {formatDateId(mutasiMeta.from)} – {formatDateId(mutasiMeta.to)}
                  {mutasiReady ? ` · ${mutasiRows.length} baris` : null}
                </Text>
              ) : null}

              <Spin spinning={mutasiLoading}>
                <div className={journalDenseStyles.root}>
                  <Table
                    rowKey={(r) =>
                      `${r.source ?? 'X'}-${r.id ?? 'awal'}-${r.tanggal ?? ''}-${r.waktu ?? ''}-${r.noBukti ?? ''}`
                    }
                    size="small"
                    pagination={{
                      showSizeChanger: true,
                      showTotal: (total, range) => `${range[0]}–${range[1]} dari ${total} data`,
                      defaultPageSize: 20,
                      pageSizeOptions: ['10', '20', '50', '100'],
                    }}
                    columns={mutasiColumns}
                    dataSource={mutasiRows}
                    scroll={{ x: 1320 }}
                    locale={{
                      emptyText: mutasiLoading
                        ? 'Memuat mutasi…'
                        : mutasiError
                          ? ' '
                          : 'Tidak ada mutasi pada rentang / filter ini',
                    }}
                  />
                </div>
              </Spin>
            </div>

            <div className={styles.footerBar}>
              <Button onClick={() => navigate('/pelaporan/nasabah')}>Kembali</Button>
              <Text type="secondary">
                Atau buka <Link to="/pelaporan/nasabah">console laporan nasabah</Link>
              </Text>
            </div>
          </>
        ) : loading ? (
          <div className={styles.loadingPlaceholder}>
            <Text type="secondary">Memuat detail nasabah…</Text>
          </div>
        ) : null}
      </Spin>
    </div>
  )
}
