import { SafetyCertificateOutlined } from '@ant-design/icons'
import { MasterGroupLayout } from '../master/MasterGroupLayout'

/**
 * Setting → Keamanan group. Menu gate: SETTING_USER (reuse, no SETTING_KEAMANAN seed).
 */
export function SettingKeamananLayout() {
  return (
    <MasterGroupLayout
      title="Keamanan"
      description="Pengaturan keamanan sesi dan autentikasi"
      icon={<SafetyCertificateOutlined />}
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Keamanan' },
      ]}
      tabs={[{ key: 'sesi', path: '/setting/keamanan/sesi', label: 'Sesi' }]}
    />
  )
}
