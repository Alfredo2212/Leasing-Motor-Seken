import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Dropdown,
  Form,
  Input,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import {
  listLaporanAgunan,
  type LaporanAgunanListItem,
} from '../../api/laporanAgunan'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import {
  exportLaporanAgunanConsoleExcel,
  exportLaporanAgunanConsolePdf,
} from '../../utils/laporanAgunanExport'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const COLUMN_WIDTHS: Record<string, number> = {
  no: 52,
  nomorPolisi: 120,
  merkTipe: 180,
  nomorRekeningKredit: 160,
  nomorKontrak: 140,
  debtorCif: 120,
  debtorNama: 200,
  nilaiTaksasi: 150,
  jumlahFoto: 90,
  aksi: 80,
}

const { Title } = Typography

type FilterValues = {
  q?: string
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatMerkTipe(merk: string | null, tipe: string | null) {
  const parts = [merk, tipe].map((v) => v?.trim()).filter(Boolean)
  return parts.length ? parts.join(' / ') : '—'
}

function buildAgunanColumnMap(
  goDetail: (agunanId: number) => void,
): Record<string, ColumnsType<LaporanAgunanListItem>[number]> {
  return {
    no: {
      title: 'No',
      key: 'no',
      width: 52,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    nomorPolisi: {
      title: 'No. Polisi',
      key: 'nomorPolisi',
      dataIndex: 'nomorPolisi',
      width: 120,
      fixed: 'left',
      render: (v: string | null) => <span className={styles.cif}>{v || '—'}</span>,
    },
    merkTipe: {
      title: 'Merk/Tipe',
      key: 'merkTipe',
      width: 180,
      ellipsis: true,
      render: (_, row) => formatMerkTipe(row.merk, row.tipe),
    },
    nomorRekeningKredit: {
      title: 'No. Rekening Kredit',
      key: 'nomorRekeningKredit',
      dataIndex: 'nomorRekeningKredit',
      width: 160,
      render: (v: string | null) => v || '—',
    },
    nomorKontrak: {
      title: 'No. Kontrak',
      key: 'nomorKontrak',
      dataIndex: 'nomorKontrak',
      width: 140,
      render: (v: string | null) => v || '—',
    },
    debtorCif: {
      title: 'CIF',
      key: 'debtorCif',
      dataIndex: 'debtorCif',
      width: 120,
      render: (v: string | null) => v || '—',
    },
    debtorNama: {
      title: 'Nama',
      key: 'debtorNama',
      dataIndex: 'debtorNama',
      width: 200,
      ellipsis: true,
      render: (v: string | null) => <span className={styles.nasabahNama}>{v || '—'}</span>,
    },
    nilaiTaksasi: {
      title: 'Nilai Taksasi',
      key: 'nilaiTaksasi',
      dataIndex: 'nilaiTaksasi',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
    jumlahFoto: {
      title: 'Jml Foto',
      key: 'jumlahFoto',
      dataIndex: 'jumlahFoto',
      width: 90,
      align: 'right',
      render: (v: number) => (v ?? 0).toLocaleString('id-ID'),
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
          onClick={(e) => {
            e.stopPropagation()
            goDetail(row.id)
          }}
        >
          Detail
        </Button>
      ),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  goDetail: (agunanId: number) => void,
): ColumnsType<LaporanAgunanListItem> {
  const map = buildAgunanColumnMap(goDetail)
  return defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<LaporanAgunanListItem>
}

export function LaporanAgunanPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('AGUNAN')
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<LaporanAgunanListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = async (values?: FilterValues) => {
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      const data = await listLaporanAgunan({ q: v.q })
      setTanggalSistem(data.tanggalSistem)
      setRows(data.items)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat laporan agunan'
      setLoadError(msg)
      setRows([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const goDetail = (agunanId: number) => {
    navigate(`/pelaporan/agunan/${agunanId}`)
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
          await exportLaporanAgunanConsoleExcel(
            rows,
            tanggalSistem ?? '',
            resolveExport(latest),
          )
          message.success('Excel laporan agunan berhasil diunduh')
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
          await exportLaporanAgunanConsolePdf(
            rows,
            tanggalSistem ?? '',
            resolveExport(latest),
          )
          message.success('PDF laporan agunan berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<LaporanAgunanListItem> = useMemo(
    () => columnsFromPrefs(prefCols, goDetail),
    [prefCols],
  )

  const scrollX = useMemo(
    () =>
      Math.max(
        800,
        prefCols.reduce((sum, c) => sum + (COLUMN_WIDTHS[c.key] ?? 140), 0),
      ),
    [prefCols],
  )

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Agunan
          </Title>
          <p className={styles.subtitle}>
            Console per agunan status Complete. Klik baris atau Detail untuk melihat ringkasan
            agunan.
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
        description={`${rows.length} agunan sesuai filter. Hanya status Complete; Complete tanpa rekening kredit tetap ditampilkan.`}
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
        <Form form={form} layout="vertical" onFinish={(v) => void load(v)}>
          <div className={styles.filterGrid}>
            <Form.Item name="q" label="Cari" className={styles.filterItemWide}>
              <Input
                allowClear
                placeholder="No. polisi / norek / CIF / nama / merk / tipe"
                onPressEnter={() => form.submit()}
              />
            </Form.Item>
            <Form.Item label=" " className={styles.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={loading}>
                  Terapkan
                </Button>
                <Button
                  onClick={() => {
                    form.resetFields()
                    void load({})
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
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={rows}
          scroll={{ x: scrollX }}
          size="middle"
          onRow={(row) => ({
            onClick: () => goDetail(row.id),
            style: { cursor: 'pointer' },
          })}
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : 'Tidak ada agunan sesuai filter',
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
