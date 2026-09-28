import { Alert, Button, Form, Input, Typography, message } from 'antd'
import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const { Title, Paragraph, Text } = Typography

type LoginFormValues = {
  username: string
  password: string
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

  return (
    <div style={{ maxWidth: 360, margin: '80px auto', padding: 24 }}>
      <Title level={3}>MotoKredit</Title>
      <Paragraph type="secondary">Masuk ke sistem</Paragraph>

      {error ? <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} /> : null}

      <Form layout="vertical" onFinish={onFinish} requiredMark={false}>
        <Form.Item
          label="Username"
          name="username"
          rules={[{ required: true, message: 'Username wajib diisi' }]}
        >
          <Input autoComplete="username" />
        </Form.Item>
        <Form.Item
          label="Password"
          name="password"
          rules={[{ required: true, message: 'Password wajib diisi' }]}
        >
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        <Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting}>
            Masuk
          </Button>
        </Form.Item>
      </Form>

      <Text type="secondary">Hubungi IT Support jika lupa password.</Text>
    </div>
  )
}
