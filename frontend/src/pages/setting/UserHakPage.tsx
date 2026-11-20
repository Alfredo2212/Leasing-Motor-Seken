import { useEffect, useState } from 'react'
import { App, Button, Checkbox } from 'antd'
import { ArrowLeftOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import {
  fetchHakCatalog,
  getUser,
  replaceUserHak,
  type MenuCatalogItem,
  type UserDetail,
} from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

const DEFAULT_HAK = [
  { code: 'DROPPING_KREDIT', label: 'Otorisasi Dropping Kredit' },
  { code: 'OTOR_TRANSAKSI', label: 'Otorisasi Transaksi' },
  { code: 'OTOR_REVERSAL', label: 'Otorisasi Reversal' },
  { code: 'OTOR_PELUNASAN_DIPERCEPAT', label: 'Otorisasi Pelunasan Dipercepat' },
  { code: 'PENGKINIAN_DATA', label: 'Pengkinian Data' },
  { code: 'OTOR_PERSEDIAAN', label: 'Otorisasi Persediaan' },
]

export function UserHakPage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [hakCatalog, setHakCatalog] = useState<MenuCatalogItem[]>(DEFAULT_HAK)
  const [selectedHak, setSelectedHak] = useState<string[]>([])

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/hak', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, hak] = await Promise.all([
          getUser(userId),
          fetchHakCatalog().catch(() => DEFAULT_HAK),
        ])
        if (cancelled) return
        setEditing(detail)
        setSelectedHak(detail.hakOtorisasi ?? [])
        setHakCatalog(hak.length > 0 ? hak : DEFAULT_HAK)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat data HAK')
          navigate('/setting/hak', { replace: true })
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
      const result = await replaceUserHak(editing.id, selectedHak)
      message.success(result.message)
      setEditing(result.user)
      setSelectedHak(result.user.hakOtorisasi ?? [])
      if (me?.id === editing.id) {
        await refresh()
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan HAK')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Hak Otorisasi', to: '/setting/hak' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Hak Otorisasi — ${editing.username}` : 'Hak Otorisasi'}
      description="Hak memutus otorisasi — terpisah dari menu Otorisasi."
      icon={<SafetyCertificateOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/hak')}>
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
        <p className={styles.hint}>Centang hak otorisasi yang dimiliki user ini.</p>
        <div className={styles.checkboxScroll}>
          <Checkbox.Group
            style={{ display: 'flex', flexDirection: 'column', gap: 8 }}
            value={selectedHak}
            onChange={(vals) => setSelectedHak(vals as string[])}
            options={hakCatalog.map((c) => ({ label: c.label, value: c.code }))}
            disabled={loading}
          />
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <Button type="primary" loading={saving} disabled={loading} onClick={() => void onSave()}>
            Simpan HAK
          </Button>
          <Button onClick={() => navigate('/setting/hak')}>Batal</Button>
        </div>
      </div>
    </SettingPageLayout>
  )
}
