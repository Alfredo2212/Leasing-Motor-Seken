import { useEffect, useState } from 'react'
import { Button, Form, InputNumber, message } from 'antd'
import { ArrowLeftOutlined, WalletOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { getUser, updateUserLimits, type UserDetail } from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

type LimitFormValues = {
  limitTeller: number | null
  limitReversal: number | null
}

export function UserLimitPage() {
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const [form] = Form.useForm<LimitFormValues>()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/limit', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const detail = await getUser(userId)
        if (cancelled) return
        setEditing(detail)
        form.setFieldsValue({
          limitTeller: detail.limits?.limitTeller ?? null,
          limitReversal: detail.limits?.limitReversal ?? null,
        })
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat limit user')
          navigate('/setting/limit', { replace: true })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [form, navigate, userId])

  const onSave = async () => {
    if (!editing) return
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateUserLimits(editing.id, {
        limitTeller: values.limitTeller ?? null,
        limitReversal: values.limitReversal ?? null,
      })
      message.success(result.message)
      setEditing(result.user)
      form.setFieldsValue({
        limitTeller: result.user.limits?.limitTeller ?? null,
        limitReversal: result.user.limits?.limitReversal ?? null,
      })
      if (me?.id === editing.id) {
        await refresh()
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan limit')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Limit Teller', to: '/setting/limit' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Limit Teller — ${editing.username}` : 'Limit Teller'}
      description="Kosong (null) = belum diisi — nanti semua nominal wajib otorisasi. Boleh diisi untuk SA."
      icon={<WalletOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/limit')}>
          Kembali
        </Button>
      }
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        {editing ? (
          <div className={styles.userBadge}>
            {editing.fullName} (@{editing.username})
          </div>
        ) : null}
        <Form form={form} layout="vertical" disabled={loading}>
          <Form.Item name="limitTeller" label="Limit teller">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitReversal" label="Limit reversal">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <div style={{ display: 'flex', gap: 8 }}>
            <Button type="primary" loading={saving} onClick={() => void onSave()}>
              Simpan Limit
            </Button>
            <Button onClick={() => navigate('/setting/limit')}>Batal</Button>
          </div>
        </Form>
      </div>
    </SettingPageLayout>
  )
}
