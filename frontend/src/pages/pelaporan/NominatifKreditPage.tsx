import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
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
import type { Dayjs } from 'dayjs'
import { listProduk, type Produk } from '../../api/master'
import {
  listNominatifKredit,
  type NominatifListItem,
} from '../../api/nominatifKredit'
import {
  exportNominatifConsoleExcel,
  exportNominatifConsolePdf,
} from '../../utils/nominatifExport'
import { formatRp } from '../../utils/formatMoney'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import styles from './NominatifKredit.module.css'

const { Title } = Typography
const { RangePicker } = DatePicker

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

export function NominatifKreditPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<NominatifListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [produk, setProduk] = useState<Produk[]>([])

  const load = async (values?: FilterValues) => {
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      const range = v.tglMulai
      const data = await listNominatifKredit({
        q: v.q,
        status: v.status?.length ? v.status : undefined,
        productId: v.productId ?? undefined,
        kol: v.kol?.length ? v.kol : undefined,
        kolCif: v.kolCif?.length ? v.kolCif : undefined,
        tglMulaiFrom: range?.[0] ? range[0].format('YYYY-MM-DD') : undefined,
        tglMulaiTo: range?.[1] ? range[1].format('YYYY-MM-DD') : undefined,
        outstandingOnly: !!v.outstandingOnly,
      })
      setTanggalSistem(data.tanggalSistem)
      setRows(data.items)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat nominatif kredit'
      setLoadError(msg)
      setRows([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void listProduk()
      .then(setProduk)
      .catch(() => {
        /* produk opsional untuk filter */
      })
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportNominatifConsoleExcel(rows, tanggalSistem ?? '')
            message.success('Excel nominatif berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportNominatifConsolePdf(rows, tanggalSistem ?? '')
            message.success('PDF nominatif berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  const columns: ColumnsType<NominatifListItem> = [
    {
      title: 'No.',
      width: 52,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      width: 132,
      fixed: 'left',
      render: (v: string | null) => v || '—',
    },
    {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      width: 120,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'No. Ref',
      dataIndex: 'noReferensiInternal',
      width: 120,
      ellipsis: true,
    },
    {
      title: 'Nasabah',
      width: 200,
      ellipsis: true,
      render: (_, r) => (
        <span title={`${r.debtorCif ?? ''} ${r.debtorNama ?? ''}`.trim()}>
          <span className={styles.cif}>{r.debtorCif ?? '—'}</span>
          <span className={styles.nasabahNama}>{r.debtorNama ?? '—'}</span>
        </span>
      ),
    },
    {
      title: 'Produk',
      width: 88,
      ellipsis: true,
      render: (_, r) => (
        <span title={r.productNama ?? r.productKode ?? undefined}>{r.productKode ?? '—'}</span>
      ),
    },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
    {
      title: 'Sisa Pokok Ef.',
      dataIndex: 'sisaPokokEff',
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
      title: 'Titipan',
      dataIndex: 'saldoTitipan',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'KOL',
      dataIndex: 'kolSaatIni',
      width: 56,
      align: 'center',
      render: (v: number | null) => (v == null ? '—' : v),
    },
    {
      title: 'KOL CIF',
      dataIndex: 'kolCif',
      width: 72,
      align: 'center',
      render: (v: number | null) => (v == null ? '—' : v),
    },
    {
      title: 'Tunggak',
      dataIndex: 'maxHariTunggak',
      width: 72,
      align: 'right',
      render: (v: number) => `${v} hr`,
    },
    {
      title: 'Tenor',
      dataIndex: 'tenorBulan',
      width: 64,
      align: 'right',
      render: (v: number | null) => (v == null ? '—' : `${v} bln`),
    },
    {
      title: 'Tgl Mulai',
      dataIndex: 'tanggalMulai',
      width: 100,
      render: (v: string | null) => formatDateId(v),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 128,
      render: (v: string) => {
        const s = labelStatus(v)
        return <Tag color={s.color}>{s.text}</Tag>
      },
    },
    {
      title: 'Aksi',
      fixed: 'right',
      width: 80,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={() => navigate(`/pelaporan/nominatif-kredit/${row.loanContractId}`)}
        >
          Detail
        </Button>
      ),
    },
  ]

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Nominatif Kredit
          </Title>
          <p className={styles.subtitle}>
            Console semua rekening kredit (kecuali draft). Klik Detail untuk melihat nominatif per
            rekening.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary">Export</Button>
        </Dropdown>
      </div>

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          tanggalSistem
            ? `Posisi per tanggal sistem: ${formatDateId(tanggalSistem)}`
            : loading
              ? 'Memuat tanggal sistem…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${rows.length} rekening sesuai filter. Sisa Pokok Ef. = sisa pokok unpaid dengan JTO > tanggal sistem.`}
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

      <div className={styles.filterCard}>
        <Form
          form={form}
          layout="vertical"
          initialValues={{
            status: ['ACTIVE'],
            outstandingOnly: false,
          }}
          onFinish={(v) => void load(v)}
        >
          <div className={styles.filterGrid}>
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
                    form.resetFields()
                    void load({
                      status: ['ACTIVE'],
                      outstandingOnly: false,
                    })
                  }}
                >
                  Reset
                </Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>

      <div className={styles.tableCard}>
        <Table
          rowKey="loanContractId"
          loading={loading}
          columns={columns}
          dataSource={rows}
          scroll={{ x: 2140 }}
          size="middle"
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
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
