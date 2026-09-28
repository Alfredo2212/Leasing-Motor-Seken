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
import { useMemo } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { hasMenu } from '../access/menuCatalog'
import { useAuth } from '../auth/AuthContext'

const { Header, Sider, Content } = Layout
const { Text } = Typography

type MenuItem = Required<MenuProps>['items'][number]

function buildMenuItems(menus: string[] | undefined, sa: boolean): MenuItem[] {
  const can = (code: string) => hasMenu(menus, code, sa)

  const settingChildren: MenuItem[] = []
  if (can('SETTING_USER')) {
    settingChildren.push({ key: '/setting/users', label: 'User' })
    settingChildren.push({ key: '/setting/menu', label: 'Aktifkan Menu' })
    settingChildren.push({ key: '/setting/limit', label: 'Limit User' })
  }
  if (can('SETTING_PENOMORAN')) {
    settingChildren.push({ key: '/setting/penomoran', label: 'Penomoran' })
  }

  const masterChildren: MenuItem[] = []
  if (can('MASTER_PUSAT')) masterChildren.push({ key: '/master/pusat', label: 'Pusat' })
  if (can('MASTER_PRODUK')) masterChildren.push({ key: '/master/produk', label: 'Produk' })
  if (can('MASTER_PARAMETER')) masterChildren.push({ key: '/master/parameter', label: 'Parameter' })
  if (can('MASTER_BANK_KAS')) masterChildren.push({ key: '/master/bank-kas', label: 'Bank & Kas' })
  if (can('MASTER_COA')) masterChildren.push({ key: '/master/coa', label: 'Chart of Account' })
  if (can('MASTER_TELLER')) masterChildren.push({ key: '/master/teller', label: 'Master Teller' })
  if (can('MASTER_KREDIT')) masterChildren.push({ key: '/master/kredit', label: 'Master Kredit' })

  const tellerChildren: MenuItem[] = []
  if (can('TELLER_SETORAN')) tellerChildren.push({ key: '/teller/setoran', label: 'Setoran' })
  if (can('TELLER_REVERSAL')) tellerChildren.push({ key: '/teller/reversal', label: 'Reversal' })
  if (can('TELLER_PELUNASAN_DIPERCEPAT')) {
    tellerChildren.push({ key: '/teller/pelunasan', label: 'Pelunasan Dipercepat' })
  }

  const prosesChildren: MenuItem[] = []
  if (can('NASABAH')) prosesChildren.push({ key: '/proses/nasabah', label: 'Nasabah' })
  if (can('KREDIT')) prosesChildren.push({ key: '/proses/kredit', label: 'Kredit' })
  if (can('DROPPING')) prosesChildren.push({ key: '/proses/dropping', label: 'Dropping' })
  if (can('OTORISASI')) prosesChildren.push({ key: '/proses/otorisasi', label: 'Otorisasi' })
  if (can('AGUNAN')) prosesChildren.push({ key: '/proses/agunan', label: 'Agunan' })
  if (can('JADWAL')) prosesChildren.push({ key: '/stub/jadwal', label: 'Jadwal Angsuran' })

  const pembukuanChildren: MenuItem[] = []
  if (can('PEMBUKUAN_COA')) pembukuanChildren.push({ key: '/pembukuan/coa', label: 'COA' })
  if (can('PEMBUKUAN_EOD')) pembukuanChildren.push({ key: '/pembukuan/eod', label: 'EOD' })
  if (can('PEMBUKUAN_JURNAL')) pembukuanChildren.push({ key: '/stub/jurnal', label: 'Jurnal' })
  if (can('PEMBUKUAN_GL')) pembukuanChildren.push({ key: '/stub/gl', label: 'GL' })

  const collectionChildren: MenuItem[] = []
  if (can('COLLECTION_JTO')) collectionChildren.push({ key: '/collection/jto', label: 'JTO' })
  if (can('COLLECTION_KOLEK')) collectionChildren.push({ key: '/collection/kolek', label: 'Kolek' })
  if (can('COLLECTION_PTP')) collectionChildren.push({ key: '/stub/ptp', label: 'PTP' })

  const comingChildren: MenuItem[] = []
  if (can('LAPORAN')) comingChildren.push({ key: '/stub/laporan', label: 'Laporan' })
  if (can('NOTIFIKASI')) comingChildren.push({ key: '/stub/notifikasi', label: 'Notifikasi' })
  if (can('BANTUAN')) comingChildren.push({ key: '/stub/bantuan', label: 'Bantuan' })
  if (can('LOG_AKTIVITAS')) comingChildren.push({ key: '/stub/log', label: 'Log Aktivitas' })

  const items: MenuItem[] = [
    { key: '/', icon: <DashboardOutlined />, label: 'Dashboard' },
  ]

  if (settingChildren.length > 0) {
    items.push({
      key: 'setting',
      icon: <SettingOutlined />,
      label: 'Setting',
      children: settingChildren,
    })
  }
  if (masterChildren.length > 0) {
    items.push({
      key: 'master',
      icon: <ApartmentOutlined />,
      label: 'Master',
      children: masterChildren,
    })
  }
  if (tellerChildren.length > 0) {
    items.push({
      key: 'teller',
      icon: <DollarOutlined />,
      label: 'Teller',
      children: tellerChildren,
    })
  }
  if (prosesChildren.length > 0) {
    items.push({
      key: 'proses-pinjam',
      icon: <TeamOutlined />,
      label: 'Proses Pinjam',
      children: prosesChildren,
    })
  }
  if (pembukuanChildren.length > 0) {
    items.push({
      key: 'pembukuan',
      icon: <BookOutlined />,
      label: 'Pembukuan',
      children: pembukuanChildren,
    })
  }
  if (collectionChildren.length > 0) {
    items.push({
      key: 'collection',
      icon: <FileSearchOutlined />,
      label: 'Collection',
      children: collectionChildren,
    })
  }
  if (comingChildren.length > 0) {
    items.push({
      key: 'coming',
      icon: <ToolOutlined />,
      label: 'Segera hadir',
      children: comingChildren,
    })
  }

  return items
}

export function AppShell() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const {
    token: { colorBgContainer },
  } = theme.useToken()

  const menuItems = useMemo(
    () => buildMenuItems(user?.menus, Boolean(user?.sa)),
    [user?.menus, user?.sa],
  )

  const selectedKey = useMemo(() => {
    if (location.pathname.startsWith('/setting/users')) {
      return '/setting/users'
    }
    return location.pathname
  }, [location.pathname])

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
          selectedKeys={[selectedKey]}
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
