import { useEffect, useState } from 'react'
import { Alert, Button, Form, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import {
  getMasterTellerMapping,
  listCoaLeaves,
  listCoaParentsL4,
  listMasterTellerUsers,
  updateMasterTellerMapping,
  type CoaNode,
  type MasterTellerMapping,
  type MasterTellerMappingItem,
  type MasterTellerUserOption,
} from '../api/coa'

const { Paragraph, Text } = Typography

type RowForm = {
  mappingCode: string
  coaDebitId?: number | null
  coaCreditId?: number | null
}

type TellerTab = 'setoran' | 'penarikan' | 'pemindahbukuan' | 'biaya-tunai' | 'biaya-non-tunai'

const TAB_CODES: Record<TellerTab, string[]> = {
  setoran: ['SETORAN_TUNAI', 'SETORAN_TRANSFER'],
  penarikan: ['PENARIKAN_TUNAI', 'PENARIKAN_TRANSFER'],
  pemindahbukuan: ['PEMINDAHBUKUAN'],
  'biaya-tunai': ['BIAYA_TUNAI_PENERIMAAN', 'BIAYA_TUNAI_PENGELUARAN'],
  'biaya-non-tunai': [
    'BIAYA_NON_TUNAI_PENERIMAAN',
    'BIAYA_NON_TUNAI_PENGELUARAN',
    'BIAYA_NON_TUNAI_DEBET_TITIPAN',
    'BIAYA_NON_TUNAI_KREDIT_TITIPAN',
  ],
}

const TAB_DESCRIPTIONS: Record<TellerTab, string> = {
  setoran: 'Mapping COA Setoran Tunai dan Setoran Transfer untuk user terpilih.',
  penarikan: 'Mapping COA Penarikan Tunai dan Penarikan Transfer untuk user terpilih.',
  pemindahbukuan: 'Mapping COA Pemindahbukuan untuk user terpilih.',
  'biaya-tunai':
    'Mapping COA Biaya Tunai — hanya satu sisi di master; sisi lawan dipilih saat transaksi Teller.',
  'biaya-non-tunai':
    'Mapping COA Biaya Non Tunai — hanya satu sisi di master; sisi bank boleh induk L4; sisi lawan dipilih saat transaksi Teller.',
}

function resolveTab(pathname: string): TellerTab {
  if (pathname.includes('/penarikan')) return 'penarikan'
  if (pathname.includes('/pemindahbukuan')) return 'pemindahbukuan'
  if (pathname.includes('/biaya-non-tunai')) return 'biaya-non-tunai'
  if (pathname.includes('/biaya-tunai')) return 'biaya-tunai'
  return 'setoran'
}

function parseUserIdParam(raw: string | null): number | null {
  if (!raw) return null
  const n = Number(raw)
  return Number.isFinite(n) && n > 0 ? n : null
}

function sideHint(row: MasterTellerMappingItem, side: 'debit' | 'credit'): string | null {
  if (side === 'debit' && !row.debitRequired) {
    if (row.mappingCode === 'BIAYA_NON_TUNAI_KREDIT_TITIPAN') {
      return 'Dipilih di Teller — list Debet mengecualikan COA Debet Setoran Transfer'
    }
    return 'Dipilih saat transaksi Teller'
  }
  if (side === 'credit' && !row.creditRequired) {
    if (row.mappingCode === 'BIAYA_NON_TUNAI_DEBET_TITIPAN') {
      return 'Dipilih di Teller — list Kredit mengecualikan COA Kredit Penarikan Transfer'
    }
    return 'Dipilih saat transaksi Teller'
  }
  return null
}

export function MasterTellerPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const tab = resolveTab(location.pathname)
  const codes = TAB_CODES[tab]
  const urlUserId = parseUserIdParam(searchParams.get('userId'))

  const [users, setUsers] = useState<MasterTellerUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(urlUserId)
  const [mapping, setMapping] = useState<MasterTellerMapping | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [parents, setParents] = useState<CoaNode[]>([])
  const [rows, setRows] = useState<RowForm[]>([])
  const [saving, setSaving] = useState(false)
  const [loading, setLoading] = useState(false)
  const [catalogReady, setCatalogReady] = useState(false)

  const setUserAndUrl = (id: number) => {
    setUserId(id)
    const next = new URLSearchParams(searchParams)
    next.set('userId', String(id))
    navigate({ pathname: location.pathname, search: `?${next.toString()}` }, { replace: true })
  }

  useEffect(() => {
    void (async () => {
      try {
        const [userList, leafList, parentList] = await Promise.all([
          listMasterTellerUsers(),
          listCoaLeaves(),
          listCoaParentsL4(),
        ])
        setUsers(userList)
        setLeaves(leafList)
        setParents(parentList)
        setCatalogReady(true)

        const fromUrl = parseUserIdParam(new URLSearchParams(window.location.search).get('userId'))
        const fromUrlUser = fromUrl != null ? userList.find((u) => u.id === fromUrl) : undefined
        const fallback = userList.find((u) => u.username === 'admin') ?? userList[0]
        const selected = fromUrlUser ?? fallback
        if (selected) {
          setUserAndUrl(selected.id)
        }
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat Master Teller')
      }
    })()
  }, [])

  // URL berubah (pindah tab dengan search dipertahankan) → ikutkan user
  useEffect(() => {
    if (urlUserId != null && urlUserId !== userId) {
      setUserId(urlUserId)
    }
  }, [urlUserId, userId])

  // Pindah tab / ganti user tanpa simpan → muat ulang dari server (draft dibuang)
  useEffect(() => {
    if (!catalogReady || userId == null) return
    const activeCodes = TAB_CODES[tab]
    let cancelled = false
    void (async () => {
      setLoading(true)
      try {
        const data = await getMasterTellerMapping(userId)
        if (cancelled) return
        setMapping(data)
        setRows(
          data.mappings
            .filter((m) => activeCodes.includes(m.mappingCode))
            .map((m) => ({
              mappingCode: m.mappingCode,
              coaDebitId: m.coaDebitId,
              coaCreditId: m.coaCreditId,
            })),
        )
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat mapping')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [userId, tab, catalogReady])

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}`,
  }))
  const parentOptions = parents.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama} (L4)`,
  }))

  const visibleMappings = (mapping?.mappings ?? []).filter((m) => codes.includes(m.mappingCode))

  const setoranLengkap =
    tab === 'setoran'
      ? visibleMappings
          .filter((m) => m.mappingCode === 'SETORAN_TUNAI' || m.mappingCode === 'SETORAN_TRANSFER')
          .every((m) => m.lengkap)
      : false

  const onSave = async () => {
    if (userId == null) return
    setSaving(true)
    try {
      const res = await updateMasterTellerMapping(
        userId,
        rows.map((r) => {
          const meta = visibleMappings.find((m) => m.mappingCode === r.mappingCode)
          return {
            mappingCode: r.mappingCode,
            coaDebitId: meta?.debitRequired ? (r.coaDebitId ?? null) : null,
            coaCreditId: meta?.creditRequired ? (r.coaCreditId ?? null) : null,
          }
        }),
      )
      setMapping(res.mapping)
      setRows(
        res.mapping.mappings
          .filter((m) => codes.includes(m.mappingCode))
          .map((m) => ({
            mappingCode: m.mappingCode,
            coaDebitId: m.coaDebitId,
            coaCreditId: m.coaCreditId,
          })),
      )
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan')
    } finally {
      setSaving(false)
    }
  }

  const updateRow = (code: string, patch: Partial<RowForm>) => {
    setRows((prev) => prev.map((r) => (r.mappingCode === code ? { ...r, ...patch } : r)))
  }

  const optionsFor = (allowsParent: boolean) => (allowsParent ? parentOptions : leafOptions)

  const columns: ColumnsType<MasterTellerMappingItem> = [
    {
      title: 'Jenis transaksi',
      dataIndex: 'label',
      width: 260,
      render: (label: string, row) => (
        <Space direction="vertical" size={0}>
          <Space>
            <Text>{label}</Text>
            <Text type={row.lengkap ? 'success' : 'warning'}>
              {row.lengkap ? 'Lengkap' : 'Belum'}
            </Text>
          </Space>
          {(row.debitAllowsParent || row.creditAllowsParent) && (
            <Text type="secondary" style={{ fontSize: 12 }}>
              Sisi bank = induk L4; anak dipilih di transaksi.
            </Text>
          )}
          {(!row.debitRequired || !row.creditRequired) && (
            <Text type="secondary" style={{ fontSize: 12 }}>
              Hanya satu sisi di master; sisi lawan dipilih di Teller.
            </Text>
          )}
        </Space>
      ),
    },
    {
      title: 'COA Debet',
      key: 'debit',
      render: (_, row) => {
        const formRow = rows.find((r) => r.mappingCode === row.mappingCode)
        const hint = sideHint(row, 'debit')
        if (hint) {
          return <Text type="secondary">{hint}</Text>
        }
        return (
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            style={{ width: '100%', minWidth: 220 }}
            options={optionsFor(row.debitAllowsParent)}
            value={formRow?.coaDebitId ?? undefined}
            placeholder={row.debitAllowsParent ? 'Pilih induk L4' : 'Pilih leaf'}
            onChange={(v) => updateRow(row.mappingCode, { coaDebitId: v ?? null })}
          />
        )
      },
    },
    {
      title: 'COA Kredit',
      key: 'credit',
      render: (_, row) => {
        const formRow = rows.find((r) => r.mappingCode === row.mappingCode)
        const hint = sideHint(row, 'credit')
        if (hint) {
          return <Text type="secondary">{hint}</Text>
        }
        return (
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            style={{ width: '100%', minWidth: 220 }}
            options={optionsFor(row.creditAllowsParent)}
            value={formRow?.coaCreditId ?? undefined}
            placeholder={row.creditAllowsParent ? 'Pilih induk L4' : 'Pilih leaf'}
            onChange={(v) => updateRow(row.mappingCode, { coaCreditId: v ?? null })}
          />
        )
      },
    },
  ]

  return (
    <div>
      <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>

      {tab === 'setoran' && (
        <>
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message="Reversal setoran memakai mirror otomatis (Debet↔Kredit) dari mapping Setoran sesuai metode asal."
          />
          <Alert
            type={setoranLengkap ? 'success' : 'warning'}
            showIcon
            style={{ marginBottom: 16 }}
            message={
              setoranLengkap
                ? 'Mapping Setoran TUNAI + TRANSFER lengkap — gate setoran boleh lanjut.'
                : 'Mapping Setoran belum lengkap — setoran akan ditolak: COA Belum diatur'
            }
          />
        </>
      )}

      {(tab === 'biaya-tunai' || tab === 'biaya-non-tunai') && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tab === 'biaya-tunai'
              ? 'Penerimaan isi Debet saja; Pengeluaran isi Kredit saja. Sisi lawan dipilih di transaksi Teller.'
              : 'Penerimaan/Pendebetan isi Debet; Pengeluaran/Pengkreditan isi Kredit. Penerimaan & Pengeluaran sisi bank = induk L4. Di Teller, list lawan Pendebetan/Pengkreditan mengecualikan COA Setoran/Penarikan Transfer terkait.'
          }
        />
      )}

      <Form layout="inline" style={{ marginBottom: 16 }}>
        <Form.Item label="User">
          <Select
            style={{ minWidth: 280 }}
            value={userId ?? undefined}
            options={users.map((u) => ({
              value: u.id,
              label: `${u.fullName} (${u.username})${u.active ? '' : ' [nonaktif]'}`,
            }))}
            onChange={(id) => setUserAndUrl(id)}
            placeholder="Pilih user"
          />
        </Form.Item>
      </Form>

      <Table
        rowKey="mappingCode"
        loading={loading}
        pagination={false}
        size="small"
        columns={columns}
        dataSource={visibleMappings}
      />

      <Space style={{ marginTop: 16 }}>
        <Button type="primary" loading={saving} disabled={userId == null} onClick={() => void onSave()}>
          Simpan
        </Button>
        <Text type="secondary">
          Simpan hanya mapping tab ini. Pindah tab tanpa simpan akan membuang perubahan yang belum
          disimpan.
        </Text>
      </Space>
    </div>
  )
}
