import { KeyOutlined } from '@ant-design/icons'
import { App, Alert, Button, Input, Space, Tabs, Typography } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { getAddon, type AddonRingkasan } from '../../api/addon'
import { unlockLicense } from '../../api/license'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { LicenseRequestCode } from '../../license/LicenseRequestCode'
import { AddonPanel } from './AddonPanel'
import { SettingPageLayout } from './SettingPageLayout'

const { Text, Paragraph } = Typography

type TabKey = 'CORE' | 'EDGE' | 'BRANCH' | 'ADDON'

function formatSeat(seat: number): string {
  return String(seat).padStart(3, '0')
}

export function LisensiPage() {
  const { message } = App.useApp()
  const { user, refresh } = useAuth()
  const {
    licenseState,
    edgeLicensed,
    branchLicensed,
    branchSlotCount,
    nextBranchSeat,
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
  const isSa = user?.sa === true
  const [addon, setAddon] = useState<AddonRingkasan | null>(null)
  const [addonError, setAddonError] = useState<string | null>(null)
  const [addonReload, setAddonReload] = useState(0)

  useEffect(() => {
    if (!coreUnlocked) return
    let batal = false
    setAddonError(null)
    getAddon()
      .then((r) => {
        if (!batal) setAddon(r)
      })
      .catch((err) => {
        if (!batal) setAddonError(err instanceof Error ? err.message : 'Gagal memuat status add-on.')
      })
    return () => {
      batal = true
    }
  }, [coreUnlocked, addonReload])

  // Selain superadmin, tab hanya tampil bila sudah ada add-on.
  const addonCount = addon?.paket.filter((p) => p.diaktifkanPada).length ?? 0
  const showAddon = isSa || addonCount > 0

  const onAddonChange = async (next: AddonRingkasan) => {
    setAddon(next)
    await refresh()
    await refreshLicense()
  }

  const statusLine = useMemo(() => {
    if (activeTab === 'ADDON') {
      return addonCount > 0 ? `Add-on: ${addonCount} lisensi aktif` : 'Belum ada lisensi add-on'
    }
    if (activeTab === 'CORE') {
      return coreUnlocked ? 'CORE aktif (UNLOCKED)' : `Status CORE: ${licenseState ?? '—'}`
    }
    if (activeTab === 'EDGE') {
      return edgeLicensed ? 'EDGE aktif' : 'EDGE belum aktif'
    }
    const seatLabel = formatSeat(nextBranchSeat)
    if (branchLicensed) {
      return `Cabang: ${branchSlotCount} slot · seat berikutnya ${seatLabel}`
    }
    return `Cabang: hanya pusat (001) · seat berikutnya ${seatLabel}`
  }, [
    activeTab,
    addonCount,
    coreUnlocked,
    licenseState,
    edgeLicensed,
    branchLicensed,
    branchSlotCount,
    nextBranchSeat,
  ])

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
      if (activeTab === 'BRANCH' && next.branchLicensed) {
        message.success(
          `Lisensi Cabang berhasil. Slot ${formatSeat(next.branchSlotCount)} ditambahkan (NONAKTIF). Isi data di Master Operasional → Cabang.`,
        )
      } else if (next.edgeLicensed && activeTab === 'EDGE') {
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
            children: branchDisabled ? (
              <Alert
                type="warning"
                showIcon
                message="Aktifkan lisensi CORE terlebih dahulu"
                description="Tab BRANCH hanya tersedia setelah CORE berstatus UNLOCKED."
              />
            ) : (
              <RedeemPanel
                hint={`Tempel token lisensi Cabang (kind=BRANCH, seat=${formatSeat(nextBranchSeat)}). Tiap kode menambah 1 slot Master Cabang (NONAKTIF, data kosong). Isi nama, pengurus, no SK, telp kantor, dan alamat di Master Operasional → Cabang, lalu aktifkan. Nonaktif cabang tidak mengembalikan seat.`}
                token={token}
                onTokenChange={setToken}
                submitting={submitting}
                onRedeem={onRedeem}
              />
            ),
          },
          ...(showAddon
            ? [
                {
                  key: 'ADDON',
                  label: 'Add-on',
                  disabled: !coreUnlocked,
                  children: addonError ? (
                    <Alert
                      type="error"
                      showIcon
                      message={addonError}
                      action={
                        <Button size="small" onClick={() => setAddonReload((n) => n + 1)}>
                          Coba lagi
                        </Button>
                      }
                    />
                  ) : addon ? (
                    <AddonPanel data={addon} onChange={onAddonChange} />
                  ) : (
                    <Text type="secondary">Memuat status add-on…</Text>
                  ),
                },
              ]
            : []),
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
        disabled={submitting || alreadyActive}
      />
      <Button type="primary" onClick={onRedeem} loading={submitting} disabled={alreadyActive}>
        Aktifkan
      </Button>
    </Space>
  )
}
