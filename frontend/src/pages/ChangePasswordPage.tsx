import { KeyOutlined, LockOutlined, LogoutOutlined } from '@ant-design/icons'
import { Alert, App, Button, Form, Input, Space } from 'antd'
import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { changePassword } from '../api/auth'
import { useAuth } from '../auth/AuthContext'
import { requiresPasswordChange } from '../auth/passwordGate'
import {
  PASSWORD_POLICY_MESSAGE,
  newPasswordDiffersFromOldRules,
  passwordPolicyRules,
} from '../auth/passwordPolicy'
import { useBranding } from '../branding/BrandingContext'
import { BrandLogo } from '../components/BrandLogo'
import styles from './ChangePasswordPage.module.css'

type FormValues = {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

export function ChangePasswordPage() {
  const { message } = App.useApp()
  const { user, loading, logout, refresh } = useAuth()
  const { namaSistem } = useBranding()
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [form] = Form.useForm<FormValues>()

  if (!loading && !user) {
    return <Navigate to="/login" replace />
  }

  const forced = requiresPasswordChange(user)
  const reason =
    user?.mustChangePassword
      ? 'Anda memakai password sementara atau akun baru saja dibuka kunci. Ganti password sebelum melanjutkan.'
      : user?.passwordExpired
        ? 'Password Anda sudah berumur lebih dari 30 hari. Ganti password untuk melanjutkan.'
        : null

  const onFinish = async (values: FormValues) => {
    setSubmitting(true)
    try {
      const msg = await changePassword(values.oldPassword, values.newPassword)
      message.success(msg)
      await refresh()
      navigate('/', { replace: true })
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Gagal mengubah password'
      message.error(text)
    } finally {
      setSubmitting(false)
    }
  }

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
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.brandRow}>
          <BrandLogo className={styles.brandIcon} size={32} />
          <div className={styles.brandName}>{namaSistem}</div>
        </div>

        <h1 className={styles.title}>
          <KeyOutlined /> Ganti Password
        </h1>
        <p className={styles.subtitle}>
          {forced
            ? 'Wajib ganti password sebelum menggunakan aplikasi.'
            : 'Perbarui password akun Anda.'}
        </p>

        {forced && reason ? (
          <Alert type="warning" showIcon message={reason} style={{ marginBottom: 16 }} />
        ) : null}

        <Alert
          type="info"
          showIcon
          message={PASSWORD_POLICY_MESSAGE}
          style={{ marginBottom: 16 }}
        />

        <Form form={form} layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item
            label="Password lama"
            name="oldPassword"
            rules={[{ required: true, message: 'Password lama wajib diisi' }]}
          >
            <Input.Password
              prefix={<LockOutlined style={{ color: '#9CA3AF' }} />}
              placeholder="Masukkan password saat ini"
              autoComplete="current-password"
              size="large"
            />
          </Form.Item>

          <Form.Item
            label="Password baru"
            name="newPassword"
            dependencies={['oldPassword']}
            rules={[
              ...passwordPolicyRules(true, 'Password baru wajib diisi'),
              ...newPasswordDiffersFromOldRules('oldPassword'),
            ]}
          >
            <Input.Password
              prefix={<LockOutlined style={{ color: '#9CA3AF' }} />}
              placeholder="Masukkan password baru"
              autoComplete="new-password"
              size="large"
            />
          </Form.Item>

          <Form.Item
            label="Konfirmasi password baru"
            name="confirmPassword"
            dependencies={['newPassword']}
            rules={[
              { required: true, message: 'Konfirmasi password wajib diisi' },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) {
                    return Promise.resolve()
                  }
                  return Promise.reject(new Error('Konfirmasi password tidak cocok'))
                },
              }),
            ]}
          >
            <Input.Password
              prefix={<LockOutlined style={{ color: '#9CA3AF' }} />}
              placeholder="Ulangi password baru"
              autoComplete="new-password"
              size="large"
            />
          </Form.Item>

          <Form.Item style={{ marginBottom: 0 }}>
            <Space direction="vertical" style={{ width: '100%' }} size="middle">
              <Button type="primary" htmlType="submit" block size="large" loading={submitting}>
                Simpan password baru
              </Button>
              {!forced ? (
                <Button
                  block
                  size="large"
                  disabled={submitting}
                  onClick={() => navigate('/', { replace: true })}
                >
                  Batal
                </Button>
              ) : null}
              <Button
                block
                type="link"
                icon={<LogoutOutlined />}
                disabled={submitting}
                onClick={() => void onLogout()}
              >
                Keluar
              </Button>
            </Space>
          </Form.Item>
        </Form>
      </div>
    </div>
  )
}
