import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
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
import {
  listLaporanNasabah,
  type LaporanNasabahListItem,
} from '../../api/laporanNasabah'
import {
  exportLaporanNasabahConsoleExcel,
  exportLaporanNasabahConsolePdf,
} from '../../utils/laporanNasabahExport'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const { Title } = Typography

type FilterValues = {
  q?: string
  aktif?: boolean | null
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

export function LaporanNasabahPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<LaporanNasabahListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = async (values?: FilterValues) => {
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      const data = await listLaporanNasabah({
        q: v.q,
        aktif: v.aktif ?? undefined,
      })
      setTanggalSistem(data.tanggalSistem)
      setRows(data.items)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat laporan nasabah'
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

  const goDetail = (debiturId: number) => {
    navigate(`/pelaporan/nasabah/${debiturId}`)
  }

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
            await exportLaporanNasabahConsoleExcel(rows, tanggalSistem ?? '')
            message.success('Excel laporan nasabah berhasil diunduh')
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
            await exportLaporanNasabahConsolePdf(rows, tanggalSistem ?? '')
            message.success('PDF laporan nasabah berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  const columns: ColumnsType<LaporanNasabahListItem> = [
    {
      title: 'No.',
      width: 52,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    {
      title: 'CIF',
      dataIndex: 'cif',
      width: 120,
      fixed: 'left',
      render: (v: string | null) => <span className={styles.cif}>{v || '—'}</span>,
    },
    {
      title: 'Nama',
      dataIndex: 'namaLengkap',
      width: 220,
      ellipsis: true,
      render: (v: string | null) => <span className={styles.nasabahNama}>{v || '—'}</span>,
    },
    {
      title: 'NIK',
      dataIndex: 'nik',
      width: 140,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'HP',
      dataIndex: 'nomorHandphone',
      width: 130,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Jml rekening',
      dataIndex: 'jumlahRekening',
      width: 110,
      align: 'right',
      render: (v: number) => v.toLocaleString('id-ID'),
    },
    {
      title: 'Outstanding',
      dataIndex: 'outstandingTotal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Status aktif',
      dataIndex: 'aktif',
      width: 120,
      render: (v: boolean) =>
        v ? <Tag color="green">Aktif</Tag> : <Tag color="default">Tidak aktif</Tag>,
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
          onClick={(e) => {
            e.stopPropagation()
            goDetail(row.debiturId)
          }}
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
            Laporan Nasabah
          </Title>
          <p className={styles.subtitle}>
            Console per nasabah (CIF) dengan status debitur Complete. Klik baris atau Detail untuk
            melihat ringkasan nasabah.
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
        description={`${rows.length} nasabah sesuai filter. Nasabah tanpa kredit dan yang tidak aktif tetap ditampilkan.`}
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
        <Form form={form} layout="vertical" initialValues={{ aktif: null }} onFinish={(v) => void load(v)}>
          <div className={styles.filterGrid}>
            <Form.Item name="q" label="Cari" className={styles.filterItemWide}>
              <Input
                allowClear
                placeholder="CIF / NIK / nama / HP"
                onPressEnter={() => form.submit()}
              />
            </Form.Item>
            <Form.Item name="aktif" label="Status aktif" className={styles.filterItem}>
              <Select
                allowClear
                placeholder="Semua"
                options={[
                  { value: true, label: 'Aktif' },
                  { value: false, label: 'Tidak aktif' },
                ]}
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
                    void load({ aktif: null })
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
          rowKey="debiturId"
          loading={loading}
          columns={columns}
          dataSource={rows}
          scroll={{ x: 1120 }}
          size="middle"
          onRow={(row) => ({
            onClick: () => goDetail(row.debiturId),
            style: { cursor: 'pointer' },
          })}
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : 'Tidak ada nasabah sesuai filter',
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
