import { useEffect, useState } from 'react'
import { App, Button, Checkbox } from 'antd'
import { ArrowLeftOutlined, UnorderedListOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { MENU_CATALOG } from '../../access/menuCatalog'
import {
  fetchMenuCatalog,
  getUser,
  replaceUserMenus,
  type MenuCatalogItem,
  type UserDetail,
} from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

export function UserMenuPage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [catalog, setCatalog] = useState<MenuCatalogItem[]>([])
  const [selectedMenus, setSelectedMenus] = useState<string[]>([])

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/menu', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, cat] = await Promise.all([getUser(userId), fetchMenuCatalog()])
        if (cancelled) return
        setEditing(detail)
        // Pending di-inject otomatis di backend — jangan tampil di checklist
        setSelectedMenus((detail.menus ?? []).filter((c) => c !== 'OTORISASI_PENDING'))
        setCatalog(
          (cat.length > 0 ? cat : MENU_CATALOG.map((m) => ({ code: m.code, label: m.label }))).filter(
            (c) => c.code !== 'OTORISASI_PENDING',
          ),
        )
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat data menu')
          navigate('/setting/menu', { replace: true })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [navigate, userId])

  const onSave = async () => {
    if (!editing) return
    try {
      setSaving(true)
      const result = await replaceUserMenus(editing.id, selectedMenus)
      message.success(result.message)
      setEditing(result.user)
      setSelectedMenus((result.user.menus ?? []).filter((c) => c !== 'OTORISASI_PENDING'))
      if (me?.id === editing.id) {
        await refresh()
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan menu')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Aktifkan Menu', to: '/setting/menu' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Aktifkan Menu — ${editing.username}` : 'Aktifkan Menu'}
      description="DASHBOARD selalu tersedia. Menu ≠ HAK ≠ Limit (tiga sumbu terpisah)."
      icon={<UnorderedListOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/menu')}>
          Kembali
        </Button>
      }
    >
      <div className={styles.panel}>
        {editing ? (
          <div className={styles.userBadge}>
            {editing.fullName} (@{editing.username})
          </div>
        ) : null}
        <p className={styles.hint}>
          Centang menu yang boleh diakses user ini di sidebar. Untuk Otorisasi, centang Inbox
          dan/atau Outbox — menu Otorisasi Pending ditambahkan otomatis.
        </p>
        <div className={styles.checkboxScroll}>
          <Checkbox.Group
            style={{ display: 'flex', flexDirection: 'column', gap: 8 }}
            value={selectedMenus}
            onChange={(vals) => setSelectedMenus(vals as string[])}
            options={catalog.map((c) => ({ label: c.label, value: c.code }))}
            disabled={loading}
          />
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <Button type="primary" loading={saving} disabled={loading} onClick={() => void onSave()}>
            Simpan Menu
          </Button>
          <Button onClick={() => navigate('/setting/menu')}>Batal</Button>
        </div>
      </div>
    </SettingPageLayout>
  )
}
