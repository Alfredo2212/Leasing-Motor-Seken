import { useEffect, useState } from 'react'
import { App, Button, Form, InputNumber } from 'antd'
import { ArrowLeftOutlined, WalletOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { getUser, updateUserLimits, type UserDetail, type UserLimits } from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

type LimitFormValues = UserLimits

export function UserLimitPage() {
  const { message } = App.useApp()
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
          limitSetoran: detail.limits?.limitSetoran ?? null,
          limitPenarikan: detail.limits?.limitPenarikan ?? null,
          limitPemindahbukuan: detail.limits?.limitPemindahbukuan ?? null,
          limitPendapatan: detail.limits?.limitPendapatan ?? null,
          limitBiaya: detail.limits?.limitBiaya ?? null,
          limitKasKasanah: detail.limits?.limitKasKasanah ?? null,
          limitLedger: detail.limits?.limitLedger ?? null,
          limitReversal: detail.limits?.limitReversal ?? null,
          limitInventaris: detail.limits?.limitInventaris ?? null,
          limitBdd: detail.limits?.limitBdd ?? null,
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
      const payload: UserLimits = {
        limitSetoran: values.limitSetoran ?? null,
        limitPenarikan: values.limitPenarikan ?? null,
        limitPemindahbukuan: values.limitPemindahbukuan ?? null,
        limitPendapatan: values.limitPendapatan ?? null,
        limitBiaya: values.limitBiaya ?? null,
        limitKasKasanah: values.limitKasKasanah ?? null,
        limitLedger: values.limitLedger ?? null,
        limitReversal: values.limitReversal ?? null,
        limitInventaris: values.limitInventaris ?? null,
        limitBdd: values.limitBdd ?? null,
      }
      const result = await updateUserLimits(editing.id, payload)
      message.success(result.message)
      setEditing(result.user)
      form.setFieldsValue({
        limitSetoran: result.user.limits?.limitSetoran ?? null,
        limitPenarikan: result.user.limits?.limitPenarikan ?? null,
        limitPemindahbukuan: result.user.limits?.limitPemindahbukuan ?? null,
        limitPendapatan: result.user.limits?.limitPendapatan ?? null,
        limitBiaya: result.user.limits?.limitBiaya ?? null,
        limitKasKasanah: result.user.limits?.limitKasKasanah ?? null,
        limitLedger: result.user.limits?.limitLedger ?? null,
        limitReversal: result.user.limits?.limitReversal ?? null,
        limitInventaris: result.user.limits?.limitInventaris ?? null,
        limitBdd: result.user.limits?.limitBdd ?? null,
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
        { label: 'Limit Transaksi', to: '/setting/limit' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Limit Transaksi — ${editing.username}` : 'Limit Transaksi'}
      description="Kosong (null) = belum diisi — nominal transaksi jenis itu wajib otorisasi. Hak otor tetap otorisasi transaksi untuk semua jenis."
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
          <Form.Item name="limitSetoran" label="Limit Setoran">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitPenarikan" label="Limit Penarikan">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitPemindahbukuan" label="Limit Pemindahbukuan">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitPendapatan" label="Limit Pendapatan">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitBiaya" label="Limit Biaya">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitKasKasanah" label="Limit Kas Kasanah">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitLedger" label="Limit Ledger">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitReversal" label="Limit Reversal">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitInventaris" label="Limit Transaksi Inventaris">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
          </Form.Item>
          <Form.Item name="limitBdd" label="Limit Transaksi BDD">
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
