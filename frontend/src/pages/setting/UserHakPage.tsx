import { useEffect, useMemo, useState } from 'react'
import { App, Button, Checkbox } from 'antd'
import { ArrowLeftOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
import {
  fetchHakCatalog,
  getUser,
  replaceUserHak,
  type HakByJenis,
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

const KODE_KONSOL = '000'

function emptyHakByJenis(catalog: MenuCatalogItem[]): HakByJenis {
  const out: HakByJenis = {}
  for (const c of catalog) {
    out[c.code] = []
  }
  return out
}

/** Turunkan state UI 000: semua 00X tercentang → 000 ikut. */
function withKonsolUi(selected: string[], concrete: string[], showKonsol: boolean): string[] {
  if (!showKonsol) return [...selected].sort()
  const set = new Set(selected.filter((k) => k !== KODE_KONSOL))
  const allOn = concrete.length > 0 && concrete.every((k) => set.has(k))
  if (allOn) set.add(KODE_KONSOL)
  else set.delete(KODE_KONSOL)
  const ordered = showKonsol ? [KODE_KONSOL, ...concrete] : concrete
  return ordered.filter((k) => set.has(k))
}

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
  const [cabangs, setCabangs] = useState<MasterCabang[]>([])
  const [hakByJenis, setHakByJenis] = useState<HakByJenis>({})

  const concreteKodes = useMemo(
    () => cabangs.map((c) => c.kodeCabang).sort(),
    [cabangs],
  )
  const showKonsol = concreteKodes.length > 1
  const cabangOptions = useMemo(() => {
    const opts = concreteKodes.map((k) => ({ label: k, value: k }))
    if (showKonsol) return [{ label: KODE_KONSOL, value: KODE_KONSOL }, ...opts]
    return opts
  }, [concreteKodes, showKonsol])

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/hak', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, hak, cabangList] = await Promise.all([
          getUser(userId),
          fetchHakCatalog().catch(() => DEFAULT_HAK),
          listMasterCabang(),
        ])
        if (cancelled) return
        const catalog = hak.length > 0 ? hak : DEFAULT_HAK
        const kodes = cabangList.map((c) => c.kodeCabang).sort()
        const show000 = kodes.length > 1
        const base = emptyHakByJenis(catalog)
        const fromApi = detail.hakOtorisasiByCabang ?? {}
        for (const item of catalog) {
          const concrete = (fromApi[item.code] ?? []).filter((k) => k !== KODE_KONSOL)
          base[item.code] = withKonsolUi(concrete, kodes, show000)
        }
        setEditing(detail)
        setHakCatalog(catalog)
        setCabangs(cabangList)
        setHakByJenis(base)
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
  }, [navigate, userId, message])

  const onChangeJenis = (jenis: string, vals: string[]) => {
    setHakByJenis((prev) => {
      const next = { ...prev }
      const set = new Set(vals)
      const hadKonsol = (prev[jenis] ?? []).includes(KODE_KONSOL)
      const hasKonsol = set.has(KODE_KONSOL)

      if (showKonsol && hasKonsol && !hadKonsol) {
        // Centang 000 → semua 00X
        next[jenis] = withKonsolUi([...concreteKodes], concreteKodes, true)
        return next
      }
      if (showKonsol && !hasKonsol && hadKonsol) {
        // Uncentang 000 → kosongkan semua
        next[jenis] = []
        return next
      }
      // Uncentang satu 00X saat 000 aktif → 000 ikut off; 00X lain tetap
      const concreteOnly = [...set].filter((k) => k !== KODE_KONSOL)
      next[jenis] = withKonsolUi(concreteOnly, concreteKodes, showKonsol)
      return next
    })
  }

  const onSave = async () => {
    if (!editing) return
    try {
      setSaving(true)
      const payload: HakByJenis = {}
      for (const item of hakCatalog) {
        const selected = hakByJenis[item.code] ?? []
        payload[item.code] = selected.filter((k) => k !== KODE_KONSOL)
      }
      const result = await replaceUserHak(editing.id, payload)
      message.success(result.message)
      setEditing(result.user)
      const fromApi = result.user.hakOtorisasiByCabang ?? {}
      const next = emptyHakByJenis(hakCatalog)
      for (const item of hakCatalog) {
        next[item.code] = withKonsolUi(fromApi[item.code] ?? [], concreteKodes, showKonsol)
      }
      setHakByJenis(next)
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
      description="Hak memutus otorisasi per cabang. 000 = isi cepat ke semua cabang (bukan jalur cek runtime)."
      icon={<SafetyCertificateOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/setting/hak')}>
          Kembali
        </Button>
      }
    >
      <div className={`${styles.panel}`} style={{ maxWidth: 720 }}>
        {editing ? (
          <div className={styles.userBadge}>
            {editing.fullName} (@{editing.username}) — home {editing.homeBranch}
          </div>
        ) : null}
        <p className={styles.hint}>
          Centang cabang (angka saja). Runtime cek memakai home pengaju, bukan 000.
        </p>
        <div className={styles.checkboxScroll} style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {hakCatalog.map((item) => (
            <div key={item.code}>
              <div style={{ fontWeight: 600, marginBottom: 8 }}>{item.label}</div>
              <Checkbox.Group
                style={{ display: 'flex', flexWrap: 'wrap', gap: 12 }}
                value={hakByJenis[item.code] ?? []}
                onChange={(vals) => onChangeJenis(item.code, vals as string[])}
                options={cabangOptions}
                disabled={loading}
              />
            </div>
          ))}
        </div>
        <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
          <Button type="primary" loading={saving} disabled={loading} onClick={() => void onSave()}>
            Simpan HAK
          </Button>
          <Button onClick={() => navigate('/setting/hak')}>Batal</Button>
        </div>
      </div>
    </SettingPageLayout>
  )
}
