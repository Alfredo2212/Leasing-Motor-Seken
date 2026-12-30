import { useEffect, useMemo, useState } from 'react'
import { App, Button, Checkbox, Tabs } from 'antd'
import { ArrowLeftOutlined, UnorderedListOutlined } from '@ant-design/icons'
import { useNavigate, useParams } from 'react-router-dom'
import {
  EDGE_MENU_CODES,
  EDGE_MENU_LABELS,
  isAddonMenuAvailable,
  MENU_ASSIGNMENT_GROUPS,
  MENU_ASSIGNMENT_STANDALONE,
  MENU_CATALOG,
  menuChildLabel,
  type EdgeMenuCode,
} from '../../access/menuCatalog'
import {
  fetchEdgeMenuCatalog,
  fetchMenuCatalog,
  getUser,
  replaceUserEdgeMenus,
  replaceUserMenus,
  type MenuCatalogItem,
  type UserDetail,
} from '../../api/users'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

function toggleCodes(selected: string[], codes: string[], checked: boolean): string[] {
  const next = new Set(selected)
  for (const code of codes) {
    if (checked) next.add(code)
    else next.delete(code)
  }
  return Array.from(next)
}

export function UserMenuPage() {
  const { message } = App.useApp()
  const { id } = useParams()
  const userId = Number(id)
  const navigate = useNavigate()
  const { user: me, refresh } = useAuth()
  const { edgeLicensed, activeModules } = useBranding()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [savingEdge, setSavingEdge] = useState(false)
  const [editing, setEditing] = useState<UserDetail | null>(null)
  const [catalog, setCatalog] = useState<MenuCatalogItem[]>([])
  const [edgeCatalog, setEdgeCatalog] = useState<MenuCatalogItem[]>([])
  const [selectedMenus, setSelectedMenus] = useState<string[]>([])
  const [selectedEdgeMenus, setSelectedEdgeMenus] = useState<string[]>([])

  useEffect(() => {
    if (Number.isNaN(userId)) {
      navigate('/setting/menu', { replace: true })
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [detail, cat, edgeCat] = await Promise.all([
          getUser(userId),
          fetchMenuCatalog(),
          edgeLicensed ? fetchEdgeMenuCatalog() : Promise.resolve([] as MenuCatalogItem[]),
        ])
        if (cancelled) return
        setEditing(detail)
        setSelectedMenus((detail.menus ?? []).filter((c) => c !== 'OTORISASI_PENDING'))
        setSelectedEdgeMenus(detail.edgeMenus ?? [])
        setCatalog(
          (cat.length > 0 ? cat : MENU_CATALOG.map((m) => ({ code: m.code, label: m.label }))).filter(
            (c) => c.code !== 'OTORISASI_PENDING',
          ),
        )
        setEdgeCatalog(
          edgeCat.length > 0
            ? edgeCat
            : EDGE_MENU_CODES.map((code) => ({ code, label: EDGE_MENU_LABELS[code] })),
        )
      } catch (err) {
        if (cancelled) return
        message.error(err instanceof Error ? err.message : 'Gagal memuat data menu')
        navigate('/setting/menu', { replace: true })
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [edgeLicensed, message, navigate, userId])

  const labelByCode = useMemo(() => {
    const map = new Map<string, string>()
    for (const item of catalog) map.set(item.code, item.label)
    return map
  }, [catalog])

  const catalogCodes = useMemo(
    () =>
      new Set(
        catalog.map((c) => c.code).filter((code) => isAddonMenuAvailable(code, activeModules)),
      ),
    [catalog, activeModules],
  )

  const groups = useMemo(
    () =>
      MENU_ASSIGNMENT_GROUPS.map((g) => ({
        ...g,
        childCodes: g.childCodes.filter((code) => catalogCodes.has(code)),
      })).filter((g) => g.childCodes.length > 0),
    [catalogCodes],
  )

  const standalone = useMemo(
    () => MENU_ASSIGNMENT_STANDALONE.filter((code) => catalogCodes.has(code)),
    [catalogCodes],
  )

  const selectedSet = useMemo(() => new Set(selectedMenus), [selectedMenus])
  const selectedEdgeSet = useMemo(() => new Set(selectedEdgeMenus), [selectedEdgeMenus])

  const onSaveCore = async () => {
    if (!editing) return
    try {
      setSaving(true)
      const result = await replaceUserMenus(editing.id, selectedMenus)
      message.success(result.message)
      setEditing(result.user)
      setSelectedMenus((result.user.menus ?? []).filter((c) => c !== 'OTORISASI_PENDING'))
      setSelectedEdgeMenus(result.user.edgeMenus ?? [])
      if (me?.id === editing.id) {
        await refresh()
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan menu')
    } finally {
      setSaving(false)
    }
  }

  const onSaveEdge = async () => {
    if (!editing) return
    try {
      setSavingEdge(true)
      const result = await replaceUserEdgeMenus(editing.id, selectedEdgeMenus)
      message.success(result.message)
      setEditing(result.user)
      setSelectedEdgeMenus(result.user.edgeMenus ?? [])
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Menu Edge')
    } finally {
      setSavingEdge(false)
    }
  }

  const coreTab = (
    <>
      <p className={styles.hint}>
        Centang parent (mis. Transaksi) untuk mengaktifkan semua child sekaligus. Child tetap bisa
        dipilih satu per satu. Untuk Otorisasi, centang Inbox dan/atau Outbox — menu Otorisasi
        Pending ditambahkan otomatis.
      </p>
      <div className={styles.checkboxScroll}>
        <div className={styles.menuTree} aria-busy={loading}>
          {groups.map((group) => {
            const checkedCount = group.childCodes.filter((c) => selectedSet.has(c)).length
            const allChecked = checkedCount === group.childCodes.length && group.childCodes.length > 0
            const indeterminate = checkedCount > 0 && !allChecked
            return (
              <div key={group.key} className={styles.menuGroup}>
                <Checkbox
                  disabled={loading}
                  checked={allChecked}
                  indeterminate={indeterminate}
                  onChange={(e) =>
                    setSelectedMenus((prev) => toggleCodes(prev, group.childCodes, e.target.checked))
                  }
                >
                  <span className={styles.menuParentLabel}>{group.label}</span>
                </Checkbox>
                <div className={styles.menuChildren}>
                  {group.childCodes.map((code) => (
                    <Checkbox
                      key={code}
                      disabled={loading}
                      checked={selectedSet.has(code)}
                      onChange={(e) =>
                        setSelectedMenus((prev) => toggleCodes(prev, [code], e.target.checked))
                      }
                    >
                      {menuChildLabel(labelByCode.get(code) ?? code)}
                    </Checkbox>
                  ))}
                </div>
              </div>
            )
          })}
          {standalone.length > 0 ? (
            <div className={styles.menuGroup}>
              <div className={styles.menuStandaloneLabel}>Lainnya</div>
              <div className={styles.menuStandalone}>
                {standalone.map((code) => (
                  <Checkbox
                    key={code}
                    disabled={loading}
                    checked={selectedSet.has(code)}
                    onChange={(e) =>
                      setSelectedMenus((prev) => toggleCodes(prev, [code], e.target.checked))
                    }
                  >
                    {labelByCode.get(code) ?? code}
                  </Checkbox>
                ))}
              </div>
            </div>
          ) : null}
        </div>
      </div>
      <div style={{ display: 'flex', gap: 8 }}>
        <Button type="primary" loading={saving} disabled={loading} onClick={() => void onSaveCore()}>
          Simpan Menu Core
        </Button>
        <Button onClick={() => navigate('/setting/menu')}>Batal</Button>
      </div>
    </>
  )

  const edgeTab = (
    <>
      <p className={styles.hint}>
        Grant modul aplikasi Edge (default OFF). Tanpa grant, tab terkait tidak tampil di Edge setelah
        login. Perubahan akan di-push ke Edge.
      </p>
      <div className={styles.checkboxScroll}>
        <div className={styles.menuTree} aria-busy={loading}>
          <div className={styles.menuGroup}>
            <div className={styles.menuStandalone}>
              {(edgeCatalog.length > 0
                ? edgeCatalog.map((c) => c.code)
                : EDGE_MENU_CODES
              ).map((code) => {
                const label =
                  edgeCatalog.find((c) => c.code === code)?.label ??
                  EDGE_MENU_LABELS[code as EdgeMenuCode] ??
                  code
                return (
                  <Checkbox
                    key={code}
                    disabled={loading}
                    checked={selectedEdgeSet.has(code)}
                    onChange={(e) =>
                      setSelectedEdgeMenus((prev) => toggleCodes(prev, [code], e.target.checked))
                    }
                  >
                    {label}
                  </Checkbox>
                )
              })}
            </div>
          </div>
        </div>
      </div>
      <div style={{ display: 'flex', gap: 8 }}>
        <Button
          type="primary"
          loading={savingEdge}
          disabled={loading}
          onClick={() => void onSaveEdge()}
        >
          Simpan Menu Edge
        </Button>
        <Button onClick={() => navigate('/setting/menu')}>Batal</Button>
      </div>
    </>
  )

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Aktifkan Menu', to: '/setting/menu' },
        { label: editing?.username ?? '…' },
      ]}
      title={editing ? `Aktifkan Menu — ${editing.username}` : 'Aktifkan Menu'}
      description="DASHBOARD selalu tersedia. Menu Core ≠ Menu Edge ≠ HAK ≠ Limit."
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
        {edgeLicensed ? (
          <Tabs
            items={[
              { key: 'core', label: 'Menu Core', children: coreTab },
              { key: 'edge', label: 'Menu Edge', children: edgeTab },
            ]}
          />
        ) : (
          coreTab
        )}
      </div>
    </SettingPageLayout>
  )
}
