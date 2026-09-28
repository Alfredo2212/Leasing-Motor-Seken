import { useEffect, useState } from 'react'
import {
  Button,
  Checkbox,
  Form,
  Input,
  InputNumber,
  Modal,
  Space,
  Switch,
  Table,
  Tabs,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams } from 'react-router-dom'
import { MENU_CATALOG } from '../access/menuCatalog'
import {
  createUser,
  fetchHakCatalog,
  fetchMenuCatalog,
  getUser,
  listUsers,
  replaceUserHak,
  replaceUserMenus,
  updateUser,
  updateUserLimits,
  type MenuCatalogItem,
  type UserDetail,
} from '../api/users'
import { useAuth } from '../auth/AuthContext'

const { Title, Text } = Typography

const DEFAULT_HAK = [
  { code: 'DROPPING_KREDIT', label: 'DROPPING_KREDIT' },
  { code: 'OTOR_TELLER', label: 'OTOR_TELLER' },
  { code: 'OTOR_REVERSAL', label: 'OTOR_REVERSAL' },
  { code: 'OTOR_PELUNASAN_DIPERCEPAT', label: 'OTOR_PELUNASAN_DIPERCEPAT' },
]

type UserFormValues = {
  username: string
  fullName: string
  password?: string
  active: boolean
}

type LimitFormValues = {
  limitTeller: number | null
  limitReversal: number | null
}

export function UsersPage() {
  const [users, setUsers] = useState<UserDetail[]>([])
  const [loading, setLoading] = useState(false)
  const [catalog, setCatalog] = useState<MenuCatalogItem[]>([])
  const [hakCatalog, setHakCatalog] = useState<MenuCatalogItem[]>(DEFAULT_HAK)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [selectedMenus, setSelectedMenus] = useState<string[]>([])
  const [selectedHak, setSelectedHak] = useState<string[]>([])
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<UserFormValues>()
  const [limitForm] = Form.useForm<LimitFormValues>()
  const [searchParams, setSearchParams] = useSearchParams()
  const { user: me, refresh } = useAuth()

  const rawTab = searchParams.get('tab')
  const tab =
    rawTab === 'limit' ? 'limit' : rawTab === 'menu' ? 'menu' : rawTab === 'hak' ? 'hak' : 'profil'

  const load = async () => {
    setLoading(true)
    try {
      const [list, cat, hak] = await Promise.all([
        listUsers(),
        fetchMenuCatalog(),
        fetchHakCatalog().catch(() => DEFAULT_HAK),
      ])
      setUsers(list)
      setCatalog(cat.length > 0 ? cat : MENU_CATALOG.map((m) => ({ code: m.code, label: m.label })))
      setHakCatalog(hak.length > 0 ? hak : DEFAULT_HAK)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat data user')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const openCreate = () => {
    setEditing(null)
    setSelectedMenus([])
    setSelectedHak([])
    form.resetFields()
    form.setFieldsValue({ active: true })
    limitForm.setFieldsValue({ limitTeller: null, limitReversal: null })
    setModalOpen(true)
    setSearchParams({ tab: 'profil' })
  }

  const openEdit = async (row: UserDetail) => {
    try {
      const detail = await getUser(row.id)
      setEditing(detail)
      setSelectedMenus(detail.menus ?? [])
      setSelectedHak(detail.hakOtorisasi ?? [])
      form.setFieldsValue({
        username: detail.username,
        fullName: detail.fullName,
        password: undefined,
        active: detail.active,
      })
      limitForm.setFieldsValue({
        limitTeller: detail.limits?.limitTeller ?? null,
        limitReversal: detail.limits?.limitReversal ?? null,
      })
      setModalOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat user')
    }
  }

  const maybeRefreshMe = async (userId: number) => {
    if (me?.id === userId) {
      await refresh()
    }
  }

  const onSaveProfil = async () => {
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
          password: values.password,
          active: values.active,
        })
        message.success(result.message)
        setEditing(result.user)
        await maybeRefreshMe(result.user.id)
      } else {
        const result = await createUser({
          username: values.username,
          fullName: values.fullName,
          password: values.password ?? '',
          active: values.active,
          menuCodes: selectedMenus,
        })
        message.success(result.message)
        setEditing(result.user)
        setSelectedMenus(result.user.menus ?? [])
        setSelectedHak(result.user.hakOtorisasi ?? [])
      }
      await load()
    } catch (err) {
      if (err instanceof Error && err.message) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  const onSaveMenus = async () => {
    if (!editing) {
      message.warning('Simpan profil user terlebih dahulu sebelum mengatur menu')
      return
    }
    try {
      setSaving(true)
      const result = await replaceUserMenus(editing.id, selectedMenus)
      message.success(result.message)
      setEditing(result.user)
      setSelectedMenus(result.user.menus ?? [])
      await load()
      await maybeRefreshMe(editing.id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan menu')
    } finally {
      setSaving(false)
    }
  }

  const onSaveHak = async () => {
    if (!editing) {
      message.warning('Simpan profil user terlebih dahulu sebelum mengatur HAK')
      return
    }
    try {
      setSaving(true)
      const result = await replaceUserHak(editing.id, selectedHak)
      message.success(result.message)
      setEditing(result.user)
      setSelectedHak(result.user.hakOtorisasi ?? [])
      await load()
      await maybeRefreshMe(editing.id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan HAK')
    } finally {
      setSaving(false)
    }
  }

  const onSaveLimits = async () => {
    if (!editing) {
      message.warning('Simpan profil user terlebih dahulu sebelum mengatur limit')
      return
    }
    try {
      const values = await limitForm.validateFields()
      setSaving(true)
      const result = await updateUserLimits(editing.id, {
        limitTeller: values.limitTeller ?? null,
        limitReversal: values.limitReversal ?? null,
      })
      message.success(result.message)
      setEditing(result.user)
      limitForm.setFieldsValue({
        limitTeller: result.user.limits?.limitTeller ?? null,
        limitReversal: result.user.limits?.limitReversal ?? null,
      })
      await load()
      await maybeRefreshMe(editing.id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan limit')
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<UserDetail> = [
    { title: 'Username', dataIndex: 'username' },
    { title: 'Nama', dataIndex: 'fullName' },
    {
      title: 'SA',
      dataIndex: 'sa',
      render: (v: boolean) => (v ? 'Ya' : 'Tidak'),
      width: 80,
    },
    {
      title: 'Aktif',
      dataIndex: 'active',
      render: (v: boolean) => (v ? 'Ya' : 'Tidak'),
      width: 80,
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, row) => (
        <Button type="link" onClick={() => void openEdit(row)}>
          Edit
        </Button>
      ),
    },
  ]

  return (
    <div>
      <Space style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }}>
        <Title level={4} style={{ margin: 0 }}>
          Setting — User
        </Title>
        <Button type="primary" onClick={openCreate}>
          Tambah User
        </Button>
      </Space>

      <Table rowKey="id" loading={loading} columns={columns} dataSource={users} pagination={{ pageSize: 10 }} />

      <Modal
        title={editing ? `Edit User — ${editing.username}` : 'Tambah User'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        width={760}
        footer={null}
        destroyOnClose
      >
        <Tabs
          activeKey={tab}
          onChange={(key) => setSearchParams({ tab: key })}
          items={[
            {
              key: 'profil',
              label: 'Profil',
              children: (
                <Form form={form} layout="vertical" initialValues={{ active: true }}>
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
                    name="password"
                    label={editing ? 'Password (opsional)' : 'Password'}
                    rules={
                      editing
                        ? []
                        : [
                            { required: true, message: 'Password wajib diisi' },
                            { min: 6, message: 'Password minimal 6 karakter' },
                          ]
                    }
                  >
                    <Input.Password autoComplete="new-password" />
                  </Form.Item>
                  <Form.Item name="active" label="Aktif" valuePropName="checked">
                    <Switch
                      checkedChildren="Aktif"
                      unCheckedChildren="Nonaktif"
                      disabled={Boolean(editing?.sa)}
                    />
                  </Form.Item>
                  {editing?.sa ? (
                    <Text type="secondary">
                      User SA tidak boleh dinonaktifkan / dihapus.
                    </Text>
                  ) : null}
                  <Space style={{ marginTop: 8 }}>
                    <Button type="primary" loading={saving} onClick={() => void onSaveProfil()}>
                      Simpan Profil
                    </Button>
                    <Button onClick={() => setModalOpen(false)}>Tutup</Button>
                  </Space>
                </Form>
              ),
            },
            {
              key: 'menu',
              label: 'Aktifkan Menu',
              children: (
                <div>
                  <Text type="secondary">
                    DASHBOARD selalu tersedia. Menu ≠ HAK ≠ Limit (tiga sumbu terpisah).
                  </Text>
                  <div style={{ marginTop: 12, maxHeight: 360, overflow: 'auto' }}>
                    <Checkbox.Group
                      style={{ display: 'flex', flexDirection: 'column', gap: 6 }}
                      value={selectedMenus}
                      onChange={(vals) => setSelectedMenus(vals as string[])}
                      options={catalog.map((c) => ({ label: c.label, value: c.code }))}
                    />
                  </div>
                  <Space style={{ marginTop: 16 }}>
                    <Button type="primary" loading={saving} onClick={() => void onSaveMenus()}>
                      Simpan Menu
                    </Button>
                  </Space>
                </div>
              ),
            },
            {
              key: 'hak',
              label: 'HAK OTORISASI',
              children: (
                <div>
                  <Text type="secondary">
                    Hak memutus otorisasi — terpisah dari menu Otorisasi.
                  </Text>
                  <div style={{ marginTop: 12 }}>
                    <Checkbox.Group
                      style={{ display: 'flex', flexDirection: 'column', gap: 6 }}
                      value={selectedHak}
                      onChange={(vals) => setSelectedHak(vals as string[])}
                      options={hakCatalog.map((c) => ({ label: c.label, value: c.code }))}
                    />
                  </div>
                  <Space style={{ marginTop: 16 }}>
                    <Button type="primary" loading={saving} onClick={() => void onSaveHak()}>
                      Simpan HAK
                    </Button>
                  </Space>
                </div>
              ),
            },
            {
              key: 'limit',
              label: 'Limit User',
              children: (
                <Form form={limitForm} layout="vertical">
                  <Text type="secondary">
                    Kosong (null) = belum diisi — nanti semua nominal wajib otor. Boleh diisi untuk SA.
                  </Text>
                  <Form.Item
                    name="limitTeller"
                    label="Limit teller"
                    style={{ marginTop: 12 }}
                  >
                    <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
                  </Form.Item>
                  <Form.Item name="limitReversal" label="Limit reversal">
                    <InputNumber style={{ width: '100%' }} min={0} placeholder="Kosong = null" />
                  </Form.Item>
                  <Space>
                    <Button type="primary" loading={saving} onClick={() => void onSaveLimits()}>
                      Simpan Limit
                    </Button>
                  </Space>
                </Form>
              ),
            },
          ]}
        />
      </Modal>
    </div>
  )
}
