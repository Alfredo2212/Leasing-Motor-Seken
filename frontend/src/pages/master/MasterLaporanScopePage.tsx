import { useEffect, useMemo, useState } from 'react'
import { App, Button, Checkbox } from 'antd'
import { ArrowLeftOutlined, FileSearchOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
import {
  getUserLaporanScope,
  replaceUserLaporanScope,
} from '../../api/masterLaporan'
import { getUser, type UserDetail } from '../../api/users'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const KODE_KONSOL = '000'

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

/** Master Laporan — centang cabang per user (pola §14 / §17). */
export function MasterLaporanScopePage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [cabangs, setCabangs] = useState<MasterCabang[]>([])
  const [selected, setSelected] = useState<string[]>([])

  const concreteKodes = useMemo(
    () => cabangs.map((c) => c.kodeCabang).sort(),
    [cabangs],
  )
  const showKonsol = concreteKodes.length > 1
  const saLocked = Boolean(editing?.sa)

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/master/laporan', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, scope, cabangList] = await Promise.all([
          getUser(userId),
          getUserLaporanScope(userId),
          listMasterCabang(),
        ])
        if (cancelled) return
        const kodes = cabangList.map((c) => c.kodeCabang).sort()
        const show000 = kodes.length > 1
        const concrete = (scope.kodeCabang ?? []).filter((k) => k !== KODE_KONSOL)
        setEditing(detail)
        setCabangs(cabangList)
        setSelected(withKonsolUi(concrete, kodes, show000))
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat scope laporan')
          navigate('/master/laporan', { replace: true })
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

  const onChange = (vals: string[]) => {
    if (saLocked) {
      // SA: 000 innate terkunci — selalu semua
      setSelected(withKonsolUi([...concreteKodes], concreteKodes, showKonsol))
      return
    }
    setSelected((prev) => {
      const set = new Set(vals)
      const hadKonsol = prev.includes(KODE_KONSOL)
      const hasKonsol = set.has(KODE_KONSOL)

      if (showKonsol && hasKonsol && !hadKonsol) {
        return withKonsolUi([...concreteKodes], concreteKodes, true)
      }
      if (showKonsol && !hasKonsol && hadKonsol) {
        return []
      }
      const concreteOnly = [...set].filter((k) => k !== KODE_KONSOL)
      return withKonsolUi(concreteOnly, concreteKodes, showKonsol)
    })
  }

  const onSave = async () => {
    if (!editing) return
    try {
      setSaving(true)
      const payload = saLocked
        ? concreteKodes
        : selected.filter((k) => k !== KODE_KONSOL)
      const result = await replaceUserLaporanScope(editing.id, payload)
      message.success(result.message)
      const concrete = (result.kodeCabang ?? []).filter((k) => k !== KODE_KONSOL)
      setSelected(withKonsolUi(concrete, concreteKodes, showKonsol))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan scope')
    } finally {
      setSaving(false)
    }
  }

  const options = useMemo(() => {
    const opts = concreteKodes.map((k) => ({
      label: k,
      value: k,
      disabled: saLocked,
    }))
    if (showKonsol) {
      return [{ label: KODE_KONSOL, value: KODE_KONSOL, disabled: saLocked }, ...opts]
    }
    return opts
  }, [concreteKodes, showKonsol, saLocked])

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Master Laporan', to: '/master/laporan' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Master Laporan — ${editing.username}` : 'Master Laporan'}
      description="Centang cabang yang boleh dilihat di laporan TERBATAS dan list ber-scope. 000 = semua cabang aktif + mode konsolidasi."
      icon={<FileSearchOutlined />}
      actions={
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/master/laporan')}>
          Kembali
        </Button>
      }
    >
      <div className={`${styles.panel}`} style={{ maxWidth: 640 }}>
        {loading ? (
          <p className={styles.hint}>Memuat…</p>
        ) : (
          <>
            {editing ? (
              <div className={styles.userBadge}>
                {editing.fullName} (@{editing.username}) — home {editing.homeBranch}
                {saLocked ? ' · Super Admin (000 terkunci)' : ''}
              </div>
            ) : null}
            <p className={styles.hint}>
              Label angka saja. Scope kosong → laporan TERBATAS kosong. Laporan Nasabah tetap BEBAS
              (tanpa filter cabang).
            </p>
            <Checkbox.Group
              style={{ display: 'flex', flexWrap: 'wrap', gap: 12 }}
              value={selected}
              options={options}
              onChange={(vals) => onChange(vals as string[])}
            />
            <div style={{ marginTop: 20 }}>
              <Button type="primary" loading={saving} onClick={() => void onSave()}>
                Simpan
              </Button>
            </div>
          </>
        )}
      </div>
    </SettingPageLayout>
  )
}
