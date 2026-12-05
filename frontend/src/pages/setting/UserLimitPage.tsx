import { useEffect, useMemo, useState } from 'react'
import { App, Button, Form, InputNumber, Select, type FormRule } from 'antd'
import { ArrowLeftOutlined, WalletOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
import {
  getUser,
  updateUserLimits,
  type LimitsByCabang,
  type UserDetail,
  type UserLimits,
} from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

const KODE_KONSOL = '000'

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

const LIMIT_FIELDS: { name: keyof UserLimits; label: string }[] = [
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
  { name: 'limitPersediaan', label: 'Limit Persediaan' },
]

function emptyLimits(): UserLimits {
  return {
    limitSetoran: null,
    limitPenarikan: null,
    limitPemindahbukuan: null,
    limitPendapatan: null,
    limitBiaya: null,
    limitKasKasanah: null,
    limitLedger: null,
    limitReversal: null,
    limitInventaris: null,
    limitBdd: null,
    limitPersediaan: null,
  }
}

type FormShape = Record<string, UserLimits>

function sameNumber(a: number | null | undefined, b: number | null | undefined): boolean {
  if (a == null && b == null) return true
  if (a == null || b == null) return false
  return Number(a) === Number(b)
}

function limitsEqual(a: UserLimits, b: UserLimits): boolean {
  return LIMIT_FIELDS.every(({ name }) => sameNumber(a[name], b[name]))
}

/** Jika semua cabang sama → isi 000; jika beda → 000 kosong. */
function deriveKonsol(byCabang: LimitsByCabang, kodes: string[]): UserLimits {
  if (kodes.length === 0) return emptyLimits()
  const first = byCabang[kodes[0]] ?? emptyLimits()
  for (let i = 1; i < kodes.length; i++) {
    if (!limitsEqual(first, byCabang[kodes[i]] ?? emptyLimits())) {
      return emptyLimits()
    }
  }
  return { ...first }
}

export function UserLimitPage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const [form] = Form.useForm<FormShape>()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [cabangs, setCabangs] = useState<MasterCabang[]>([])
  const [selectedKode, setSelectedKode] = useState<string>(KODE_KONSOL)

  const concreteKodes = useMemo(
    () => cabangs.map((c) => c.kodeCabang).sort(),
    [cabangs],
  )
  const showKonsol = concreteKodes.length > 1
  const displayKodes = useMemo(
    () => (showKonsol ? [KODE_KONSOL, ...concreteKodes] : concreteKodes),
    [showKonsol, concreteKodes],
  )
  const cabangNama = useMemo(() => {
    const names = new Map<string, string>()
    for (const cabang of cabangs) {
      const nama = cabang.nama?.trim()
      if (nama) names.set(cabang.kodeCabang, nama)
    }
    return names
  }, [cabangs])
  const cabangOptions = useMemo(
    () =>
      displayKodes.map((kode) => {
        if (kode === KODE_KONSOL) {
          return { value: kode, label: '000 — Isi cepat (salin ke semua cabang)' }
        }
        const nama = cabangNama.get(kode)
        return { value: kode, label: nama ? `${kode} — ${nama}` : kode }
      }),
    [cabangNama, displayKodes],
  )
  const showCabangPicker = cabangOptions.length > 1

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/limit', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, cabangList] = await Promise.all([getUser(userId), listMasterCabang()])
        if (cancelled) return
        const kodes = cabangList.map((c) => c.kodeCabang).sort()
        const byCabang: LimitsByCabang = {}
        for (const k of kodes) {
          byCabang[k] = { ...emptyLimits(), ...(detail.limitsByCabang?.[k] ?? {}) }
        }
        const shape: FormShape = { ...byCabang }
        if (kodes.length > 1) {
          shape[KODE_KONSOL] = deriveKonsol(byCabang, kodes)
        }
        setEditing(detail)
        setCabangs(cabangList)
        setSelectedKode(kodes.length > 1 ? KODE_KONSOL : (kodes[0] ?? KODE_KONSOL))
        form.setFieldsValue(shape)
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
  }, [form, navigate, userId, message])

  const onSelectCabang = (kode: string) => {
    if (kode === KODE_KONSOL && showKonsol) {
      const values = form.getFieldsValue(true) as FormShape
      const byCabang: LimitsByCabang = {}
      for (const k of concreteKodes) {
        byCabang[k] = { ...emptyLimits(), ...(values[k] ?? {}) }
      }
      form.setFieldValue(KODE_KONSOL, deriveKonsol(byCabang, concreteKodes))
    }
    setSelectedKode(kode)
  }

  const onKonsolFieldChange = (field: keyof UserLimits, value: number | null) => {
    if (!showKonsol) return
    const patch: Partial<FormShape> = {}
    for (const k of concreteKodes) {
      patch[k] = { ...(form.getFieldValue(k) as UserLimits), [field]: value }
    }
    form.setFieldsValue(patch)
  }

  const onSave = async () => {
    if (!editing) return
    try {
      await form.validateFields()
      setSaving(true)
      const values = form.getFieldsValue(true) as FormShape
      const payload: LimitsByCabang = {}
      for (const k of concreteKodes) {
        const row = values[k] ?? emptyLimits()
        payload[k] = {
          limitSetoran: row.limitSetoran ?? null,
          limitPenarikan: row.limitPenarikan ?? null,
          limitPemindahbukuan: row.limitPemindahbukuan ?? null,
          limitPendapatan: row.limitPendapatan ?? null,
          limitBiaya: row.limitBiaya ?? null,
          limitKasKasanah: row.limitKasKasanah ?? null,
          limitLedger: row.limitLedger ?? null,
          limitReversal: row.limitReversal ?? null,
          limitInventaris: row.limitInventaris ?? null,
          limitBdd: row.limitBdd ?? null,
          limitPersediaan: row.limitPersediaan ?? null,
        }
      }
      const result = await updateUserLimits(editing.id, payload)
      message.success(result.message)
      setEditing(result.user)
      const byCabang: LimitsByCabang = {}
      for (const k of concreteKodes) {
        byCabang[k] = { ...emptyLimits(), ...(result.user.limitsByCabang?.[k] ?? {}) }
      }
      const shape: FormShape = { ...byCabang }
      if (showKonsol) shape[KODE_KONSOL] = deriveKonsol(byCabang, concreteKodes)
      form.setFieldsValue(shape)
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
      description="Kosong (null) = wajib otorisasi. Pilih cabang di dropdown. Isi 000 sekali untuk menyalin ke semua cabang; cek overlimit memakai home pengaju."
      icon={<WalletOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/limit')}>
          Kembali
        </Button>
      }
    >
      <div className={styles.panel} style={{ maxWidth: 720 }}>
        {editing ? (
          <div className={styles.userBadge}>
            {editing.fullName} (@{editing.username}) — home {editing.homeBranch}
          </div>
        ) : null}
        <Form form={form} layout="vertical" disabled={loading} preserve>
          {showCabangPicker ? (
            <div style={{ marginBottom: 16 }}>
              <div style={{ fontWeight: 600, marginBottom: 8 }}>Cabang</div>
              <Select
                style={{ width: '100%' }}
                value={selectedKode}
                options={cabangOptions}
                showSearch
                optionFilterProp="label"
                onChange={onSelectCabang}
              />
              {selectedKode === KODE_KONSOL ? (
                <p className={styles.hint} style={{ marginTop: 8 }}>
                  Nilai yang diisi di sini disalin ke semua cabang.
                </p>
              ) : null}
            </div>
          ) : null}
          {displayKodes.map((kode) => (
            <div
              key={kode}
              style={{ display: kode === selectedKode ? 'block' : 'none', marginBottom: 8 }}
            >
              {showCabangPicker ? null : (
                <div style={{ fontWeight: 700, marginBottom: 8 }}>
                  Cabang {kode}
                  {cabangNama.get(kode) ? ` — ${cabangNama.get(kode)}` : ''}
                </div>
              )}
              {LIMIT_FIELDS.map(({ name, label }) => (
                <Form.Item
                  key={`${kode}-${name}`}
                  name={[kode, name]}
                  label={label}
                  rules={limitFieldRules}
                >
                  <InputNumber
                    style={{ width: '100%' }}
                    min={0}
                    max={LIMIT_MAX}
                    precision={2}
                    maxLength={18}
                    placeholder="Kosong = null"
                    onChange={(v) => {
                      if (kode === KODE_KONSOL) {
                        onKonsolFieldChange(name, typeof v === 'number' ? v : null)
                      }
                    }}
                  />
                </Form.Item>
              ))}
            </div>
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
