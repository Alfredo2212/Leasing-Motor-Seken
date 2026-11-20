import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  App,
  Avatar,
  Button,
  DatePicker,
  Drawer,
  Dropdown,
  Form,
  Input,
  Radio,
  Select,
  Space,
  Table,
  Tag,
  Upload,
} from 'antd'
import type { MenuProps } from 'antd'
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table'
import type { UploadFile } from 'antd/es/upload/interface'
import {
  DownloadOutlined,
  EditOutlined,
  FileExcelOutlined,
  FilePdfOutlined,
  LockOutlined,
  MoreOutlined,
  PlusOutlined,
  SearchOutlined,
  TeamOutlined,
  UnlockOutlined,
  UserOutlined,
} from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import {
  createUser,
  exportUsers,
  listUsers,
  resetUserFace,
  resetUserPassword,
  unlockUser,
  updateUser,
  updateUserStatus,
  uploadUserAvatar,
  userAvatarUrl,
  type AccountStatus,
  type UserDetail,
} from '../../api/users'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './PenggunaAksesPage.module.css'

type FormValues = {
  fullName: string
  nik?: string
  email?: string
  phone?: string
  jabatan?: string
  departemen?: string
  username: string
  accountStatus: AccountStatus
  homeBranch: string
  accessStartAt?: Dayjs | null
  accessEndAt?: Dayjs | null
  notes?: string
  roleLabel?: string
}

const STATUS_OPTIONS = [
  { value: 'ALL', label: 'Semua Status' },
  { value: 'ACTIVE', label: 'Aktif' },
  { value: 'INACTIVE', label: 'Nonaktif' },
  { value: 'LOCKED', label: 'Terkunci' },
] as const

const ROLE_COLORS = ['blue', 'green', 'gold', 'purple', 'cyan', 'orange'] as const

function statusLabel(status: AccountStatus): string {
  switch (status) {
    case 'ACTIVE':
      return 'Aktif'
    case 'INACTIVE':
      return 'Nonaktif'
    case 'LOCKED':
      return 'Terkunci'
  }
}

function statusClass(status: AccountStatus): string {
  switch (status) {
    case 'ACTIVE':
      return styles.statusActive
    case 'INACTIVE':
      return styles.statusInactive
    case 'LOCKED':
      return styles.statusLocked
  }
}

function statusDotClass(status: AccountStatus): string {
  switch (status) {
    case 'ACTIVE':
      return styles.dotActive
    case 'INACTIVE':
      return styles.dotInactive
    case 'LOCKED':
      return styles.dotLocked
  }
}

function roleColor(role: string | null | undefined): (typeof ROLE_COLORS)[number] {
  if (!role) return 'blue'
  let hash = 0
  for (let i = 0; i < role.length; i++) {
    hash = role.charCodeAt(i) + ((hash << 5) - hash)
  }
  return ROLE_COLORS[Math.abs(hash) % ROLE_COLORS.length]
}

function formatDateTime(value: string | null): string {
  if (!value) return '—'
  return dayjs(value).format('DD/MM/YYYY HH:mm')
}

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export function PenggunaAksesPage() {
  const { message, modal } = App.useApp()
  const { user: me } = useAuth()
  const { edgeLicensed } = useBranding()
  const [users, setUsers] = useState<UserDetail[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState<string>('ALL')
  const [statusFilter, setStatusFilter] = useState<string>('ALL')
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [avatarFile, setAvatarFile] = useState<File | null>(null)
  const [avatarPreview, setAvatarPreview] = useState<string | null>(null)
  const [avatarCache, setAvatarCache] = useState(0)
  const [cabangList, setCabangList] = useState<MasterCabang[]>([])
  const [form] = Form.useForm<FormValues>()
  const [pagination, setPagination] = useState<TablePaginationConfig>({
    current: 1,
    pageSize: 10,
    showSizeChanger: true,
    showTotal: (total, range) =>
      `Menampilkan ${range[0]} - ${range[1]} dari ${total} pengguna`,
  })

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

  const roleOptions = useMemo(() => {
    const roles = new Set<string>()
    users.forEach((u) => {
      if (u.roleLabel?.trim()) roles.add(u.roleLabel.trim())
    })
    return [
      { value: 'ALL', label: 'Semua Role' },
      ...Array.from(roles)
        .sort((a, b) => a.localeCompare(b, 'id'))
        .map((r) => ({ value: r, label: r })),
    ]
  }, [users])

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const list = await listUsers({
        q: search || undefined,
        role: roleFilter,
        status: statusFilter as AccountStatus | 'ALL',
      })
      setUsers(list)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar pengguna')
    } finally {
      setLoading(false)
    }
  }, [search, roleFilter, statusFilter])

  useEffect(() => {
    void load()
  }, [load])

  useEffect(() => {
    void listMasterCabang()
      .then(setCabangList)
      .catch(() => {
        /* list cabang opsional untuk dropdown; error tampil saat simpan bila invalid */
      })
  }, [])

  const openCreate = () => {
    setEditing(null)
    setAvatarFile(null)
    setAvatarPreview(null)
    form.resetFields()
    form.setFieldsValue({ accountStatus: 'ACTIVE', homeBranch: '001' })
    setDrawerOpen(true)
  }

  const openEdit = (row: UserDetail) => {
    setEditing(row)
    setAvatarFile(null)
    setAvatarPreview(row.hasAvatar ? userAvatarUrl(row.id, avatarCache) : null)
    form.setFieldsValue({
      fullName: row.fullName,
      nik: row.nik ?? undefined,
      email: row.email ?? undefined,
      phone: row.phone ?? undefined,
      jabatan: row.jabatan ?? undefined,
      departemen: row.departemen ?? undefined,
      roleLabel: row.roleLabel ?? undefined,
      username: row.username,
      accountStatus: row.accountStatus,
      homeBranch: row.homeBranch || '001',
      accessStartAt: row.accessStartAt ? dayjs(row.accessStartAt) : null,
      accessEndAt: row.accessEndAt ? dayjs(row.accessEndAt) : null,
      notes: row.notes ?? undefined,
    })
    setDrawerOpen(true)
  }

  const closeDrawer = () => {
    setDrawerOpen(false)
    setEditing(null)
    setAvatarFile(null)
    setAvatarPreview(null)
    form.resetFields()
  }

  const onAvatarChange = (fileList: UploadFile[]) => {
    const file = fileList[0]?.originFileObj
    if (!file) {
      setAvatarFile(null)
      setAvatarPreview(editing?.hasAvatar ? userAvatarUrl(editing.id, avatarCache) : null)
      return
    }
    setAvatarFile(file)
    setAvatarPreview(URL.createObjectURL(file))
  }

  const onSave = async () => {
    try {
      const values = await form.validateFields()

      setSaving(true)
      const payload = {
        username: values.username.trim(),
        fullName: values.fullName.trim(),
        nik: values.nik?.trim() || null,
        email: values.email?.trim() || null,
        phone: values.phone?.trim() || null,
        jabatan: values.jabatan?.trim() || null,
        departemen: values.departemen?.trim() || null,
        roleLabel: values.roleLabel?.trim() || null,
        accountStatus: values.accountStatus,
        homeBranch: values.homeBranch,
        accessStartAt: values.accessStartAt ? values.accessStartAt.format('YYYY-MM-DD') : null,
        accessEndAt: values.accessEndAt ? values.accessEndAt.format('YYYY-MM-DD') : null,
        notes: values.notes?.trim() || null,
      }

      let saved: UserDetail
      if (editing) {
        const result = await updateUser(editing.id, payload)
        message.success(result.message)
        saved = result.user
      } else {
        const result = await createUser(payload)
        message.success(result.message)
        saved = result.user
      }

      if (avatarFile) {
        const avatarResult = await uploadUserAvatar(saved.id, avatarFile)
        saved = avatarResult.user
        setAvatarCache(Date.now())
      }

      closeDrawer()
      await load()
      if (saved.hasAvatar) {
        setAvatarCache(Date.now())
      }
    } catch (err) {
      if (err instanceof Error && err.message) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  const changeStatus = async (row: UserDetail, status: AccountStatus) => {
    try {
      const result = await updateUserStatus(row.id, status)
      message.success(result.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memperbarui status')
    }
  }

  /** Setelah unlock/reset dari filter Terkunci, tampilkan semua agar baris tidak "menghilang". */
  const reloadAfterLeavingLocked = () => {
    if (statusFilter === 'LOCKED') {
      setStatusFilter('ALL')
    } else {
      void load()
    }
  }

  const confirmResetPassword = (row: UserDetail) => {
    const wasLocked = row.accountStatus === 'LOCKED'
    modal.confirm({
      title: 'Reset Password?',
      content: wasLocked
        ? `Password ${row.username} akan direset menjadi sama dengan username, dan status terkunci akan diaktifkan. Pengguna wajib mengganti password setelah login.`
        : `Password ${row.username} akan direset menjadi sama dengan username. Pengguna wajib mengganti password setelah login.`,
      okText: 'Reset',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          const result = await resetUserPassword(row.id)
          message.success(result.message)
          if (wasLocked) {
            reloadAfterLeavingLocked()
          } else {
            await load()
          }
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mereset password')
          throw err
        }
      },
    })
  }

  const confirmResetFace = (row: UserDetail) => {
    modal.confirm({
      title: 'Reset Wajah Edge?',
      content: `Embedding wajah ${row.username} akan dihapus di Edge setelah push. User harus enroll ulang saat buka aplikasi Edge.`,
      okText: 'Reset Wajah',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          const result = await resetUserFace(row.id)
          message.success(result.message)
          await load()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mereset wajah')
          throw err
        }
      },
    })
  }

  const confirmUnlock = (row: UserDetail) => {
    modal.confirm({
      title: 'Buka Kunci Akun?',
      content: `Akun ${row.username} akan diaktifkan kembali. Password sementara sama dengan username; pengguna wajib mengganti password.`,
      okText: 'Buka Kunci',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          const result = await unlockUser(row.id)
          message.success(result.message)
          reloadAfterLeavingLocked()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal membuka kunci akun')
          throw err
        }
      },
    })
  }

  const handleExport = async (format: 'xlsx' | 'pdf') => {
    try {
      const blob = await exportUsers(format, {
        q: search || undefined,
        role: roleFilter,
        status: statusFilter as AccountStatus | 'ALL',
      })
      downloadBlob(blob, format === 'pdf' ? 'daftar-pengguna.pdf' : 'daftar-pengguna.xlsx')
      message.success(`Export ${format.toUpperCase()} berhasil`)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengekspor data')
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'xlsx',
      icon: <FileExcelOutlined />,
      label: 'Export Excel (.xlsx)',
      onClick: () => void handleExport('xlsx'),
    },
    {
      key: 'pdf',
      icon: <FilePdfOutlined />,
      label: 'Export PDF (.pdf)',
      onClick: () => void handleExport('pdf'),
    },
  ]

  const buildRowActions = (row: UserDetail): MenuProps['items'] => {
    const items: MenuProps['items'] = [
      {
        key: 'edit',
        icon: <EditOutlined />,
        label: 'Edit',
        onClick: () => openEdit(row),
      },
    ]

    if (!row.sa) {
      if (row.accountStatus === 'INACTIVE') {
        items.push({
          key: 'activate',
          label: 'Aktifkan',
          onClick: () => void changeStatus(row, 'ACTIVE'),
        })
      }
      if (row.accountStatus === 'ACTIVE') {
        items.push({
          key: 'deactivate',
          label: 'Nonaktifkan',
          onClick: () => void changeStatus(row, 'INACTIVE'),
        })
        items.push({
          key: 'lock',
          icon: <LockOutlined />,
          label: 'Kunci Akun',
          onClick: () => void changeStatus(row, 'LOCKED'),
        })
      }
      if (row.accountStatus === 'LOCKED') {
        items.push({
          key: 'unlock',
          icon: <UnlockOutlined />,
          label: 'Buka Kunci',
          onClick: () => {
            // Delay supaya dropdown sempat tutup sebelum modal (hindari clash portal antd).
            window.setTimeout(() => confirmUnlock(row), 0)
          },
        })
      }
    }

    items.push({
      key: 'reset-password',
      label: 'Reset Password',
      onClick: () => {
        window.setTimeout(() => confirmResetPassword(row), 0)
      },
    })

    if (edgeLicensed && me?.sa) {
      items.push({
        key: 'reset-face',
        label: 'Reset Wajah Edge',
        onClick: () => {
          window.setTimeout(() => confirmResetFace(row), 0)
        },
      })
    }

    return items
  }

  const columns: ColumnsType<UserDetail> = [
    {
      title: 'No',
      width: 60,
      render: (_, __, index) => {
        const current = pagination.current ?? 1
        const size = pagination.pageSize ?? 10
        return (current - 1) * size + index + 1
      },
    },
    {
      title: 'Nama Lengkap',
      dataIndex: 'fullName',
      render: (_, row) => (
        <div className={styles.userCell}>
          <Avatar
            src={row.hasAvatar ? userAvatarUrl(row.id, avatarCache) : undefined}
            icon={!row.hasAvatar ? <UserOutlined /> : undefined}
          />
          <span>{row.fullName}</span>
        </div>
      ),
    },
    { title: 'Username', dataIndex: 'username', width: 130 },
    {
      title: 'Home',
      dataIndex: 'homeBranch',
      width: 80,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Role',
      dataIndex: 'roleLabel',
      width: 150,
      render: (v: string | null) => (v ? <Tag color={roleColor(v)}>{v}</Tag> : '—'),
    },
    {
      title: 'Status',
      dataIndex: 'accountStatus',
      width: 120,
      render: (status: AccountStatus) => (
        <span className={statusClass(status)}>
          <span className={`${styles.statusDot} ${statusDotClass(status)}`} />
          {statusLabel(status)}
        </span>
      ),
    },
    {
      title: 'Terakhir Login',
      dataIndex: 'lastLoginAt',
      width: 160,
      render: (v: string | null) => formatDateTime(v),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 100,
      render: (_, row) => (
        <Space>
          <Button type="text" icon={<EditOutlined />} onClick={() => openEdit(row)} />
          <Dropdown menu={{ items: buildRowActions(row) }} trigger={['click']}>
            <Button type="text" icon={<MoreOutlined />} />
          </Dropdown>
        </Space>
      ),
    },
  ]

  const isSaEditing = Boolean(editing?.sa)

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Pengguna & Akses' },
      ]}
      title="Pengguna & Akses"
      description="Kelola pengguna sistem, profil, status akun, dan informasi login."
      icon={<TeamOutlined />}
    >
      <div className={styles.toolbar}>
        <div className={styles.toolbarLeft}>
          <Input
            className={styles.searchInput}
            placeholder="Cari nama, username, email, atau NIK..."
            prefix={<SearchOutlined />}
            allowClear
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            onPressEnter={() => setSearch(searchInput.trim())}
          />
          <Select
            className={styles.filterSelect}
            value={roleFilter}
            options={roleOptions}
            onChange={setRoleFilter}
          />
          <Select
            className={styles.filterSelect}
            value={statusFilter}
            options={STATUS_OPTIONS.map((o) => ({ value: o.value, label: o.label }))}
            onChange={setStatusFilter}
          />
        </div>
        <div className={styles.toolbarRight}>
          <Dropdown menu={{ items: exportMenu }}>
            <Button icon={<DownloadOutlined />}>Export</Button>
          </Dropdown>
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            Tambah Pengguna
          </Button>
        </div>
      </div>

      <div className={styles.tablePanel}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={users}
          pagination={pagination}
          onChange={(p) => setPagination((prev) => ({ ...prev, ...p }))}
        />
      </div>

      <Drawer
        title={editing ? 'Edit Pengguna' : 'Tambah Pengguna'}
        open={drawerOpen}
        onClose={closeDrawer}
        width={520}
        destroyOnHidden
        footer={
          <div className={styles.drawerFooter}>
            <Button onClick={closeDrawer}>Batal</Button>
            <Button type="primary" loading={saving} onClick={() => void onSave()}>
              Simpan
            </Button>
          </div>
        }
      >
        <div className={styles.avatarUpload}>
          <Avatar
            size={64}
            src={avatarPreview ?? undefined}
            icon={!avatarPreview ? <UserOutlined /> : undefined}
          />
          <Upload
            accept="image/jpeg,image/png,image/jpg"
            maxCount={1}
            showUploadList={false}
            beforeUpload={() => false}
            onChange={({ fileList }) => onAvatarChange(fileList)}
          >
            <Button>Unggah Foto</Button>
          </Upload>
        </div>

        <Form
          form={form}
          layout="vertical"
          initialValues={{ accountStatus: 'ACTIVE', homeBranch: '001' }}
        >
          <div className={styles.drawerSection}>
            <p className={styles.drawerSectionTitle}>Data Pribadi</p>
            <Form.Item
              name="fullName"
              label="Nama Lengkap"
              rules={[{ required: true, message: 'Nama lengkap wajib diisi' }]}
            >
              <Input />
            </Form.Item>
            <Form.Item name="nik" label="NIK / Employee ID">
              <Input />
            </Form.Item>
            <Form.Item name="email" label="Email">
              <Input type="email" />
            </Form.Item>
            <Form.Item name="phone" label="No. HP">
              <Input />
            </Form.Item>
            <Form.Item name="jabatan" label="Jabatan">
              <Input placeholder="Contoh: Credit Analyst" />
            </Form.Item>
            <Form.Item name="departemen" label="Departemen">
              <Input placeholder="Contoh: Kredit" />
            </Form.Item>
            <Form.Item name="roleLabel" label="Role (keterangan)">
              <Input placeholder="Contoh: Marketing, Teller" />
            </Form.Item>
            <Form.Item
              name="homeBranch"
              label="Home cabang"
              rules={[{ required: true, message: 'Home cabang wajib dipilih' }]}
              extra={
                editing && !canReassignHome
                  ? 'Hanya Security Administrator yang boleh memindahkan home cabang.'
                  : 'Hanya cabang AKTIF ber-nama. Slot baru dari Lisensi → BRANCH.'
              }
            >
              <Select
                options={homeBranchOptions}
                disabled={Boolean(editing) && !canReassignHome}
                showSearch
                optionFilterProp="label"
              />
            </Form.Item>
          </div>

          <div className={styles.drawerSection}>
            <p className={styles.drawerSectionTitle}>Data Login</p>
            <Form.Item
              name="username"
              label="Username"
              rules={[{ required: true, message: 'Username wajib diisi' }]}
            >
              <Input autoComplete="off" />
            </Form.Item>
            {!editing ? (
              <p style={{ fontSize: 12, color: '#6b7280', marginTop: -8, marginBottom: 16 }}>
                Password sementara otomatis sama dengan username. Pengguna wajib mengganti password
                setelah login pertama.
              </p>
            ) : (
              <p style={{ fontSize: 12, color: '#6b7280', marginTop: -8, marginBottom: 16 }}>
                Untuk mereset password, gunakan aksi <strong>Reset Password</strong> di menu baris.
              </p>
            )}
            <Form.Item name="accountStatus" label="Status Akun">
              <Radio.Group disabled={isSaEditing}>
                <Radio value="ACTIVE">Aktif</Radio>
                <Radio value="INACTIVE">Nonaktif</Radio>
                <Radio value="LOCKED">Terkunci</Radio>
              </Radio.Group>
            </Form.Item>
            {isSaEditing ? (
              <p style={{ fontSize: 12, color: '#6b7280', marginTop: -8 }}>
                Status Security Administrator tidak dapat diubah.
              </p>
            ) : null}
            <Form.Item name="accessStartAt" label="Tanggal Mulai Akses">
              <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
            </Form.Item>
            <Form.Item name="accessEndAt" label="Tanggal Berakhir Akses">
              <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
            </Form.Item>
          </div>

          <div className={styles.drawerSection}>
            <p className={styles.drawerSectionTitle}>Catatan</p>
            <Form.Item name="notes">
              <Input.TextArea rows={3} placeholder="Catatan internal..." />
            </Form.Item>
          </div>
        </Form>
      </Drawer>
    </SettingPageLayout>
  )
}
