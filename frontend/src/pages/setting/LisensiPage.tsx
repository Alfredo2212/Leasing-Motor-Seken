import { KeyOutlined } from '@ant-design/icons'
import { App, Alert, Button, Input, Space, Tabs, Typography } from 'antd'
import { useMemo, useState } from 'react'
import { unlockLicense } from '../../api/license'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { LicenseRequestCode } from '../../license/LicenseRequestCode'
import { SettingPageLayout } from './SettingPageLayout'

const { Text, Paragraph } = Typography

type TabKey = 'CORE' | 'EDGE' | 'BRANCH'

export function LisensiPage() {
  const { message } = App.useApp()
  const { refresh } = useAuth()
  const {
    licenseState,
    edgeLicensed,
    branchLicensed,
    requestCode,
    applyLicense,
    refreshLicense,
  } = useBranding()

  const [activeTab, setActiveTab] = useState<TabKey>('CORE')
  const [token, setToken] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const coreUnlocked = licenseState === 'UNLOCKED'
  const edgeDisabled = !coreUnlocked
  const branchDisabled = !coreUnlocked

  const statusLine = useMemo(() => {
    if (activeTab === 'CORE') {
      return coreUnlocked ? 'CORE aktif (UNLOCKED)' : `Status CORE: ${licenseState ?? '—'}`
    }
    if (activeTab === 'EDGE') {
      return edgeLicensed ? 'EDGE aktif' : 'EDGE belum aktif'
    }
    return branchLicensed ? 'BRANCH aktif' : 'BRANCH belum tersedia'
  }, [activeTab, coreUnlocked, licenseState, edgeLicensed, branchLicensed])

  const onRedeem = async () => {
    const trimmed = token.trim()
    if (!trimmed) {
      message.warning('Masukkan token lisensi.')
      return
    }
    setSubmitting(true)
    try {
      const next = await unlockLicense(trimmed)
      applyLicense(next)
      setToken('')
      await refresh()
      await refreshLicense()
      if (next.edgeLicensed && activeTab === 'EDGE') {
        message.success('Lisensi EDGE berhasil diaktifkan.')
      } else if (next.state === 'UNLOCKED' && activeTab === 'CORE') {
        message.success('Lisensi CORE berhasil diaktifkan.')
      } else {
        message.success('Token lisensi diproses.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menukar token lisensi.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Lisensi' },
      ]}
      title="Lisensi"
      description="Aktifkan lisensi CORE, EDGE, atau Cabang (BRANCH) untuk komputer ini."
      icon={<KeyOutlined />}
    >
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message={statusLine}
        description={
          requestCode ? (
            <Space direction="vertical" size={4}>
              <Text>Kode mesin (MID) komputer ini:</Text>
              <LicenseRequestCode code={requestCode} />
            </Space>
          ) : (
            'Kode mesin belum tersedia.'
          )
        }
      />

      <Tabs
        activeKey={activeTab}
        onChange={(key) => {
          setActiveTab(key as TabKey)
          setToken('')
        }}
        items={[
          {
            key: 'CORE',
            label: 'CORE',
            children: (
              <RedeemPanel
                hint="Tempel token lisensi CORE. Token lama tanpa field kind tetap diterima sebagai CORE."
                token={token}
                onTokenChange={setToken}
                submitting={submitting}
                onRedeem={onRedeem}
              />
            ),
          },
          {
            key: 'EDGE',
            label: 'EDGE',
            disabled: edgeDisabled,
            children: edgeDisabled ? (
              <Alert
                type="warning"
                showIcon
                message="Aktifkan lisensi CORE terlebih dahulu"
                description="Tab EDGE hanya tersedia setelah CORE berstatus UNLOCKED."
              />
            ) : (
              <RedeemPanel
                hint="Tempel token lisensi EDGE (claim kind=EDGE, ikat MID sama). Tanpa masa trial."
                token={token}
                onTokenChange={setToken}
                submitting={submitting}
                onRedeem={onRedeem}
                alreadyActive={edgeLicensed}
              />
            ),
          },
          {
            key: 'BRANCH',
            label: 'BRANCH',
            disabled: branchDisabled,
            children: (
              <Alert
                type="info"
                showIcon
                message="Lisensi Cabang belum tersedia"
                description="Redeem BRANCH akan diaktifkan pada fase Cabang. Tab ini hanya stub."
              />
            ),
          },
        ]}
      />
    </SettingPageLayout>
  )
}

function RedeemPanel({
  hint,
  token,
  onTokenChange,
  submitting,
  onRedeem,
  alreadyActive,
}: {
  hint: string
  token: string
  onTokenChange: (v: string) => void
  submitting: boolean
  onRedeem: () => void
  alreadyActive?: boolean
}) {
  return (
    <Space direction="vertical" size={12} style={{ width: '100%' }}>
      {alreadyActive ? (
        <Alert type="success" showIcon message="Lisensi untuk tab ini sudah aktif." />
      ) : null}
      <Paragraph type="secondary" style={{ marginBottom: 0 }}>
        {hint}
      </Paragraph>
      <Input.TextArea
        rows={4}
        value={token}
        onChange={(e) => onTokenChange(e.target.value)}
        placeholder="Tempel token lisensi di sini"
        disabled={submitting}
      />
      <Button type="primary" onClick={onRedeem} loading={submitting}>
        Aktifkan
      </Button>
    </Space>
  )
}
