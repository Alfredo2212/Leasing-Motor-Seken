import { useEffect, useState } from 'react'
import { Alert, App, Button, Input, Modal, Space, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import {
  getEodStatus,
  runEod,
  runSod,
  type EodStatus,
  type NeracaCheck,
} from '../api/eod'
import { unlockLicense } from '../api/license'
import { useAuth } from '../auth/AuthContext'
import { notifySessionExpired } from '../auth/sessionExpiry'
import { useBranding } from '../branding/BrandingContext'
import { useBusinessDay } from '../businessDay/BusinessDayContext'
import { LicenseRequestCode } from '../license/LicenseRequestCode'
import {
  LICENSE_UNLOCK_SUCCESS_MESSAGE,
  shouldPromptTrialLicense,
} from '../license/licenseDisplay'

const { Title, Paragraph, Text } = Typography

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '—'
  return new Intl.NumberFormat('id-ID').format(n)
}

function NeracaBlock({ neraca }: { neraca: NeracaCheck | null | undefined }) {
  if (!neraca) return null
  return (
    <Alert
      type={neraca.balanced ? 'success' : 'warning'}
      showIcon
      style={{ marginBottom: 16, maxWidth: 640 }}
      message={neraca.balanced ? 'Neraca klop (A = K + M efektif)' : 'Neraca belum seimbang'}
      description={
        <span>
          Aset {formatRp(neraca.totalAset)} · Kewajiban {formatRp(neraca.kewajiban)} · Modal
          efektif {formatRp(neraca.modalEfektif)} (M {formatRp(neraca.modal)} + P{' '}
          {formatRp(neraca.pendapatan)} − B {formatRp(neraca.beban)}) · Selisih{' '}
          {formatRp(neraca.selisih)}
        </span>
      }
    />
  )
}

export function EodPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const { logout } = useAuth()
  const { refresh: refreshDay } = useBusinessDay()
  const { licenseState, requestCode, refreshLicense, applyLicense } = useBranding()
  const [status, setStatus] = useState<EodStatus | null>(null)
  const [loading, setLoading] = useState(false)
  const [running, setRunning] = useState(false)
  const [licenseModalOpen, setLicenseModalOpen] = useState(false)
  const [licensePromptDismissed, setLicensePromptDismissed] = useState(false)
  const [licenseToken, setLicenseToken] = useState('')
  const [savingLicense, setSavingLicense] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setStatus(await getEodStatus())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat status EOD')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const closed = status?.dayStatus === 'CLOSED'
  const open = status?.dayStatus === 'OPEN'
  const showTrialPrompt = shouldPromptTrialLicense(status?.dayStatus, licenseState)

  useEffect(() => {
    if (!showTrialPrompt) {
      setLicenseModalOpen(false)
      if (status?.dayStatus !== 'CLOSED') {
        setLicensePromptDismissed(false)
      }
      return
    }
    if (!licensePromptDismissed) {
      setLicenseModalOpen(true)
    }
  }, [showTrialPrompt, licensePromptDismissed, status?.dayStatus])

  const closeLicenseModal = () => {
    setLicenseModalOpen(false)
    setLicensePromptDismissed(true)
  }

  const handleSaveLicense = async () => {
    const token = licenseToken.trim()
    if (!token) {
      message.error('Kode lisensi wajib diisi')
      return
    }
    setSavingLicense(true)
    try {
      const next = await unlockLicense(token)
      applyLicense(next)
      try {
        await refreshLicense()
      } catch {
        // Respons unlock sudah memuat status terbaru.
      }
      setLicenseToken('')
      setLicenseModalOpen(false)
      // Unlock wipe menghapus user bisnis; sesi lama tidak valid → logout paksa ke login.
      try {
        await logout()
      } catch {
        notifySessionExpired()
      }
      message.success(LICENSE_UNLOCK_SUCCESS_MESSAGE)
      navigate('/login', { replace: true })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal membuka lisensi')
    } finally {
      setSavingLicense(false)
    }
  }

  const handleRunEod = async () => {
    setRunning(true)
    try {
      const result = await runEod()
      if (result.status === 'SUCCESS') {
        message.success(result.message)
      } else {
        // Prefer errorMessage agar teks error BE (gate COA, neraca, dll.) tampil exact.
        message.error(result.errorMessage || result.message || 'EOD gagal')
      }
      await load()
      await refreshDay()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'EOD gagal')
      await load()
      await refreshDay()
    } finally {
      setRunning(false)
    }
  }

  const handleRunSod = async () => {
    setRunning(true)
    try {
      const result = await runSod()
      message.success(result.message)
      await load()
      await refreshDay()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Start of Day gagal')
      await load()
      await refreshDay()
    } finally {
      setRunning(false)
    }
  }

  const last = status?.lastRun

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        {closed ? 'SOD — Start of Day' : 'EOD — End of Day'}
      </Title>
      <Paragraph type="secondary">
        {closed ? (
          <>
            Hari operasional tertutup setelah EOD. Tekan <Text strong>Start of Day</Text> untuk
            membuka tanggal sistem <Text strong>{formatDateId(status?.tanggalSistem)}</Text> agar
            transaksi dan jurnal kembali tersedia. Siapa pun yang punya menu ini boleh membuka hari.
          </>
        ) : (
          <>
            Satu klik menjalankan EOD penuh. Sukses → tanggal maju dan hari{' '}
            <Text strong>ditutup</Text> (wajib Start of Day di hari kerja). Hari libur beruntun
            ditutup otomatis sampai tanggal kerja berikutnya. Langkah tiap hari:{' '}
            <Text strong>auto debet</Text> → <Text strong>amortisasi</Text> →{' '}
            <Text strong>tunggak / denda / KOL + KOL CIF</Text> → <Text strong>PPKA</Text> →{' '}
            <Text strong>snapshot</Text> → <Text strong>cek neraca</Text>.
          </>
        )}
      </Paragraph>

      <Alert
        type={closed ? 'success' : 'info'}
        showIcon
        style={{ marginBottom: 16, maxWidth: 640 }}
        message={
          loading && !status
            ? 'Memuat tanggal sistem…'
            : `Tanggal sistem: ${formatDateId(status?.tanggalSistem)} — status ${
                status?.dayStatus ?? '—'
              }`
        }
        description={
          last
            ? `EOD terakhir: ${formatDateId(last.businessDate)} — ${last.status}${
                last.errorMessage ? ` (${last.errorMessage})` : ''
              }`
            : 'Belum ada riwayat EOD.'
        }
      />

      {!closed ? <NeracaBlock neraca={status?.neraca} /> : null}

      {licenseState === 'TRIAL' ? (
        <div style={{ maxWidth: 640, marginBottom: 16 }}>
          <LicenseRequestCode code={requestCode} />
          <div
            style={{
              marginBottom: 8,
              color: 'rgba(0, 0, 0, 0.88)',
              fontSize: 14,
              lineHeight: '22px',
            }}
          >
            Kode lisensi
          </div>
          <Space.Compact style={{ width: '100%' }}>
            <Input
              value={licenseToken}
              onChange={(event) => setLicenseToken(event.target.value)}
              placeholder="Tempel kode lisensi"
              autoComplete="off"
              onPressEnter={() => void handleSaveLicense()}
            />
            <Button type="primary" loading={savingLicense} onClick={() => void handleSaveLicense()}>
              Simpan
            </Button>
          </Space.Compact>
        </div>
      ) : null}

      <Space wrap>
        {closed ? (
          <Button type="primary" loading={running} onClick={() => void handleRunSod()}>
            Jalankan Start of Day
          </Button>
        ) : (
          <Button
            type="primary"
            loading={running}
            disabled={!open}
            onClick={() => void handleRunEod()}
          >
            Jalankan End of Day
          </Button>
        )}
      </Space>

      <Modal
        title="Mode Trial"
        open={licenseModalOpen}
        onCancel={closeLicenseModal}
        centered
        width={520}
        maskClosable={false}
        destroyOnHidden
        styles={{
          mask: {
            background: 'rgba(255, 255, 255, 0.58)',
            backdropFilter: 'blur(1.5px)',
            pointerEvents: 'none',
          },
          wrapper: { pointerEvents: 'none' },
          content: {
            pointerEvents: 'auto',
            background: '#fff',
          },
          body: { paddingTop: 4 },
        }}
        footer={
          <Space>
            <Button onClick={closeLicenseModal}>Tutup</Button>
            <Button type="primary" loading={savingLicense} onClick={() => void handleSaveLicense()}>
              Simpan
            </Button>
          </Space>
        }
      >
        <Paragraph style={{ marginBottom: 12 }}>
          Aplikasi sedang dalam mode trial. Masukkan kunci lisensi untuk membuka kunci.
        </Paragraph>
        <LicenseRequestCode code={requestCode} />
        <Input
          value={licenseToken}
          onChange={(event) => setLicenseToken(event.target.value)}
          placeholder="Tempel kode lisensi"
        />
      </Modal>
    </div>
  )
}
