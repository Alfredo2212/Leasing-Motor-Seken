import { useEffect, useMemo, useRef, useState, type KeyboardEvent, type ReactNode } from 'react'
import {
  Button,
  Checkbox,
  Dropdown,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Switch,
  Tag,
  Tooltip,
  Typography,
  App,
} from 'antd'
import type { MenuProps } from 'antd'
import {
  CaretDownOutlined,
  CaretRightOutlined,
  DownloadOutlined,
  FileOutlined,
  FolderOutlined,
  PlusOutlined,
  BulbOutlined,
  SearchOutlined,
  DeleteOutlined,
  SaveOutlined,
} from '@ant-design/icons'
import {
  createCoa,
  deleteCoa,
  getCoaWarna,
  listCoaTree,
  suggestChildKode,
  updateCoa,
  coaRootKodeFromAccount,
  coaWarnaKey,
  type CoaNode,
} from '../api/coa'
import { listMasterCabang, type MasterCabang } from '../api/masterCabang'
import { exportCoaExcel, exportCoaPdf } from '../utils/coaExport'
import styles from './CoaPage.module.css'

function canBeRakLeaf(n: CoaNode | null | undefined): boolean {
  if (!n || n.level !== 5 || !n.kode) return false
  const sisi = n.kode.charAt(0)
  return sisi === '1' || sisi === '2'
}

const { Text } = Typography

type TipeFilter = 'all' | 'header' | 'detail'
type StatusFilter = 'all' | 'aktif' | 'nonaktif'
type LevelFilter = 'all' | 1 | 2 | 3 | 4 | 5

function tipeLabel(level: number) {
  return level >= 5 ? 'Akun Detail' : 'Akun Header'
}

function parentLabel(nodes: CoaNode[], selected: CoaNode): string {
  if (selected.parentId == null) return '— (root)'
  const parent = nodes.find((n) => n.id === selected.parentId)
  return parent ? `${parent.kode} — ${parent.nama}` : '—'
}

function buildPath(nodes: CoaNode[], selected: CoaNode): string {
  const byId = new Map(nodes.map((n) => [n.id, n]))
  const parts: string[] = []
  let cur: CoaNode | undefined = selected
  while (cur) {
    parts.unshift(cur.kode)
    cur = cur.parentId != null ? byId.get(cur.parentId) : undefined
  }
  return parts.join(' → ')
}

function matchesFilters(
  n: CoaNode,
  q: string,
  level: LevelFilter,
  tipe: TipeFilter,
  status: StatusFilter,
): boolean {
  if (level !== 'all' && n.level !== level) return false
  if (tipe === 'header' && n.level >= 5) return false
  if (tipe === 'detail' && n.level < 5) return false
  if (status === 'aktif' && !n.aktif) return false
  if (status === 'nonaktif' && n.aktif) return false
  if (q) {
    const hay = `${n.kode} ${n.nama} ${n.keterangan ?? ''}`.toLowerCase()
    if (!hay.includes(q)) return false
  }
  return true
}

/** Keep ancestors visible when a descendant matches search/filter. */
function visibleIdSet(
  nodes: CoaNode[],
  q: string,
  level: LevelFilter,
  tipe: TipeFilter,
  status: StatusFilter,
): Set<number> {
  const byId = new Map(nodes.map((n) => [n.id, n]))
  const matched = nodes.filter((n) => matchesFilters(n, q, level, tipe, status))
  const visible = new Set<number>()
  for (const n of matched) {
    let cur: CoaNode | undefined = n
    while (cur) {
      visible.add(cur.id)
      cur = cur.parentId != null ? byId.get(cur.parentId) : undefined
    }
  }
  return visible
}

type FlatRow = { node: CoaNode; depth: number; hasChildren: boolean }

function flattenVisible(
  nodes: CoaNode[],
  visible: Set<number>,
  expanded: Set<number>,
): FlatRow[] {
  const byParent = new Map<number | null, CoaNode[]>()
  for (const n of nodes) {
    const key = n.parentId
    if (!byParent.has(key)) byParent.set(key, [])
    byParent.get(key)!.push(n)
  }
  for (const list of byParent.values()) {
    list.sort((a, b) => a.kode.localeCompare(b.kode))
  }

  const out: FlatRow[] = []
  const walk = (parentId: number | null, depth: number) => {
    for (const n of byParent.get(parentId) ?? []) {
      if (!visible.has(n.id)) continue
      const children = (byParent.get(n.id) ?? []).filter((c) => visible.has(c.id))
      out.push({ node: n, depth, hasChildren: children.length > 0 })
      if (children.length > 0 && expanded.has(n.id)) {
        walk(n.id, depth + 1)
      }
    }
  }
  walk(null, 0)
  return out
}

export function CoaPage() {
  const { message, modal } = App.useApp()
  const [nodes, setNodes] = useState<CoaNode[]>([])
  const [loading, setLoading] = useState(false)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [saving, setSaving] = useState(false)
  const [query, setQuery] = useState('')
  const [levelFilter, setLevelFilter] = useState<LevelFilter>('all')
  const [tipeFilter, setTipeFilter] = useState<TipeFilter>('all')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('all')
  const [expanded, setExpanded] = useState<Set<number>>(new Set())
  const [form] = Form.useForm()
  const treeWrapRef = useRef<HTMLDivElement>(null)
  const [addChildOpen, setAddChildOpen] = useState(false)
  const [addChildParentId, setAddChildParentId] = useState<number | null>(null)
  const [addChildParentLabel, setAddChildParentLabel] = useState('')
  const [addChildSuggestedKode, setAddChildSuggestedKode] = useState('')
  const [addChildNama, setAddChildNama] = useState('')
  const [warnaMap, setWarnaMap] = useState<Map<string, string>>(new Map())
  const [cabangList, setCabangList] = useState<MasterCabang[]>([])

  const selected = useMemo(
    () => nodes.find((n) => n.id === selectedId) ?? null,
    [nodes, selectedId],
  )

  const cabangOptions = useMemo(
    () =>
      cabangList
        .filter((c) => c.aktif)
        .map((c) => ({
          value: c.kodeCabang,
          label: c.nama ? `${c.kodeCabang} — ${c.nama}` : c.kodeCabang,
        })),
    [cabangList],
  )

  const colorForNode = (node: CoaNode): string | undefined => {
    const root = coaRootKodeFromAccount(node.kode)
    return warnaMap.get(coaWarnaKey(root, node.level))
  }

  const load = async (keepSelection = true) => {
    setLoading(true)
    try {
      const [data, warna, cabang] = await Promise.all([
        listCoaTree(),
        getCoaWarna(),
        listMasterCabang().catch(() => [] as MasterCabang[]),
      ])
      setNodes(data)
      setCabangList(cabang)
      setWarnaMap(
        new Map(
          (warna.items ?? []).map((item) => [
            coaWarnaKey(item.rootKode, item.level),
            item.colorHex.toUpperCase(),
          ]),
        ),
      )
      setExpanded((prev) => {
        if (prev.size > 0) return prev
        return new Set(data.filter((n) => n.level <= 2).map((n) => n.id))
      })
      if (!keepSelection || (selectedId != null && !data.some((n) => n.id === selectedId))) {
        setSelectedId(null)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat COA')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(false)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (!selected) {
      form.resetFields()
      return
    }
    form.setFieldsValue({
      kode: selected.kode,
      nama: selected.nama,
      tipe: tipeLabel(selected.level),
      parent: parentLabel(nodes, selected),
      mataUang: 'IDR - Rupiah',
      level: selected.level,
      keterangan: selected.keterangan ?? '',
      amortisasi: selected.amortisasi,
      coaLabaRugi: selected.coaLabaRugi,
      coaLabaRugiTahunLalu: selected.coaLabaRugiTahunLalu,
      transaksiSaldoNol: selected.transaksiSaldoNol,
      rak: selected.rak,
      rakKodeCabang: selected.rakKodeCabang ?? undefined,
      khasanah: selected.khasanah,
      aktif: selected.aktif,
    })
  }, [selected, form, nodes])

  const q = query.trim().toLowerCase()
  const visible = useMemo(
    () => visibleIdSet(nodes, q, levelFilter, tipeFilter, statusFilter),
    [nodes, q, levelFilter, tipeFilter, statusFilter],
  )
  const rows = useMemo(
    () => flattenVisible(nodes, visible, expanded),
    [nodes, visible, expanded],
  )

  const expandableIds = useMemo(() => {
    const byParent = new Map<number | null, CoaNode[]>()
    for (const n of nodes) {
      if (!byParent.has(n.parentId)) byParent.set(n.parentId, [])
      byParent.get(n.parentId)!.push(n)
    }
    return new Set(
      nodes.filter((n) => (byParent.get(n.id) ?? []).some((c) => visible.has(c.id))).map((n) => n.id),
    )
  }, [nodes, visible])

  const toggleExpand = (id: number) => {
    setExpanded((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  const expandAll = () => setExpanded(new Set(expandableIds))
  const collapseAll = () => setExpanded(new Set())

  const onSave = async () => {
    if (!selected) return
    try {
      const values = await form.validateFields()
      setSaving(true)
      const res = await updateCoa(selected.id, {
        nama: values.nama,
        keterangan: values.keterangan || null,
        amortisasi:
          selected.rootLocked || selected.level === 5 ? undefined : Boolean(values.amortisasi),
        coaLabaRugi:
          selected.level === 5 ? Boolean(values.coaLabaRugi) : undefined,
        coaLabaRugiTahunLalu:
          selected.level === 5 ? Boolean(values.coaLabaRugiTahunLalu) : undefined,
        transaksiSaldoNol:
          selected.level === 5 ? Boolean(values.transaksiSaldoNol) : undefined,
        rak: canBeRakLeaf(selected) ? Boolean(values.rak) : undefined,
        rakKodeCabang: canBeRakLeaf(selected)
          ? values.rak
            ? (values.rakKodeCabang as string | undefined) ?? null
            : null
          : undefined,
        khasanah: selected.level === 5 ? Boolean(values.khasanah) : undefined,
        aktif: selected.rootLocked ? true : Boolean(values.aktif),
      })
      message.success(res.message)
      await load(true)
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan COA')
    } finally {
      setSaving(false)
    }
  }

  const closeAddChildModal = () => {
    setAddChildOpen(false)
    setAddChildParentId(null)
    setAddChildParentLabel('')
    setAddChildSuggestedKode('')
    setAddChildNama('')
  }

  const onAddChild = async () => {
    if (!selected) {
      message.warning('Pilih akun induk terlebih dahulu.')
      return
    }
    if (selected.level >= 5) {
      message.warning('Leaf (level 5) tidak dapat memiliki anak.')
      return
    }
    if (!selected.aktif) {
      message.warning('Tidak dapat menambah anak di bawah COA yang nonaktif.')
      return
    }
    try {
      setSaving(true)
      const suggest = await suggestChildKode(selected.id)
      setAddChildParentId(selected.id)
      setAddChildParentLabel(`${selected.kode} — ${selected.nama}`)
      setAddChildSuggestedKode(suggest.suggestedKode)
      setAddChildNama('')
      setAddChildOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menambah COA')
    } finally {
      setSaving(false)
    }
  }

  const submitAddChild = async () => {
    const nama = addChildNama.trim()
    if (!nama) {
      message.warning('Nama akun wajib diisi.')
      return Promise.reject()
    }
    if (addChildParentId == null || !addChildSuggestedKode) {
      message.error('Data induk tidak valid. Tutup modal dan coba lagi.')
      return Promise.reject()
    }
    try {
      setSaving(true)
      const res = await createCoa({
        parentId: addChildParentId,
        kode: addChildSuggestedKode,
        nama,
        keterangan: null,
        amortisasi: false,
      })
      message.success(res.message)
      setExpanded((prev) => new Set(prev).add(addChildParentId))
      closeAddChildModal()
      await load(true)
      setSelectedId(res.coa.id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menambah COA')
      return Promise.reject(err)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = () => {
    if (!selected) return
    if (selected.rootLocked) {
      message.error('Root COA terkunci dan tidak dapat dihapus.')
      return
    }
    if (selected.usedFlag) {
      message.error('COA sudah pernah dipakai, tidak dapat dihapus')
      return
    }
    const targetId = selected.id
    const targetLabel = `${selected.kode} — ${selected.nama}`
    modal.confirm({
      title: 'Hapus COA?',
      content: `Hapus COA ${targetLabel}? Tindakan ini tidak dapat dibatalkan.`,
      okText: 'Hapus',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          setSaving(true)
          const res = await deleteCoa(targetId)
          message.success(res.message)
          setSelectedId(null)
          await load(false)
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menghapus COA')
          throw err
        } finally {
          setSaving(false)
        }
      },
    })
  }

  const onTreeKeyDown = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key !== 'Enter' || e.nativeEvent.isComposing) return
    const target = e.target as HTMLElement
    if (target.closest('button, input, textarea, select, a')) return
    e.preventDefault()
    void onAddChild()
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'xlsx',
      label: 'Export Excel (.xlsx)',
      onClick: () => {
        void (async () => {
          try {
            await exportCoaExcel(nodes)
            message.success('Export Excel berhasil.')
          } catch {
            message.error('Gagal export Excel.')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF (.pdf)',
      onClick: () => {
        void (async () => {
          try {
            await exportCoaPdf(nodes)
            message.success('Export PDF berhasil.')
          } catch {
            message.error('Gagal export PDF.')
          }
        })()
      },
    },
  ]

  const badges: ReactNode[] = []
  if (selected?.rootLocked) badges.push(<Tag key="lock">Terkunci</Tag>)
  if (selected) {
    badges.push(
      <Tag key="tipe" color={selected.level >= 5 ? 'default' : 'blue'}>
        {tipeLabel(selected.level)}
      </Tag>,
    )
  }
  if (selected?.usedFlag) badges.push(<Tag key="used" color="orange">Terpakai</Tag>)
  if (selected?.amortisasi) badges.push(<Tag key="amor" color="purple">Amortisasi</Tag>)
  if (selected?.coaLabaRugi) {
    badges.push(<Tag key="laba" color="green">Laba / Rugi Tahun Berjalan</Tag>)
  }
  if (selected?.coaLabaRugiTahunLalu) {
    badges.push(<Tag key="laba-lalu" color="cyan">Laba / Rugi Tahun Lalu</Tag>)
  }
  if (selected?.transaksiSaldoNol) {
    badges.push(<Tag key="saldo-nol" color="gold">Allow Negative Saldo</Tag>)
  }
  if (selected?.rak) {
    badges.push(
      <Tag key="rak" color="geekblue">
        RAK{selected.rakKodeCabang ? ` ${selected.rakKodeCabang}` : ''}
      </Tag>,
    )
  }
  if (selected?.khasanah) {
    badges.push(
      <Tag key="khasanah" color="magenta">
        Khasanah
      </Tag>,
    )
  }

  const labaRugiBerjalanTakenByOther = nodes.some(
    (n) => n.coaLabaRugi && n.id !== selected?.id,
  )
  const labaRugiTahunLaluTakenByOther = nodes.some(
    (n) => n.coaLabaRugiTahunLalu && n.id !== selected?.id,
  )
  const showLabaRugiBerjalanCheckbox =
    selected != null &&
    selected.level === 5 &&
    (selected.coaLabaRugi || !labaRugiBerjalanTakenByOther)
  const showLabaRugiTahunLaluCheckbox =
    selected != null &&
    selected.level === 5 &&
    (selected.coaLabaRugiTahunLalu || !labaRugiTahunLaluTakenByOther)
  const khasanahTakenByOther = nodes.some((n) => n.khasanah && n.id !== selected?.id)
  const khasanahSingletonLocked = nodes.some((n) => n.khasanah && n.khasanahLocked)
  const showKhasanahCheckbox =
    selected != null &&
    selected.level === 5 &&
    (selected.khasanah || !khasanahTakenByOther)

  return (
    <div className={styles.page}>
      <div className={styles.headerRow} style={{ justifyContent: 'flex-end' }}>
        <div className={styles.headerActions}>
          <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
            <Button icon={<DownloadOutlined />}>Export COA</Button>
          </Dropdown>
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => void onAddChild()}
            loading={saving}
            disabled={!selected || selected.level >= 5 || !selected.aktif}
          >
            Tambah Akun
          </Button>
        </div>
      </div>

      <div className={styles.workspace}>
        <section className={styles.listCard}>
          <div className={styles.listToolbar}>
            <Input
              className={styles.searchGrow}
              allowClear
              prefix={<SearchOutlined style={{ color: '#94a3b8' }} />}
              placeholder="Cari kode akun, nama akun, atau kata kunci..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            <Select
              value={levelFilter}
              style={{ width: 130 }}
              onChange={(v: LevelFilter) => setLevelFilter(v)}
              options={[
                { value: 'all', label: 'Semua Level' },
                { value: 1, label: 'Level 1' },
                { value: 2, label: 'Level 2' },
                { value: 3, label: 'Level 3' },
                { value: 4, label: 'Level 4' },
                { value: 5, label: 'Level 5' },
              ]}
            />
            <Select
              value={tipeFilter}
              style={{ width: 140 }}
              onChange={(v: TipeFilter) => setTipeFilter(v)}
              options={[
                { value: 'all', label: 'Semua Tipe' },
                { value: 'header', label: 'Akun Header' },
                { value: 'detail', label: 'Akun Detail' },
              ]}
            />
            <Select
              value={statusFilter}
              style={{ width: 140 }}
              onChange={(v: StatusFilter) => setStatusFilter(v)}
              options={[
                { value: 'all', label: 'Semua Status' },
                { value: 'aktif', label: 'Aktif' },
                { value: 'nonaktif', label: 'Nonaktif' },
              ]}
            />
            <Space.Compact>
              <Button onClick={expandAll}>Expand Semua</Button>
              <Button onClick={collapseAll}>Collapse</Button>
            </Space.Compact>
          </div>

          <div
            ref={treeWrapRef}
            className={styles.tableWrap}
            tabIndex={0}
            onKeyDown={onTreeKeyDown}
          >
            <table className={styles.treeTable}>
              <thead>
                <tr>
                  <th style={{ width: '42%' }}>Kode / Nama Akun</th>
                  <th>Tipe</th>
                  <th style={{ width: 70 }}>Level</th>
                  <th style={{ width: 110 }}>Status</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(({ node, depth, hasChildren }) => {
                  const selectedRow = node.id === selectedId
                  const accent = colorForNode(node)
                  return (
                    <tr
                      key={node.id}
                      className={[
                        styles.row,
                        selectedRow ? styles.rowSelected : '',
                        !node.aktif ? styles.rowInactive : '',
                      ]
                        .filter(Boolean)
                        .join(' ')}
                      style={accent ? { borderLeftColor: accent } : undefined}
                      onClick={() => {
                        setSelectedId(node.id)
                        treeWrapRef.current?.focus()
                      }}
                    >
                      <td>
                        <div className={styles.kodeCell} style={{ paddingLeft: depth * 18 }}>
                          {hasChildren ? (
                            <button
                              type="button"
                              className={styles.expandBtn}
                              onClick={(e) => {
                                e.stopPropagation()
                                toggleExpand(node.id)
                              }}
                              aria-label={expanded.has(node.id) ? 'Ciutkan' : 'Bentangkan'}
                            >
                              {expanded.has(node.id) ? <CaretDownOutlined /> : <CaretRightOutlined />}
                            </button>
                          ) : (
                            <span className={styles.expandSpacer} />
                          )}
                          {node.level >= 5 ? (
                            <FileOutlined
                              className={`${styles.nodeIcon} ${styles.nodeIconLeaf}`}
                              style={accent ? { color: accent } : undefined}
                            />
                          ) : (
                            <FolderOutlined
                              className={styles.nodeIcon}
                              style={accent ? { color: accent } : undefined}
                            />
                          )}
                          <span
                            className={`${styles.namaText} ${node.level < 5 ? styles.namaHeader : ''}`}
                            style={accent ? { color: accent } : undefined}
                          >
                            {node.kode} {node.nama}
                          </span>
                        </div>
                      </td>
                      <td>
                        <Tag color={node.level >= 5 ? 'default' : 'blue'}>{tipeLabel(node.level)}</Tag>
                      </td>
                      <td>{node.level}</td>
                      <td>
                        <span
                          className={`${styles.statusDot} ${node.aktif ? styles.statusAktif : styles.statusNonaktif}`}
                        />
                        {node.aktif ? 'Aktif' : 'Nonaktif'}
                      </td>
                    </tr>
                  )
                })}
                {!loading && rows.length === 0 ? (
                  <tr>
                    <td colSpan={4} style={{ padding: 24, textAlign: 'center', color: '#64748b' }}>
                      Tidak ada akun yang cocok dengan filter.
                    </td>
                  </tr>
                ) : null}
                {loading ? (
                  <tr>
                    <td colSpan={4} style={{ padding: 24, textAlign: 'center', color: '#64748b' }}>
                      Memuat…
                    </td>
                  </tr>
                ) : null}
              </tbody>
            </table>
          </div>

          <div className={styles.tips}>
            <BulbOutlined className={styles.tipsIcon} />
            <span>
              Root (level 1) terkunci. Buat akun berurutan hingga leaf level 5. Nonaktif hanya untuk
              akun yang belum terpakai; akun nonaktif tidak bisa dipilih di mapping.
            </span>
          </div>
        </section>

        <aside className={styles.detailCard}>
          <div className={styles.detailHeader}>
            <h2 className={styles.detailTitle}>Detail Akun</h2>
            <p className={styles.detailSub}>
              {selected ? `Path: ${buildPath(nodes, selected)}` : 'Pilih akun di daftar untuk melihat detail'}
            </p>
          </div>

          {!selected ? (
            <div className={styles.detailEmpty}>Belum ada akun dipilih.</div>
          ) : (
            <>
              <div className={styles.detailBody}>
                <div className={styles.badgeRow}>{badges}</div>
                <Form form={form} layout="vertical" size="middle">
                  <Form.Item label="Kode Akun" name="kode">
                    <Input disabled />
                  </Form.Item>
                  <Form.Item
                    label="Nama Akun"
                    name="nama"
                    rules={[{ required: true, message: 'Nama wajib diisi' }]}
                  >
                    <Input disabled={selected.rootLocked} maxLength={128} />
                  </Form.Item>
                  <Form.Item label="Tipe Akun" name="tipe">
                    <Input disabled />
                  </Form.Item>
                  <Form.Item label="Parent Akun" name="parent">
                    <Input disabled />
                  </Form.Item>
                  <Form.Item label="Mata Uang" name="mataUang">
                    <Input disabled />
                  </Form.Item>
                  <Form.Item label="Level" name="level">
                    <Input disabled />
                  </Form.Item>
                  <Form.Item label="Status" name="aktif" valuePropName="checked">
                    <Switch
                      checkedChildren="Aktif"
                      unCheckedChildren="Nonaktif"
                      disabled={selected.rootLocked || selected.usedFlag}
                    />
                  </Form.Item>
                  {selected.rootLocked ? (
                    <p className={styles.fieldHint}>Root selalu aktif.</p>
                  ) : selected.usedFlag ? (
                    <p className={styles.fieldHint}>
                      Akun terpakai tidak dapat dinonaktifkan.
                    </p>
                  ) : null}
                  <Form.Item label="Keterangan" name="keterangan">
                    <Input.TextArea rows={2} maxLength={255} />
                  </Form.Item>
                  {selected.level >= 2 && selected.level <= 4 ? (
                    <Form.Item name="amortisasi" valuePropName="checked">
                      <Checkbox>Amortisasi (mewarisi ke semua anak)</Checkbox>
                    </Form.Item>
                  ) : null}
                  {selected.level === 5 && selected.amortisasi ? (
                    <Text type="secondary" style={{ display: 'block', marginBottom: 12 }}>
                      Leaf ini mewarisi flag Amortisasi dari induk.
                    </Text>
                  ) : null}
                  {showLabaRugiBerjalanCheckbox ? (
                    <Form.Item
                      noStyle
                      shouldUpdate={(prev, next) => prev.khasanah !== next.khasanah}
                    >
                      {() => (
                        <Form.Item name="coaLabaRugi" valuePropName="checked">
                          <Checkbox
                            disabled={Boolean(form.getFieldValue('khasanah'))}
                            onChange={(e) => {
                              if (e.target.checked) {
                                form.setFieldValue('coaLabaRugiTahunLalu', false)
                              }
                            }}
                          >
                            Laba / Rugi Tahun Berjalan
                          </Checkbox>
                        </Form.Item>
                      )}
                    </Form.Item>
                  ) : null}
                  {showLabaRugiTahunLaluCheckbox ? (
                    <Form.Item
                      noStyle
                      shouldUpdate={(prev, next) => prev.khasanah !== next.khasanah}
                    >
                      {() => (
                        <Form.Item name="coaLabaRugiTahunLalu" valuePropName="checked">
                          <Checkbox
                            disabled={Boolean(form.getFieldValue('khasanah'))}
                            onChange={(e) => {
                              if (e.target.checked) {
                                form.setFieldValue('coaLabaRugi', false)
                              }
                            }}
                          >
                            Laba / Rugi Tahun Lalu
                          </Checkbox>
                        </Form.Item>
                      )}
                    </Form.Item>
                  ) : null}
                  {selected.level === 5 ? (
                    <Form.Item
                      name="transaksiSaldoNol"
                      valuePropName="checked"
                      extra="Jika dicentang, transaksi pada akun ini tetap bisa diposting menjadi jurnal meski saldo 0 atau tidak cukup."
                    >
                      <Checkbox>Allow Negative Saldo</Checkbox>
                    </Form.Item>
                  ) : null}
                  {canBeRakLeaf(selected) ? (
                    <>
                      <Form.Item
                        noStyle
                        shouldUpdate={(prev, next) => prev.khasanah !== next.khasanah}
                      >
                        {() => (
                          <Form.Item name="rak" valuePropName="checked">
                            <Checkbox
                              disabled={Boolean(form.getFieldValue('khasanah'))}
                              onChange={(e) => {
                                if (!e.target.checked) {
                                  form.setFieldValue('rakKodeCabang', undefined)
                                }
                              }}
                            >
                              RAK (Rekening Antar Kantor)
                            </Checkbox>
                          </Form.Item>
                        )}
                      </Form.Item>
                      <Form.Item
                        noStyle
                        shouldUpdate={(prev, next) => prev.rak !== next.rak}
                      >
                        {() =>
                          form.getFieldValue('rak') ? (
                            <Form.Item
                              label="Unit RAK"
                              name="rakKodeCabang"
                              rules={[
                                {
                                  required: true,
                                  message: 'Pilih unit Pusat/Cabang untuk RAK',
                                },
                              ]}
                            >
                              <Select
                                allowClear
                                placeholder="Pilih unit aktif"
                                options={cabangOptions}
                                showSearch
                                optionFilterProp="label"
                              />
                            </Form.Item>
                          ) : null
                        }
                      </Form.Item>
                    </>
                  ) : null}
                  {showKhasanahCheckbox ? (
                    <Form.Item
                      noStyle
                      shouldUpdate={(prev, next) =>
                        prev.rak !== next.rak ||
                        prev.coaLabaRugi !== next.coaLabaRugi ||
                        prev.coaLabaRugiTahunLalu !== next.coaLabaRugiTahunLalu ||
                        prev.khasanah !== next.khasanah
                      }
                    >
                      {() => {
                        const rakOn = Boolean(form.getFieldValue('rak'))
                        const labaOn =
                          Boolean(form.getFieldValue('coaLabaRugi')) ||
                          Boolean(form.getFieldValue('coaLabaRugiTahunLalu'))
                        const khasanahChecked = Boolean(form.getFieldValue('khasanah'))
                        const locked = Boolean(selected.khasanahLocked) || khasanahSingletonLocked
                        const meceBlocked = rakOn || labaOn
                        const disabled = locked || (!khasanahChecked && meceBlocked)
                        let extra: string | undefined
                        if (locked) {
                          extra =
                            'Centang Khasanah terkunci karena akun sudah pernah dijurnal.'
                        } else if (rakOn) {
                          extra = 'Akun RAK tidak dapat dicentang Khasanah.'
                        } else if (labaOn) {
                          extra =
                            'Akun Laba / Rugi tidak dapat dicentang Khasanah.'
                        } else {
                          extra =
                            'Hanya satu leaf Khasanah untuk semua cabang. Dipakai transaksi Kas Kasanah.'
                        }
                        return (
                          <Form.Item
                            name="khasanah"
                            valuePropName="checked"
                            extra={extra}
                          >
                            <Checkbox disabled={disabled}>Khasanah</Checkbox>
                          </Form.Item>
                        )
                      }}
                    </Form.Item>
                  ) : selected.level === 5 && khasanahTakenByOther ? (
                    <p className={styles.fieldHint}>
                      {khasanahSingletonLocked
                        ? 'Centang Khasanah terkunci karena akun sudah pernah dijurnal.'
                        : 'Sudah ada leaf Khasanah. Hapus centang di akun yang ada terlebih dahulu.'}
                    </p>
                  ) : null}
                </Form>
              </div>
              <div className={styles.detailFooter}>
                <div className={styles.detailFooterLeft}>
                  <Tooltip
                    title={
                      selected.rootLocked
                        ? 'Root terkunci'
                        : selected.usedFlag
                          ? 'Sudah terpakai'
                          : undefined
                    }
                  >
                    <Button
                      danger
                      icon={<DeleteOutlined />}
                      onClick={() => onDelete()}
                      disabled={selected.rootLocked || selected.usedFlag}
                      loading={saving}
                    >
                      Hapus
                    </Button>
                  </Tooltip>
                </div>
                <Button
                  onClick={() => {
                    form.setFieldsValue({
                      nama: selected.nama,
                      keterangan: selected.keterangan ?? '',
                      amortisasi: selected.amortisasi,
                      coaLabaRugi: selected.coaLabaRugi,
                      coaLabaRugiTahunLalu: selected.coaLabaRugiTahunLalu,
                      transaksiSaldoNol: selected.transaksiSaldoNol,
                      rak: selected.rak,
                      rakKodeCabang: selected.rakKodeCabang ?? undefined,
                      khasanah: selected.khasanah,
                      aktif: selected.aktif,
                    })
                  }}
                >
                  Batal
                </Button>
                <Button
                  type="primary"
                  icon={<SaveOutlined />}
                  onClick={() => void onSave()}
                  loading={saving}
                >
                  Simpan
                </Button>
              </div>
            </>
          )}
        </aside>
      </div>

      <Modal
        title="Tambah Akun Anak"
        open={addChildOpen}
        onOk={() => submitAddChild()}
        onCancel={closeAddChildModal}
        okText="Tambah"
        cancelText="Batal"
        confirmLoading={saving}
        destroyOnClose
        afterOpenChange={(open) => {
          if (!open) closeAddChildModal()
        }}
      >
        <div style={{ marginBottom: 12 }}>
          <Text type="secondary">Induk</Text>
          <div>{addChildParentLabel || '—'}</div>
        </div>
        <div style={{ marginBottom: 12 }}>
          <Text type="secondary">Kode usulan</Text>
          <div>
            <Text strong>{addChildSuggestedKode || '—'}</Text>
          </div>
        </div>
        <div>
          <Text type="secondary">Nama akun</Text>
          <Input
            autoFocus
            style={{ marginTop: 4 }}
            placeholder="Masukkan nama akun anak"
            value={addChildNama}
            onChange={(e) => setAddChildNama(e.target.value)}
            onPressEnter={() => {
              void submitAddChild().catch(() => undefined)
            }}
            maxLength={128}
          />
        </div>
      </Modal>
    </div>
  )
}
