import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Checkbox,
  DatePicker,
  Dropdown,
  Form,
  Input,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { listProduk, type Produk } from '../../api/master'
import {
  isNominatifPosisi,
  listNominatifKredit,
  type NominatifListItem,
} from '../../api/nominatifKredit'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useBusinessDay } from '../../businessDay/BusinessDayContext'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import {
  exportNominatifConsoleExcel,
  exportNominatifConsolePdf,
} from '../../utils/nominatifExport'
import { formatRp } from '../../utils/formatMoney'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import styles from './NominatifKredit.module.css'

const { Title } = Typography
const { RangePicker } = DatePicker

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  no: 52,
  nomorRekeningKredit: 132,
  nomorKontrak: 120,
  noReferensiInternal: 120,
  nasabah: 200,
  produk: 88,
  plafon: 150,
  sisaPokokEff: 150,
  sisaPokok: 150,
  sisaBunga: 150,
  denda: 150,
  saldoTitipan: 150,
  kolSaatIni: 56,
  kolCif: 72,
  maxHariTunggak: 72,
  tenorBulan: 64,
  tanggalMulai: 100,
  status: 128,
  aksi: 80,
}

const STATUS_OPTIONS = [
  { value: 'ACTIVE', label: 'Aktif' },
  { value: 'PAID_OFF', label: 'Lunas' },
  { value: 'MENUNGGU_OTORISASI_DROPPING', label: 'Menunggu Otorisasi' },
  { value: 'DITOLAK', label: 'Ditolak' },
]

const KOL_OPTIONS = [1, 2, 3, 4, 5].map((n) => ({ value: n, label: `KOL ${n}` }))
const KOL_CIF_OPTIONS = [1, 2, 3, 4, 5].map((n) => ({ value: n, label: `KOL CIF ${n}` }))

type FilterValues = {
  q?: string
  status?: string[]
  productId?: number | null
  kol?: number[]
  kolCif?: number[]
  tglMulai?: [Dayjs, Dayjs] | null
  outstandingOnly?: boolean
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

function buildNominatifColumnMap(
  goDetail: (loanContractId: number) => void,
): Record<string, ColumnsType<NominatifListItem>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      fixed: 'left',
      render: (v: string | null | undefined) => v?.trim() || '—',
    },
    no: {
      title: 'No.',
      key: 'no',
      width: 52,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    nomorRekeningKredit: {
      title: 'No. Rekening',
      key: 'nomorRekeningKredit',
      dataIndex: 'nomorRekeningKredit',
      width: 132,
      fixed: 'left',
      render: (v: string | null) => v || '—',
    },
    nomorKontrak: {
      title: 'No. Kontrak',
      key: 'nomorKontrak',
      dataIndex: 'nomorKontrak',
      width: 120,
      render: (v: string | null) => v || '—',
    },
    noReferensiInternal: {
      title: 'No. Ref',
      key: 'noReferensiInternal',
      dataIndex: 'noReferensiInternal',
      width: 120,
      ellipsis: true,
    },
    nasabah: {
      title: 'Nasabah',
      key: 'nasabah',
      width: 200,
      ellipsis: true,
      render: (_, r) => (
        <span title={`${r.debtorCif ?? ''} ${r.debtorNama ?? ''}`.trim()}>
          <span className={styles.cif}>{r.debtorCif ?? '—'}</span>
          <span className={styles.nasabahNama}>{r.debtorNama ?? '—'}</span>
        </span>
      ),
    },
    produk: {
      title: 'Produk',
      key: 'produk',
      width: 88,
      ellipsis: true,
      render: (_, r) => (
        <span title={r.productNama ?? r.productKode ?? undefined}>{r.productKode ?? '—'}</span>
      ),
    },
    plafon: {
      title: 'Plafon',
      key: 'plafon',
      dataIndex: 'plafon',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
    sisaPokokEff: {
      title: 'Sisa Pokok Ef.',
      key: 'sisaPokokEff',
      dataIndex: 'sisaPokokEff',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    sisaPokok: {
      title: 'Sisa Pokok',
      key: 'sisaPokok',
      dataIndex: 'sisaPokok',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    sisaBunga: {
      title: 'Sisa Bunga',
      key: 'sisaBunga',
      dataIndex: 'sisaBunga',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    denda: {
      title: 'Denda',
      key: 'denda',
      dataIndex: 'denda',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    saldoTitipan: {
      title: 'Titipan',
      key: 'saldoTitipan',
      dataIndex: 'saldoTitipan',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => (v == null ? '—' : formatRp(v)),
    },
    kolSaatIni: {
      title: 'KOL',
      key: 'kolSaatIni',
      dataIndex: 'kolSaatIni',
      width: 56,
      align: 'center',
      render: (v: number | null) => (v == null ? '—' : v),
    },
    kolCif: {
      title: 'KOL CIF',
      key: 'kolCif',
      dataIndex: 'kolCif',
      width: 72,
      align: 'center',
      render: (v: number | null) => (v == null ? '—' : v),
    },
    maxHariTunggak: {
      title: 'Tunggak',
      key: 'maxHariTunggak',
      dataIndex: 'maxHariTunggak',
      width: 72,
      align: 'right',
      render: (v: number) => `${v} hr`,
    },
    tenorBulan: {
      title: 'Tenor',
      key: 'tenorBulan',
      dataIndex: 'tenorBulan',
      width: 64,
      align: 'right',
      render: (v: number | null) => (v == null ? '—' : `${v} bln`),
    },
    tanggalMulai: {
      title: 'Tgl Mulai',
      key: 'tanggalMulai',
      dataIndex: 'tanggalMulai',
      width: 100,
      render: (v: string | null) => formatDateId(v),
    },
    status: {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      width: 128,
      render: (v: string) => {
        const s = labelStatus(v)
        return <Tag color={s.color}>{s.text}</Tag>
      },
    },
    aksi: {
      title: 'Aksi',
      key: 'aksi',
      fixed: 'right',
      width: 80,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={() => goDetail(row.loanContractId)}
        >
          Detail
        </Button>
      ),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  goDetail: (loanContractId: number) => void,
  showKolomCabang: boolean,
): ColumnsType<NominatifListItem> {
  const map = buildNominatifColumnMap(goDetail)
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<NominatifListItem>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

type BukuPosisi = {
  posisi: string
  tanggalTutupBuku: string
  tanggalSistem: string
}

export function NominatifKreditPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const { tanggalSistem: tanggalSistemContext } = useBusinessDay()
  const posisiFromUrlRaw = searchParams.get('posisi')
  const posisiFromUrl = isNominatifPosisi(posisiFromUrlRaw) ? posisiFromUrlRaw : null
  const requestSeq = useRef(0)
  const initialLoadDone = useRef(false)
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('NOMINATIF_KREDIT')
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<NominatifListItem[]>([])
  const [book, setBook] = useState<BukuPosisi | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [produk, setProduk] = useState<Produk[]>([])

  const load = async (
    values?: FilterValues,
    posisiIso?: string | null,
    cabang?: string | null,
  ) => {
    if (cabangFilter.empty) {
      setRows([])
      setBook(null)
      return
    }
    const activeCabang = cabang ?? cabangFilter.cabang
    if (!activeCabang) return
    const seq = ++requestSeq.current
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      const range = v.tglMulai
      const requested = posisiIso === undefined ? posisiFromUrl : posisiIso
      if (requested && book && requested !== book.posisi) {
        setRows([])
      }
      const data = await listNominatifKredit({
        q: v.q,
        status: v.status?.length ? v.status : undefined,
        productId: v.productId ?? undefined,
        kol: v.kol?.length ? v.kol : undefined,
        kolCif: v.kolCif?.length ? v.kolCif : undefined,
        tglMulaiFrom: range?.[0] ? range[0].format('YYYY-MM-DD') : undefined,
        tglMulaiTo: range?.[1] ? range[1].format('YYYY-MM-DD') : undefined,
        outstandingOnly: !!v.outstandingOnly,
        posisi: requested ?? undefined,
        cabang: activeCabang,
      })
      if (seq !== requestSeq.current) return
      setBook({
        posisi: data.posisi,
        tanggalTutupBuku: data.tanggalTutupBuku,
        tanggalSistem: data.tanggalSistem,
      })
      setRows(data.items)
    } catch (err) {
      if (seq !== requestSeq.current) return
      const msg = err instanceof Error ? err.message : 'Gagal memuat nominatif kredit'
      setLoadError(msg)
      setRows([])
      setBook(null)
      message.error(msg)
    } finally {
      if (seq === requestSeq.current) setLoading(false)
    }
  }

  useEffect(() => {
    void listProduk()
      .then(setProduk)
      .catch(() => {
        /* produk opsional untuk filter */
      })
  }, [])

  useEffect(() => {
    if (cabangFilter.loading) return
    if (!initialLoadDone.current) {
      initialLoadDone.current = true
      if (!cabangFilter.empty && cabangFilter.cabang) {
        void load(undefined, posisiFromUrl, cabangFilter.cabang)
      }
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading])

  useEffect(() => {
    if (!initialLoadDone.current || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setRows([])
      setBook(null)
      return
    }
    if (cabangFilter.cabang) {
      void load(undefined, posisiFromUrl, cabangFilter.cabang)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.cabang, cabangFilter.empty, cabangFilter.loading, posisiFromUrl])

  const posisiTampil = posisiFromUrl ?? book?.posisi ?? tanggalSistemContext ?? null
  const tutupTampil =
    book && posisiTampil === book.posisi
      ? book.tanggalTutupBuku
      : posisiTampil
        ? dayjs(posisiTampil).subtract(1, 'day').format('YYYY-MM-DD')
        : null
  const batasSistem = book?.tanggalSistem ?? tanggalSistemContext
  const posisiLink = posisiFromUrl ?? book?.posisi ?? null

  const goDetail = useCallback(
    (loanContractId: number) => {
      const qs = new URLSearchParams()
      if (posisiLink) qs.set('posisi', posisiLink)
      if (cabangFilter.cabang) qs.set('cabang', cabangFilter.cabang)
      const suffix = qs.toString() ? `?${qs}` : ''
      navigate(`/pelaporan/nominatif-kredit/${loanContractId}${suffix}`)
    },
    [navigate, posisiLink, cabangFilter.cabang],
  )

  const onPosisiChange = (value: Dayjs | null) => {
    if (!value) return
    const iso = value.format('YYYY-MM-DD')
    if (!isNominatifPosisi(iso) || iso === posisiFromUrl) return
    const next = new URLSearchParams(searchParams)
    next.set('posisi', iso)
    setSearchParams(next)
  }

  const disabledPosisi = (current: Dayjs) => {
    if (!batasSistem || !current) return false
    return current.isAfter(dayjs(batasSistem), 'day')
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportNominatifConsoleExcel(
            rows,
            {
              posisi: book?.posisi ?? posisiTampil ?? '',
              cabang: cabangFilter.cabang ?? '001',
            },
            resolveExport(latest),
          )
          message.success('Excel nominatif berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportNominatifConsolePdf(
            rows,
            {
              posisi: book?.posisi ?? posisiTampil ?? '',
              cabang: cabangFilter.cabang ?? '001',
            },
            resolveExport(latest),
          )
          message.success('PDF nominatif berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<NominatifListItem> = useMemo(
    () => columnsFromPrefs(prefCols, goDetail, cabangFilter.showKolomCabang),
    [prefCols, goDetail, cabangFilter.showKolomCabang],
  )

  const scrollX = useMemo(
    () =>
      Math.max(
        800,
        prefCols.reduce((sum, c) => sum + (COLUMN_WIDTHS[c.key] ?? 140), 0) +
          (cabangFilter.showKolomCabang ? COLUMN_WIDTHS.cabang : 0),
      ),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const busy = loading || cabangFilter.loading

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Nominatif Kredit
          </Title>
          <p className={styles.subtitle}>
            Buku awal hari pada tanggal posisi yang dipilih. Hanya kontrak yang aktif pada tutup
            buku sebelumnya yang ditampilkan.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          className={styles.errorAlert}
          message={cabangFilter.emptyMessage}
        />
      ) : null}

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          posisiTampil && tutupTampil
            ? `Posisi awal hari ${formatDateId(posisiTampil)}. Angka setelah tutup buku ${formatDateId(tutupTampil)}.`
            : loading
              ? 'Memuat posisi…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${rows.length} rekening sesuai filter. Sisa Pokok Efektif = sisa pokok yang belum dibayar dengan jatuh tempo setelah tanggal posisi.`}
      />

      {loadError ? (
        <Alert
          type="error"
          showIcon
          className={styles.errorAlert}
          message="Gagal memuat data"
          description={loadError}
          action={
            <Button size="small" onClick={() => void load()}>
              Coba lagi
            </Button>
          }
        />
      ) : null}

      {!cabangFilter.empty ? (
      <div className={styles.filterCard}>
        <Form
          form={form}
          layout="vertical"
          initialValues={{
            status: ['ACTIVE'],
            outstandingOnly: false,
          }}
          onFinish={(v) => void load(v, posisiFromUrl, cabangFilter.cabang)}
        >
          <div className={styles.filterGrid}>
            <Form.Item label="Cabang" className={styles.filterItemNarrow}>
              <CabangFilterSelect
                value={cabangFilter.cabang}
                options={cabangFilter.options}
                loading={cabangFilter.loading}
                onChange={(kode) => cabangFilter.setCabang(kode)}
              />
            </Form.Item>
            <Form.Item label="Posisi" className={styles.filterItem}>
              <DatePicker
                value={posisiTampil ? dayjs(posisiTampil) : null}
                format="DD/MM/YYYY"
                allowClear={false}
                style={{ width: '100%' }}
                disabledDate={disabledPosisi}
                onChange={onPosisiChange}
              />
            </Form.Item>
            <Form.Item name="q" label="Cari" className={styles.filterItemWide}>
              <Input
                allowClear
                placeholder="Norek / kontrak / CIF / nama / no ref"
                onPressEnter={() => form.submit()}
              />
            </Form.Item>
            <Form.Item name="status" label="Status" className={styles.filterItem}>
              <Select
                mode="multiple"
                allowClear
                placeholder="Aktif"
                options={STATUS_OPTIONS}
                maxTagCount="responsive"
              />
            </Form.Item>
            <Form.Item name="kol" label="KOL" className={styles.filterItemNarrow}>
              <Select
                mode="multiple"
                allowClear
                placeholder="Semua"
                options={KOL_OPTIONS}
                maxTagCount="responsive"
              />
            </Form.Item>
            <Form.Item name="kolCif" label="KOL CIF" className={styles.filterItemNarrow}>
              <Select
                mode="multiple"
                allowClear
                placeholder="Semua"
                options={KOL_CIF_OPTIONS}
                maxTagCount="responsive"
              />
            </Form.Item>
            <Form.Item name="productId" label="Produk" className={styles.filterItem}>
              <Select
                allowClear
                showSearch
                optionFilterProp="label"
                placeholder="Semua produk"
                options={produk.map((p) => ({
                  value: p.id,
                  label: `${p.kode} — ${p.nama}`,
                }))}
              />
            </Form.Item>
            <Form.Item name="tglMulai" label="Tgl mulai" className={styles.filterItem}>
              <RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item
              name="outstandingOnly"
              valuePropName="checked"
              label=" "
              className={styles.filterItem}
            >
              <Checkbox>Hanya sisa pokok &gt; 0</Checkbox>
            </Form.Item>
            <Form.Item label=" " className={styles.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={loading}>
                  Terapkan
                </Button>
                <Button
                  onClick={() => {
                    cabangFilter.resetCabang()
                    form.resetFields()
                    const def =
                      cabangFilter.scope?.defaultCabang &&
                      cabangFilter.options.some(
                        (o) => o.value === cabangFilter.scope?.defaultCabang,
                      )
                        ? cabangFilter.scope.defaultCabang
                        : cabangFilter.cabang
                    void load(
                      {
                        status: ['ACTIVE'],
                        outstandingOnly: false,
                      },
                      posisiFromUrl,
                      def,
                    )
                  }}
                >
                  Reset
                </Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>
      ) : null}

      <div className={styles.tableCard}>
        <Table
          rowKey="loanContractId"
          loading={busy}
          columns={columns}
          dataSource={rows}
          scroll={{ x: scrollX }}
          size="middle"
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : cabangFilter.empty
                ? cabangFilter.emptyMessage
                : 'Tidak ada rekening sesuai filter',
          }}
          pagination={{
            showSizeChanger: true,
            showTotal: (total, range) => `${range[0]}–${range[1]} dari ${total} data`,
            defaultPageSize: 20,
            pageSizeOptions: ['10', '20', '50', '100'],
          }}
        />
      </div>
    </div>
  )
}
