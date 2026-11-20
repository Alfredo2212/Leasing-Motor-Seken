import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { App, Button, Form, Input, Select, Switch, Typography } from 'antd'
import { ArrowLeftOutlined, TeamOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { createUser, getUser, updateUser, type UserDetail } from '../../api/users'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

const { Text } = Typography

type FormValues = {
  username: string
  fullName: string
  password?: string
  active: boolean
  aksesEdge: boolean
  homeBranch: string
}

export function UserProfilPage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const isCreate = id === undefined || id === 'baru'
  const userId = !isCreate ? Number(id) : null
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(!isCreate)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [cabangList, setCabangList] = useState<MasterCabang[]>([])
  const canReassignHome = me?.sa === true

  const homeBranchOptions = useMemo(() => {
    const aktif = cabangList.filter((c) => c.aktif && c.nama?.trim())
    const current = editing?.homeBranch
    const opts = aktif.map((c) => ({
      value: c.kodeCabang,
      label: `${c.kodeCabang} — ${c.nama}`,
    }))
    if (current && !opts.some((o) => o.value === current)) {
      const row = cabangList.find((c) => c.kodeCabang === current)
      opts.unshift({
        value: current,
        label: `${current} — ${row?.nama?.trim() || '(nonaktif / tanpa nama)'}`,
      })
    }
    return opts
  }, [cabangList, editing?.homeBranch])

  useEffect(() => {
    void listMasterCabang()
      .then(setCabangList)
      .catch(() => undefined)
  }, [])

  useEffect(() => {
    if (isCreate || userId == null || Number.isNaN(userId)) {
      form.setFieldsValue({ active: true, aksesEdge: true, homeBranch: '001' })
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
          username: detail.username,
          fullName: detail.fullName,
          password: undefined,
          active: detail.active,
          aksesEdge: detail.aksesEdge !== false,
          homeBranch: detail.homeBranch || '001',
        })
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat user')
          navigate('/setting/users', { replace: true })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [form, isCreate, message, navigate, userId])

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      if (editing?.sa && values.active === false) {
        message.error('User Security Administrator tidak boleh dinonaktifkan')
        return
      }
      setSaving(true)
      if (editing) {
        const result = await updateUser(editing.id, {
          username: values.username,
          fullName: values.fullName,
          accountStatus: values.active ? 'ACTIVE' : 'INACTIVE',
          aksesEdge: edgeLicensed ? values.aksesEdge : undefined,
          homeBranch: values.homeBranch,
        })
        message.success(result.message)
        setEditing(result.user)
        if (me?.id === result.user.id) {
          await refresh()
        }
      } else {
        const result = await createUser({
          username: values.username,
          fullName: values.fullName,
          accountStatus: values.active ? 'ACTIVE' : 'INACTIVE',
          aksesEdge: edgeLicensed ? values.aksesEdge : true,
          homeBranch: values.homeBranch,
        })
        message.success(result.message)
        navigate(`/setting/users/${result.user.id}`, { replace: true })
        return
      }
    } catch (err) {
      if (err instanceof Error && err.message) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  const title = isCreate ? 'Tambah User' : `Edit Profil — ${editing?.username ?? '…'}`
  const description = isCreate
    ? 'Buat akun user baru. Menu, hak, dan limit diatur di halaman terpisah.'
    : 'Perbarui data profil user. Menu, hak, dan limit diatur di halaman terpisah.'

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Pengguna', to: '/setting/users' },
        { label: isCreate ? 'Tambah' : 'Edit Profil' },
      ]}
      title={title}
      description={description}
      icon={<TeamOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/users')}>
          Kembali
        </Button>
      }
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        {!isCreate && editing ? (
          <div className={styles.userBadge}>
            {editing.fullName} (@{editing.username})
            {editing.sa ? ' · SA' : ''}
          </div>
        ) : null}

        <Form
          form={form}
          layout="vertical"
          initialValues={{ active: true, aksesEdge: true, homeBranch: '001' }}
          disabled={loading}
        >
          <Form.Item
            name="username"
            label="Username"
            rules={[{ required: true, message: 'Username wajib diisi' }]}
          >
            <Input autoComplete="off" />
          </Form.Item>
          <Form.Item
            name="fullName"
            label="Nama lengkap"
            rules={[{ required: true, message: 'Nama lengkap wajib diisi' }]}
          >
            <Input />
          </Form.Item>
          <Form.Item
            name="homeBranch"
            label="Home cabang"
            rules={[{ required: true, message: 'Home cabang wajib dipilih' }]}
            extra={
              !isCreate && !canReassignHome
                ? 'Hanya Security Administrator yang boleh memindahkan home cabang.'
                : undefined
            }
          >
            <Select
              options={homeBranchOptions}
              disabled={!isCreate && !canReassignHome}
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          {isCreate ? (
            <Text type="secondary" className={styles.hint}>
              Password sementara otomatis sama dengan username. Pengguna wajib mengganti password
              setelah login.
            </Text>
          ) : (
            <Text type="secondary" className={styles.hint}>
              Reset password dilakukan dari halaman Pengguna &amp; Akses.
            </Text>
          )}
          <Form.Item name="active" label="Aktif" valuePropName="checked">
            <Switch
              checkedChildren="Aktif"
              unCheckedChildren="Nonaktif"
              disabled={Boolean(editing?.sa)}
            />
          </Form.Item>
          {editing?.sa ? (
            <Text type="secondary" className={styles.hint}>
              User SA tidak boleh dinonaktifkan / dihapus.
            </Text>
          ) : null}
          {edgeLicensed ? (
            <>
              <Form.Item name="aksesEdge" label="Akses Edge" valuePropName="checked">
                <Switch checkedChildren="ON" unCheckedChildren="OFF" />
              </Form.Item>
              <Text type="secondary" className={styles.hint}>
                OFF = kill-switch: setelah push, login Edge ditolak (mis. HP hilang).
              </Text>
            </>
          ) : null}
          <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
            <Button type="primary" loading={saving} onClick={() => void onSave()}>
              Simpan Profil
            </Button>
            <Button onClick={() => navigate('/setting/users')}>Batal</Button>
          </div>
        </Form>

        {!isCreate && editing ? (
          <div style={{ marginTop: 24, display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            <QuickLink to={`/setting/menu/${editing.id}`}>Aktifkan Menu</QuickLink>
            <QuickLink to={`/setting/hak/${editing.id}`}>Hak Otorisasi</QuickLink>
            <QuickLink to={`/setting/limit/${editing.id}`}>Limit Transaksi</QuickLink>
          </div>
        ) : null}
      </div>
    </SettingPageLayout>
  )
}

function QuickLink({ to, children }: { to: string; children: ReactNode }) {
  const navigate = useNavigate()
  return (
    <Button type="default" onClick={() => navigate(to)}>
      {children}
    </Button>
  )
}
