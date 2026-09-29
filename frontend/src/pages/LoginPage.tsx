import {
  ArrowRightOutlined,
  DownOutlined,
  GlobalOutlined,
  LockOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { Alert, Button, Checkbox, Form, Input, message } from 'antd'
import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { BrandMark } from '../components/BrandMark'
import styles from './LoginPage.module.css'

type LoginFormValues = {
  username: string
  password: string
  remember?: boolean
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
  const { user, loading, login } = useAuth()
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  if (!loading && user) {
    return <Navigate to="/" replace />
  }

  const onFinish = async (values: LoginFormValues) => {
    setSubmitting(true)
    setError(null)
    try {
      // "Ingat saya" — UI only untuk saat ini (belum persist session khusus)
      void values.remember
      const msg = await login(values.username.trim(), values.password)
      message.success(msg)
      navigate('/', { replace: true })
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Login gagal'
      setError(text)
      message.error(text)
    } finally {
      setSubmitting(false)
    }
  }

  const onForgotPassword = () => {
    message.info('Hubungi Administrator untuk reset password.')
  }

  return (
    <div className={styles.page}>
      <div className={styles.bg} aria-hidden />
      <div className={styles.overlay} aria-hidden />

      <header className={styles.topBar}>
        <div className={styles.brand}>
          <div className={styles.brandRow}>
            <BrandMark className={styles.brandIcon} />
            <div className={styles.brandName}>
              Moto<span>Kredit</span>
            </div>
          </div>
          <p className={styles.brandTagline}>Solusi Pembiayaan Motor Bekas.</p>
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

        <section className={styles.card} aria-label="Form login">
          <h2 className={styles.cardTitle}>Selamat Datang</h2>
          <p className={styles.cardSubtitle}>Masuk ke Sistem MotoKredit</p>

          {error ? <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} /> : null}

          <Form layout="vertical" onFinish={onFinish} requiredMark={false} initialValues={{ remember: true }}>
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
              <Form.Item name="remember" valuePropName="checked" noStyle>
                <Checkbox>Ingat saya</Checkbox>
              </Form.Item>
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

          <p className={styles.help}>
            Butuh bantuan? <a href="mailto:it-support@motokredit.local">Hubungi IT Support</a>
          </p>
        </section>
      </main>

      <footer className={styles.footer}>
        <span>
          © {new Date().getFullYear()} MotoKredit. All rights reserved. · Copyright (C){' '}
          {new Date().getFullYear()} XentriX Inc.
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
