import {
  CameraOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  ThunderboltOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { Avatar, Button, Form, Input, Typography, Upload, message } from 'antd'
import dayjs from 'dayjs'
import 'dayjs/locale/id'
import { useEffect, useState } from 'react'
import { meAvatarUrl, updateOwnProfile, uploadOwnAvatar } from '../api/auth'
import { useAuth } from '../auth/AuthContext'
import styles from './DashboardPage.module.css'

dayjs.locale('id')

type ProfileFormValues = {
  fullName: string
  nik?: string
  email?: string
  phone?: string
  jabatan?: string
  departemen?: string
}

function accountStatusLabel(status?: string | null): string {
  switch (status) {
    case 'ACTIVE':
      return 'Aktif'
    case 'INACTIVE':
      return 'Nonaktif'
    case 'LOCKED':
      return 'Terkunci'
    default:
      return status?.trim() || '—'
  }
}

export function DashboardPage() {
  const { user, avatarRevision, applyUser } = useAuth()
  const [form] = Form.useForm<ProfileFormValues>()
  const [saving, setSaving] = useState(false)
  const [uploading, setUploading] = useState(false)

  const name = user?.fullName?.trim() || user?.username || 'Pengguna'
  const nowLabel = dayjs().format('dddd, D MMMM YYYY | HH:mm [WIB]')
  const avatarSrc =
    user?.hasAvatar && user.id != null ? meAvatarUrl(avatarRevision) : undefined

  useEffect(() => {
    if (!user) return
    form.setFieldsValue({
      fullName: user.fullName ?? '',
      nik: user.nik ?? undefined,
      email: user.email ?? undefined,
      phone: user.phone ?? undefined,
      jabatan: user.jabatan ?? undefined,
      departemen: user.departemen ?? undefined,
    })
  }, [user, form])

  const onSaveProfile = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateOwnProfile({
        fullName: values.fullName.trim(),
        nik: values.nik?.trim() || null,
        email: values.email?.trim() || null,
        phone: values.phone?.trim() || null,
        jabatan: values.jabatan?.trim() || null,
        departemen: values.departemen?.trim() || null,
      })
      applyUser(result.user)
      message.success(result.message)
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) {
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal memperbarui profil')
    } finally {
      setSaving(false)
    }
  }

  const onAvatarFile = async (file: File) => {
    setUploading(true)
    try {
      const result = await uploadOwnAvatar(file)
      applyUser(result.user, { avatarChanged: true })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunggah foto profil')
    } finally {
      setUploading(false)
    }
  }

  return (
    <div className={styles.page}>
      <section className={styles.hero}>
        <div className={styles.heroBg} />
        <div className={styles.heroOverlay} />
        <div className={styles.heroContent}>
          <div className={styles.heroCopy}>
            <Typography.Title level={3} className={styles.heroTitle}>
              Selamat Datang, {name}!
            </Typography.Title>
            <p className={styles.heroDate}>{nowLabel}</p>
            {user?.lastLoginAt ? (
              <p className={styles.heroSub}>
                Login terakhir: {dayjs(user.lastLoginAt).format('dddd, D MMMM YYYY HH:mm')}
              </p>
            ) : null}
            <p className={styles.heroSub}>
              Pantau pengajuan, pencairan, dan kolektabilitas dalam satu tampilan.
            </p>
          </div>
          <div className={styles.heroPills}>
            <div className={styles.heroPill}>
              <ThunderboltOutlined />
              <span>Proses Cepat</span>
            </div>
            <div className={styles.heroPill}>
              <TeamOutlined />
              <span>Layanan Profesional</span>
            </div>
            <div className={styles.heroPill}>
              <SafetyCertificateOutlined />
              <span>Solusi Terpercaya</span>
            </div>
          </div>
        </div>
      </section>

      {/* Slot A — Phase 1: self-service profile + avatar */}
      <section className={styles.profileSection} data-dashboard-slot="A" aria-label="Profil saya">
        <header className={styles.sectionHead}>
          <h3>Profil Saya</h3>
          <span>Data pribadi — sama dengan Setting → Pengguna &amp; Akses</span>
        </header>

        <div className={styles.profileCard}>
          <div className={styles.profileAvatarCol}>
            <Avatar
              size={96}
              src={avatarSrc}
              icon={!avatarSrc ? <UserOutlined /> : undefined}
              style={{ background: 'var(--mk-primary)' }}
            />
            <Upload
              accept="image/jpeg,image/png,image/jpg"
              maxCount={1}
              showUploadList={false}
              beforeUpload={(file) => {
                void onAvatarFile(file)
                return false
              }}
            >
              <Button icon={<CameraOutlined />} loading={uploading}>
                Ganti foto
              </Button>
            </Upload>
            <p className={styles.avatarHint}>JPG/PNG, maks. 2MB</p>
          </div>

          <div className={styles.profileFormCol}>
            <Form form={form} layout="vertical" requiredMark={false}>
              <div className={styles.profileGrid}>
                <Form.Item label="Username">
                  <Input value={user?.username ?? ''} disabled />
                </Form.Item>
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
                <Form.Item label="Role (keterangan)">
                  <Input value={user?.roleLabel?.trim() || '—'} disabled />
                </Form.Item>
                <Form.Item label="Status Akun">
                  <Input value={accountStatusLabel(user?.accountStatus)} disabled />
                </Form.Item>
                <Form.Item label="Akses Mulai">
                  <Input
                    value={
                      user?.accessStartAt
                        ? dayjs(user.accessStartAt).format('DD/MM/YYYY')
                        : '—'
                    }
                    disabled
                  />
                </Form.Item>
                <Form.Item label="Akses Berakhir">
                  <Input
                    value={
                      user?.accessEndAt ? dayjs(user.accessEndAt).format('DD/MM/YYYY') : '—'
                    }
                    disabled
                  />
                </Form.Item>
              </div>
              <div className={styles.profileActions}>
                <Button type="primary" loading={saving} onClick={() => void onSaveProfile()}>
                  Simpan profil
                </Button>
              </div>
            </Form>
          </div>
        </div>
      </section>

      {/* Slot B — Phase 2: sticky note + calendar + day note */}
      <div data-dashboard-slot="B" hidden aria-hidden="true" />

      {/* Slot C — Phase 3: monthly menu / otorisasi stats */}
      <div data-dashboard-slot="C" hidden aria-hidden="true" />

      {/* Slot D — Phase 4: common chatbox */}
      <div data-dashboard-slot="D" hidden aria-hidden="true" />
    </div>
  )
}
