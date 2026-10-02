import { useEffect, useState, type ReactNode } from 'react'
import { App, Button, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  SafetyCertificateOutlined,
  TeamOutlined,
  UnorderedListOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { listUsers, type UserDetail } from '../../api/users'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

export type UserSection = 'profil' | 'menu' | 'hak' | 'limit'

const SECTION_META: Record<
  UserSection,
  {
    title: string
    description: string
    crumb: string
    actionLabel: string
    listPath: string
    editPath: (id: number) => string
    icon: ReactNode
    showCreate?: boolean
  }
> = {
  profil: {
    title: 'Pengguna',
    description: 'Kelola akun user, profil, password, dan status aktif.',
    crumb: 'Pengguna',
    actionLabel: 'Edit Profil',
    listPath: '/setting/users',
    editPath: (id) => `/setting/users/${id}`,
    icon: <TeamOutlined />,
    showCreate: true,
  },
  menu: {
    title: 'Aktifkan Menu',
    description: 'Pilih user lalu atur menu sidebar yang boleh diakses.',
    crumb: 'Aktifkan Menu',
    actionLabel: 'Atur Menu',
    listPath: '/setting/menu',
    editPath: (id) => `/setting/menu/${id}`,
    icon: <UnorderedListOutlined />,
  },
  hak: {
    title: 'Hak Otorisasi',
    description: 'Pilih user lalu tetapkan hak memutus otorisasi.',
    crumb: 'Hak Otorisasi',
    actionLabel: 'Atur Hak',
    listPath: '/setting/hak',
    editPath: (id) => `/setting/hak/${id}`,
    icon: <SafetyCertificateOutlined />,
  },
  limit: {
    title: 'Limit Transaksi',
    description: 'Pilih user lalu atur batas nominal transaksi dan reversal.',
    crumb: 'Limit Transaksi',
    actionLabel: 'Atur Limit',
    listPath: '/setting/limit',
    editPath: (id) => `/setting/limit/${id}`,
    icon: <WalletOutlined />,
  },
}

type UsersListPageProps = {
  section: UserSection
}

export function UsersListPage({ section }: UsersListPageProps) {
  const { message } = App.useApp()
  const meta = SECTION_META[section]
  const navigate = useNavigate()
  const [users, setUsers] = useState<UserDetail[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const list = await listUsers()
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
  }, [])

  const columns: ColumnsType<UserDetail> = [
    { title: 'Username', dataIndex: 'username' },
    { title: 'Nama', dataIndex: 'fullName' },
    {
      title: 'SA',
      dataIndex: 'sa',
      width: 80,
      render: (v: boolean) => (v ? <Tag color="blue">Ya</Tag> : <Tag>Tidak</Tag>),
    },
    {
      title: 'Aktif',
      dataIndex: 'active',
      width: 90,
      render: (v: boolean) => (v ? <Tag color="success">Aktif</Tag> : <Tag>Nonaktif</Tag>),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 140,
      render: (_, row) => (
        <Button type="link" onClick={() => navigate(meta.editPath(row.id))}>
          {meta.actionLabel}
        </Button>
      ),
    },
  ]

  if (section === 'limit') {
    columns.splice(4, 0, {
      title: 'Limit Setoran',
      key: 'limitSetoran',
      width: 140,
      render: (_, row) =>
        row.limits?.limitSetoran != null ? row.limits.limitSetoran.toLocaleString('id-ID') : '—',
    })
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: meta.crumb },
      ]}
      title={meta.title}
      description={meta.description}
      icon={meta.icon}
      actions={
        meta.showCreate ? (
          <Button type="primary" onClick={() => navigate('/setting/users/baru')}>
            Tambah User
          </Button>
        ) : undefined
      }
    >
      <div className={styles.panel}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={users}
          pagination={{ pageSize: 10 }}
        />
      </div>
    </SettingPageLayout>
  )
}
