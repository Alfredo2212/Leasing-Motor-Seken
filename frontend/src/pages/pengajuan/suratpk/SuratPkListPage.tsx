import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Alert, App, Button, Input, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { FileExcelOutlined, FolderOpenOutlined } from '@ant-design/icons'
import { cariKreditSuratPk, type SuratPkKredit } from '../../../api/suratPk'
import { CabangFilterSelect } from '../../../components/CabangFilterSelect'
import { useCabangFilter } from '../../../hooks/useCabangFilter'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import styles from '../../setting/SettingPage.module.css'
import { StatusKreditTag } from './suratPkUi'

/** Pengajuan Kredit → Surat PK: pilih kredit dalam cakupan cabang user. */
export function SuratPkListPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const location = useLocation()
  const cabangFilter = useCabangFilter()
  const [items, setItems] = useState<SuratPkKredit[]>([])
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')

  const { loading: scopeLoading, empty: scopeEmpty, cabang } = cabangFilter

  useEffect(() => {
    if (scopeLoading) return
    if (scopeEmpty) {
      setItems([])
      return
    }
    let batal = false
    setLoading(true)
    cariKreditSuratPk(q.trim() || undefined, cabang)
      .then((data) => {
        if (!batal) setItems(data)
      })
      .catch((err: unknown) => {
        if (batal) return
        setItems([])
        message.error(err instanceof Error ? err.message : 'Gagal memuat daftar kredit')
      })
      .finally(() => {
        if (!batal) setLoading(false)
      })
    return () => {
      batal = true
    }
  }, [q, cabang, scopeLoading, scopeEmpty, message])

  const buka = (row: SuratPkKredit) =>
    navigate(`/pengajuan/surat-pk/${row.id}`, { state: { daftar: location.search } })

  const teks = (v: string | null) => v || '—'

  const columns: ColumnsType<SuratPkKredit> = [
    { title: 'No. Referensi', dataIndex: 'noReferensi', key: 'ref', render: teks },
    { title: 'No. Kontrak', dataIndex: 'nomorKontrak', key: 'kontrak', render: teks },
    { title: 'CIF', dataIndex: 'cif', key: 'cif', render: teks },
    { title: 'Nama Nasabah', dataIndex: 'namaNasabah', key: 'nama', render: teks },
    { title: 'Produk', dataIndex: 'kodeProduk', key: 'produk', render: teks },
    ...(cabangFilter.showKolomCabang
      ? [{ title: 'Cabang', dataIndex: 'kodeCabang', key: 'cabang', width: 90 }]
      : []),
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (v: string) => <StatusKreditTag status={v} />,
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 110,
      render: (_, row) => (
        <Button type="link" size="small" icon={<FolderOpenOutlined />} onClick={() => buka(row)}>
          Pilih
        </Button>
      ),
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Surat PK' },
      ]}
      title="Surat PK"
      description="Pilih kredit untuk melihat isian dan mengunduh surat perjanjian kredit"
      icon={<FileExcelOutlined />}
    >
      <div className={styles.panel}>
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          {scopeEmpty ? <Alert type="warning" showIcon message={cabangFilter.emptyMessage} /> : null}
          <Space wrap>
            <CabangFilterSelect
              value={cabang}
              options={cabangFilter.options}
              loading={scopeLoading}
              disabled={scopeEmpty}
              onChange={cabangFilter.setCabang}
            />
            <Input.Search
              allowClear
              disabled={scopeEmpty}
              placeholder="No. referensi, CIF, nama, atau no. kontrak"
              style={{ width: 380, maxWidth: '100%' }}
              onSearch={setQ}
            />
          </Space>
          <Typography.Text type="secondary">
            Hanya kredit berstatus Draft, Menunggu otorisasi, atau Aktif dengan data nasabah lengkap.
            Dobel-klik baris untuk membuka.
          </Typography.Text>
          <Table<SuratPkKredit>
            rowKey="id"
            size="middle"
            loading={loading || scopeLoading}
            columns={columns}
            dataSource={items}
            scroll={{ x: 'max-content' }}
            locale={{ emptyText: q.trim() ? 'Kredit tidak ditemukan' : 'Belum ada kredit yang dapat dipilih' }}
            onRow={(row) => ({
              onDoubleClick: () => buka(row),
              style: { cursor: 'pointer' },
            })}
            pagination={{
              defaultPageSize: 20,
              showSizeChanger: true,
              pageSizeOptions: [10, 20, 50, 100],
              showTotal: (count, r) => `${r[0]}–${r[1]} dari ${count} data`,
            }}
          />
        </Space>
      </div>
    </SettingPageLayout>
  )
}
