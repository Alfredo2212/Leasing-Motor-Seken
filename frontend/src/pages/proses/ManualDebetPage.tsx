import { DollarOutlined } from '@ant-design/icons'
import { SettingPageLayout } from '../setting/SettingPageLayout'

/** Shell Manual Debet Angsuran — list/checkbox UX di Phase 3. */
export function ManualDebetPage() {
  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Menu Admin Kredit', to: '/proses' },
        { label: 'Manual Debet Angsuran' },
      ]}
      title="Manual Debet Angsuran"
      description="Pemotongan angsuran dari saldo titipan secara manual (tanpa otorisasi), memakai mesin yang sama dengan Auto Debet EOD."
      icon={<DollarOutlined />}
    >
      <p style={{ margin: 0, color: 'var(--mk-muted, #6b7280)' }}>
        Daftar angsuran eligible dan eksekusi pemotongan akan ditampilkan di sini.
      </p>
    </SettingPageLayout>
  )
}
