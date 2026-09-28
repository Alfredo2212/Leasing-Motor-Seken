import {
  ApartmentOutlined,
  BankOutlined,
  BookOutlined,
  DashboardOutlined,
  DollarOutlined,
  FileSearchOutlined,
  SettingOutlined,
  TeamOutlined,
  ToolOutlined,
} from '@ant-design/icons'
import { Button, Layout, Menu, Typography, message, theme } from 'antd'
import type { MenuProps } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const { Header, Sider, Content } = Layout
const { Text } = Typography

type MenuItem = Required<MenuProps>['items'][number]

const menuItems: MenuItem[] = [
  { key: '/', icon: <DashboardOutlined />, label: 'Dashboard' },
  {
    key: 'setting',
    icon: <SettingOutlined />,
    label: 'Setting',
    children: [
      { key: '/stub/setting-user', label: 'User', disabled: true },
      { key: '/stub/setting-menu', label: 'Aktifkan Menu', disabled: true },
      { key: '/stub/setting-limit', label: 'Limit User', disabled: true },
      { key: '/stub/setting-penomoran', label: 'Penomoran', disabled: true },
    ],
  },
  {
    key: 'master',
    icon: <ApartmentOutlined />,
    label: 'Master',
    children: [
      { key: '/stub/master-pusat', label: 'Pusat', disabled: true },
      { key: '/stub/master-produk', label: 'Produk', disabled: true },
      { key: '/stub/master-parameter', label: 'Parameter', disabled: true },
      { key: '/stub/master-bank-kas', label: 'Bank & Kas', disabled: true },
      { key: '/stub/master-coa', label: 'Chart of Account', disabled: true },
      { key: '/stub/master-teller', label: 'Master Teller', disabled: true },
      { key: '/stub/master-kredit', label: 'Master Kredit', disabled: true },
    ],
  },
  {
    key: 'teller',
    icon: <DollarOutlined />,
    label: 'Teller',
    children: [
      { key: '/stub/teller-setoran', label: 'Setoran', disabled: true },
      { key: '/stub/teller-reversal', label: 'Reversal', disabled: true },
      { key: '/stub/teller-pelunasan', label: 'Pelunasan Dipercepat', disabled: true },
    ],
  },
  {
    key: 'proses-pinjam',
    icon: <TeamOutlined />,
    label: 'Proses Pinjam',
    children: [
      { key: '/stub/nasabah', label: 'Nasabah', disabled: true },
      { key: '/stub/kredit', label: 'Kredit', disabled: true },
      { key: '/stub/dropping', label: 'Dropping', disabled: true },
      { key: '/stub/otorisasi', label: 'Otorisasi', disabled: true },
      { key: '/stub/agunan', label: 'Agunan', disabled: true },
      { key: '/stub/jadwal', label: 'Jadwal Angsuran', disabled: true },
    ],
  },
  {
    key: 'pembukuan',
    icon: <BookOutlined />,
    label: 'Pembukuan',
    children: [
      { key: '/stub/pembukuan-coa', label: 'COA', disabled: true },
      { key: '/stub/jurnal', label: 'Jurnal', disabled: true },
      { key: '/stub/gl', label: 'GL', disabled: true },
    ],
  },
  {
    key: 'collection',
    icon: <FileSearchOutlined />,
    label: 'Collection',
    children: [
      { key: '/stub/jto', label: 'JTO', disabled: true },
      { key: '/stub/kolek', label: 'Kolek', disabled: true },
      { key: '/stub/ptp', label: 'PTP', disabled: true },
    ],
  },
  {
    key: 'coming',
    icon: <ToolOutlined />,
    label: 'Segera hadir',
    children: [
      { key: '/stub/laporan', label: 'Laporan', disabled: true },
      { key: '/stub/notifikasi', label: 'Notifikasi', disabled: true },
      { key: '/stub/bantuan', label: 'Bantuan', disabled: true },
      { key: '/stub/log', label: 'Log Aktivitas', disabled: true },
    ],
  },
]

export function AppShell() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const {
    token: { colorBgContainer },
  } = theme.useToken()

  const onLogout = async () => {
    try {
      const msg = await logout()
      message.success(msg)
      navigate('/login', { replace: true })
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Logout gagal'
      message.error(text)
    }
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider breakpoint="lg" collapsedWidth={64} width={240}>
        <div style={{ color: '#fff', padding: '16px', fontWeight: 600 }}>MotoKredit</div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          defaultOpenKeys={['setting', 'master']}
          items={menuItems}
          onClick={({ key }) => {
            if (key.startsWith('/')) {
              navigate(key)
            }
          }}
        />
      </Sider>
      <Layout>
        <Header
          style={{
            background: colorBgContainer,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            paddingInline: 16,
          }}
        >
          <Text>
            <BankOutlined /> {user?.fullName ?? user?.username}
          </Text>
          <Button onClick={onLogout}>Keluar</Button>
        </Header>
        <Content style={{ margin: 16 }}>
          <div style={{ padding: 16, background: colorBgContainer, minHeight: 280 }}>
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  )
}
