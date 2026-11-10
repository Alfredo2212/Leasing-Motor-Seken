import {
  ArrowRightOutlined,
  DownOutlined,
  GlobalOutlined,
  LockOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { Alert, App, Button, Form, Input } from 'antd'
import { useEffect, useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { unlockLicense } from '../api/license'
import { useAuth } from '../auth/AuthContext'
import { requiresPasswordChange } from '../auth/passwordGate'
import { VENDOR_LEGAL_NAME } from '../branding/brandingDefaults'
import { useBranding } from '../branding/BrandingContext'
import { BrandLogo } from '../components/BrandLogo'
import { LicenseRequestCode } from '../license/LicenseRequestCode'
import {
  LICENSE_LOCKED_MESSAGE,
  LICENSE_UNLOCK_SUCCESS_MESSAGE,
  LicenseLockedError,
} from '../license/licenseDisplay'
import styles from './LoginPage.module.css'

type LoginFormValues = {
  username: string
  password: string
}

type LicenseFormValues = {
  token: string
}

const FEATURES = [
  { icon: <UserOutlined />, label: 'Kelola Pelanggan' },
  { icon: <FileDocIcon />, label: 'Proses Kredit Lebih Cepat' },
  { icon: <BarChartIcon />, label: 'Monitoring Real Time' },
  { icon: <SafetyCertificateOutlined />, label: 'Aman & Terpercaya' },
] as const

function FileDocIcon() {
  return (
    <svg width="1em" height="1em" viewBox="0 0 24 24" fill="none" aria-hidden>
      <path
        d="M14 2H8a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V8l-4-6Z"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinejoin="round"
      />
      <path d="M14 2v6h4M9 13h6M9 17h4" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
    </svg>
  )
}

function BarChartIcon() {
  return (
    <svg width="1em" height="1em" viewBox="0 0 24 24" fill="none" aria-hidden>
      <path
        d="M4 19V10M10 19V5M16 19v-7M22 19H2"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
      />
    </svg>
  )
}

export function LoginPage() {
  const { message } = App.useApp()
  const { user, loading, login } = useAuth()
  const {
    namaSistem,
    displayName,
    tagline,
    loginBackgroundUrl,
    emailIt,
    loginBlocked,
    requestCode,
    refreshLicense,
    applyLicense,
    appVersionLabel,
  } = useBranding()
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [licenseChecked, setLicenseChecked] = useState(false)
  const year = new Date().getFullYear()
  const supportMailto = emailIt
    ? `mailto:${emailIt}`
    : 'mailto:it-support@motokredit.local'

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await refreshLicense()
      } catch {
        // Status terakhir tetap dipakai.
      } finally {
        if (!cancelled) {
          setLicenseChecked(true)
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [refreshLicense])

  if (!loading && user) {
    return (
      <Navigate to={requiresPasswordChange(user) ? '/ganti-password' : '/'} replace />
    )
  }

  const onFinish = async (values: LoginFormValues) => {
    setSubmitting(true)
    setError(null)
    try {
      const result = await login(values.username.trim(), values.password)
      message.success(result.message)
      try {
        await refreshLicense()
      } catch {
        // Login tetap berhasil. Status lisensi dimuat lagi saat aplikasi dibuka ulang.
      }
      navigate(requiresPasswordChange(result.user) ? '/ganti-password' : '/', { replace: true })
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Login gagal'
      if (err instanceof LicenseLockedError) {
        try {
          await refreshLicense()
        } catch {
          setError(text)
        }
      } else {
        setError(text)
      }
      message.error(text)
    } finally {
      setSubmitting(false)
    }
  }

  const onUnlock = async (values: LicenseFormValues) => {
    const token = values.token.trim()
    if (!token) {
      message.error('Kode lisensi wajib diisi')
      return
    }
    setSubmitting(true)
    setError(null)
    try {
      const next = await unlockLicense(token)
      applyLicense(next)
      if (next.loginBlocked) {
        message.error('Lisensi belum terbuka.')
        return
      }
      try {
        await refreshLicense()
      } catch {
        // Respons unlock sudah memuat status terbaru.
      }
      message.success(LICENSE_UNLOCK_SUCCESS_MESSAGE)
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Gagal membuka lisensi'
      setError(text)
      message.error(text)
    } finally {
      setSubmitting(false)
    }
  }

  const onForgotPassword = () => {
    message.info(
      'Untuk reset password, hubungi Security Administrator (SA) atau Administrator sistem.',
    )
  }

  return (
    <div className={styles.page}>
      <div
        className={styles.bg}
        style={
          loginBackgroundUrl
            ? { backgroundImage: `url(${loginBackgroundUrl})` }
            : undefined
        }
        aria-hidden
      />
      <div
        className={
          loginBackgroundUrl ? `${styles.overlay} ${styles.overlayScrim}` : styles.overlay
        }
        aria-hidden
      />

      <header className={styles.topBar}>
        <div className={styles.brand}>
          <div className={styles.brandRow}>
            <BrandLogo className={styles.brandIcon} size={36} />
            <div className={styles.brandName}>{displayName}</div>
          </div>
          <p className={styles.brandTagline}>{tagline}</p>
        </div>

        <div className={styles.lang} title="Pemilih bahasa (dekoratif)">
          <GlobalOutlined />
          <span>Bahasa Indonesia</span>
          <DownOutlined style={{ fontSize: 10, opacity: 0.8 }} />
        </div>
      </header>

      <main className={styles.main}>
        <section className={styles.heroCopy}>
          <h1 className={styles.heroTitle}>Pembiayaan Motor Bekas Lebih Mudah, Lebih Pasti.</h1>
          <p className={styles.heroSubtitle}>
            Sistem terintegrasi untuk proses kredit, pembayaran, penagihan hingga laporan keuangan.
          </p>

          <div className={styles.features}>
            {FEATURES.map((item) => (
              <div key={item.label} className={styles.feature}>
                <div className={styles.featureIcon}>{item.icon}</div>
                <p className={styles.featureLabel}>{item.label}</p>
              </div>
            ))}
          </div>

          <p className={styles.quote}>“Bersama Mewujudkan Mobilitas yang Lebih Baik”</p>
        </section>

        <section
          className={styles.card}
          aria-label={loginBlocked ? 'Form lisensi' : 'Form login'}
        >
          {!licenseChecked ? (
            <p className={styles.cardSubtitle}>Memuat...</p>
          ) : loginBlocked ? (
            <>
              <h2 className={styles.cardTitle}>Lisensi diperlukan</h2>
              <p className={styles.cardSubtitle}>{LICENSE_LOCKED_MESSAGE}</p>

              {error ? (
                <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />
              ) : null}

              <Form<LicenseFormValues> layout="vertical" onFinish={onUnlock} requiredMark={false}>
                <LicenseRequestCode code={requestCode} />
                <Form.Item
                  label="Kode lisensi"
                  name="token"
                  rules={[{ required: true, message: 'Kode lisensi wajib diisi' }]}
                >
                  <Input placeholder="Tempel kode lisensi" autoComplete="off" />
                </Form.Item>
                <Form.Item style={{ marginBottom: 0 }}>
                  <Button
                    type="primary"
                    htmlType="submit"
                    block
                    loading={submitting}
                    className={styles.submitBtn}
                  >
                    Buka lisensi
                  </Button>
                </Form.Item>
              </Form>
            </>
          ) : (
            <>
              <h2 className={styles.cardTitle}>Selamat Datang</h2>
              <p className={styles.cardSubtitle}>Masuk ke Sistem {displayName}</p>

              {error ? (
                <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />
              ) : null}

              <Form layout="vertical" onFinish={onFinish} requiredMark={false}>
                <Form.Item
                  label="Username"
                  name="username"
                  rules={[{ required: true, message: 'Username wajib diisi' }]}
                >
                  <Input
                    prefix={<UserOutlined style={{ color: '#9CA3AF' }} />}
                    placeholder="Masukkan username Anda."
                    autoComplete="username"
                    size="large"
                  />
                </Form.Item>

                <Form.Item
                  label="Password"
                  name="password"
                  rules={[{ required: true, message: 'Password wajib diisi' }]}
                >
                  <Input.Password
                    prefix={<LockOutlined style={{ color: '#9CA3AF' }} />}
                    placeholder="Masukkan password Anda."
                    autoComplete="current-password"
                    size="large"
                  />
                </Form.Item>

                <div className={styles.formExtras}>
                  <Button type="link" className={styles.forgotLink} onClick={onForgotPassword}>
                    Lupa password?
                  </Button>
                </div>

                <Form.Item style={{ marginBottom: 0 }}>
                  <Button
                    type="primary"
                    htmlType="submit"
                    block
                    loading={submitting}
                    className={styles.submitBtn}
                    icon={<ArrowRightOutlined />}
                    iconPlacement="end"
                  >
                    Masuk
                  </Button>
                </Form.Item>
              </Form>
            </>
          )}

          <p className={styles.help}>
            Butuh bantuan? <a href={supportMailto}>Hubungi IT Support</a>
          </p>
        </section>
      </main>

      <footer className={styles.footer}>
        <span className={styles.footerCopy}>
          <span>© {year} {namaSistem}. All rights reserved.</span>
          <span>{VENDOR_LEGAL_NAME}</span>
          {appVersionLabel ? <span>{appVersionLabel}</span> : null}
        </span>
        <div className={styles.footerLinks}>
          <span>Kebijakan Privasi</span>
          <span className={styles.footerSep}>|</span>
          <span>Syarat &amp; Ketentuan</span>
          <span className={styles.footerSep}>|</span>
          <span>Hubungi Kami</span>
        </div>
      </footer>
    </div>
  )
}
