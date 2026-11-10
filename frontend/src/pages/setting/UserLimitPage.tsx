import { useEffect, useState } from 'react'
import { App, Button, Form, InputNumber, type FormRule } from 'antd'
import { ArrowLeftOutlined, WalletOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { getUser, updateUserLimits, type UserDetail, type UserLimits } from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

type LimitFormValues = UserLimits

/**
 * Backend `user_limits` is NUMERIC(18, 2) (max 9.999.999.999.999.999,99).
 * Use 15 integer digits so the value stays within JS Number precision.
 */
const LIMIT_MAX = 999_999_999_999_999.99
const LIMIT_MAX_LABEL = '999.999.999.999.999,99'

function isFormValidateError(err: unknown): boolean {
  return (
    typeof err === 'object' &&
    err != null &&
    'errorFields' in err &&
    Array.isArray((err as { errorFields?: unknown }).errorFields)
  )
}

const limitFieldRules: FormRule[] = [
  {
    validator: async (_, value: number | null | undefined) => {
      if (value == null) return
      if (typeof value !== 'number' || !Number.isFinite(value)) {
        throw new Error('Limit tidak valid')
      }
      if (value < 0) {
        throw new Error('Limit tidak boleh negatif')
      }
      if (value > LIMIT_MAX) {
        throw new Error(`Limit maksimal ${LIMIT_MAX_LABEL}`)
      }
    },
  },
]

const LIMIT_FIELDS: { name: keyof LimitFormValues; label: string }[] = [
  { name: 'limitSetoran', label: 'Limit Setoran' },
  { name: 'limitPenarikan', label: 'Limit Penarikan' },
  { name: 'limitPemindahbukuan', label: 'Limit Pemindahbukuan' },
  { name: 'limitPendapatan', label: 'Limit Pendapatan' },
  { name: 'limitBiaya', label: 'Limit Biaya' },
  { name: 'limitKasKasanah', label: 'Limit Kas Kasanah' },
  { name: 'limitLedger', label: 'Limit Ledger' },
  { name: 'limitReversal', label: 'Limit Reversal' },
  { name: 'limitInventaris', label: 'Limit Transaksi Inventaris' },
  { name: 'limitBdd', label: 'Limit Transaksi BDD' },
]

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
      if (isFormValidateError(err)) return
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
          {LIMIT_FIELDS.map(({ name, label }) => (
            <Form.Item key={name} name={name} label={label} rules={limitFieldRules}>
              <InputNumber
                style={{ width: '100%' }}
                min={0}
                max={LIMIT_MAX}
                precision={2}
                maxLength={18}
                placeholder="Kosong = null"
              />
            </Form.Item>
          ))}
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
