import { useEffect, useState } from 'react'
import { App, Button, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { FileSearchOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { listMasterLaporanUsers } from '../../api/masterLaporan'
import type { UserDetail } from '../../api/users'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

/** Master → Master Laporan — pilih user (SA only). */
export function MasterLaporanListPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [users, setUsers] = useState<UserDetail[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const list = await listMasterLaporanUsers()
        if (!cancelled) setUsers(list)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat data user')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [message])

  const columns: ColumnsType<UserDetail> = [
    {
      title: 'Username',
      dataIndex: 'username',
      key: 'username',
    },
    {
      title: 'Nama',
      dataIndex: 'fullName',
      key: 'fullName',
    },
    {
      title: 'Home',
      dataIndex: 'homeBranch',
      key: 'homeBranch',
      width: 80,
      render: (v: string) => <Tag>{v}</Tag>,
    },
    {
      title: 'SA',
      dataIndex: 'sa',
      key: 'sa',
      width: 70,
      render: (sa: boolean) => (sa ? <Tag color="gold">SA</Tag> : '—'),
    },
    {
      title: '',
      key: 'aksi',
      width: 140,
      render: (_, row) => (
        <Button type="link" onClick={() => navigate(`/master/laporan/${row.id}`)}>
          Atur Scope
        </Button>
      ),
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Master Laporan' },
      ]}
      title="Master Laporan"
      description="Atur scope cabang laporan TERBATAS per user. Hanya Super Admin."
      icon={<FileSearchOutlined />}
    >
      <div className={styles.panel}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={users}
          pagination={{ pageSize: 20 }}
          size="middle"
        />
      </div>
    </SettingPageLayout>
  )
}
