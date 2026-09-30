import { useEffect, useState } from 'react'
import { Alert, Button, Form, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useLocation, useSearchParams } from 'react-router-dom'
import {
  getMasterTellerMapping,
  getMasterTellerTitipan,
  listCoaLeaves,
  listCoaParentsL4,
  listMasterTellerUsers,
  updateMasterTellerMapping,
  updateMasterTellerTitipan,
  type CoaNode,
  type MasterTellerMapping,
  type MasterTellerMappingItem,
  type MasterTellerTitipan,
  type MasterTellerUserOption,
} from '../api/coa'

const { Paragraph, Text } = Typography

type RowForm = {
  mappingCode: string
  coaDebitId?: number | null
  coaCreditId?: number | null
}

type TellerTab = 'titipan-nasabah' | 'kas' | 'setoran' | 'penarikan' | 'pendapatan' | 'biaya'

const TAB_CODES: Record<Exclude<TellerTab, 'titipan-nasabah'>, string[]> = {
  kas: ['KAS_KASANAH'],
  setoran: ['SETORAN_TUNAI', 'SETORAN_NON_TUNAI'],
  penarikan: ['PENARIKAN_TUNAI', 'PENARIKAN_NON_TUNAI'],
  pendapatan: ['PENDAPATAN_TUNAI', 'PENDAPATAN_NON_TUNAI', 'PENDAPATAN_DEBET_TITIPAN'],
  biaya: ['BIAYA_TUNAI', 'BIAYA_NON_TUNAI', 'BIAYA_KREDIT_TITIPAN'],
}

const TAB_DESCRIPTIONS: Record<TellerTab, string> = {
  'titipan-nasabah':
    'COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
  kas: 'Kas Kasanah per user — dipakai nanti di menu Teller Penerimaan/Pengembalian Kas.',
  setoran:
    'Setoran Tunai: Debet kas/teller. Setoran Non Tunai: Debet induk L4 bank. Kredit selalu Titipan Nasabah global.',
  penarikan:
    'Penarikan Tunai: Kredit kas/teller. Penarikan Non Tunai: Kredit induk L4 bank. Debet selalu Titipan Nasabah global.',
  pendapatan:
    'Pendapatan Tunai / Non Tunai: isi Debet di master; sisi lawan dipilih di Teller. Pendebetan Titipan memakai Titipan Nasabah global.',
  biaya:
    'Biaya Tunai / Non Tunai: isi Kredit di master; sisi lawan dipilih di Teller. Pengkreditan Titipan memakai Titipan Nasabah global.',
}

function resolveTab(pathname: string): TellerTab {
  if (pathname.includes('/titipan-nasabah')) return 'titipan-nasabah'
  if (pathname.includes('/kas')) return 'kas'
  if (pathname.includes('/penarikan')) return 'penarikan'
  if (pathname.includes('/pendapatan')) return 'pendapatan'
  if (pathname.includes('/biaya')) return 'biaya'
  return 'setoran'
}

function parseUserIdParam(raw: string | null): number | null {
  if (!raw) return null
  const n = Number(raw)
  return Number.isFinite(n) && n > 0 ? n : null
}

function sideHint(row: MasterTellerMappingItem, side: 'debit' | 'credit'): string | null {
  if (side === 'debit') {
    if (row.debitUsesGlobalTitipan) {
      return 'Titipan Nasabah (global) — atur di tab Titipan Nasabah'
    }
    if (!row.debitRequired) {
      return 'Dipilih saat transaksi Teller'
    }
  }
  if (side === 'credit') {
    if (row.creditUsesGlobalTitipan) {
      return 'Titipan Nasabah (global) — atur di tab Titipan Nasabah'
    }
    if (!row.creditRequired) {
      return 'Dipilih saat transaksi Teller'
    }
  }
  return null
}

export function MasterTellerPage() {
  const location = useLocation()
  const [searchParams, setSearchParams] = useSearchParams()
  const tab = resolveTab(location.pathname)
  const isTitipanTab = tab === 'titipan-nasabah'
  const codes = isTitipanTab ? [] : TAB_CODES[tab]
  const urlUserId = parseUserIdParam(searchParams.get('userId'))

  const [users, setUsers] = useState<MasterTellerUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(urlUserId)
  const [mapping, setMapping] = useState<MasterTellerMapping | null>(null)
  const [titipan, setTitipan] = useState<MasterTellerTitipan | null>(null)
  const [titipanCoaId, setTitipanCoaId] = useState<number | null>(null)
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
    setSearchParams(next, { replace: true })
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const [userList, leafList, parentList] = await Promise.all([
          listMasterTellerUsers(),
          listCoaLeaves(),
          listCoaParentsL4(),
        ])
        if (cancelled) return
        setUsers(userList)
        setLeaves(leafList)
        setParents(parentList)
        setCatalogReady(true)
        if (userId == null && userList.length > 0) {
          setUserAndUrl(userList[0].id)
        }
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat Master Teller')
        }
      }
    })()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- bootstrap sekali
  }, [])

  useEffect(() => {
    if (!catalogReady) return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        if (isTitipanTab) {
          const data = await getMasterTellerTitipan()
          if (cancelled) return
          setTitipan(data)
          setTitipanCoaId(data.titipanNasabahCoaId)
          setMapping(null)
          setRows([])
        } else {
          if (userId == null) return
          const data = await getMasterTellerMapping(userId)
          if (cancelled) return
          setMapping(data)
          setRows(
            data.mappings
              .filter((m) => codes.includes(m.mappingCode))
              .map((m) => ({
                mappingCode: m.mappingCode,
                coaDebitId: m.coaDebitId,
                coaCreditId: m.coaCreditId,
              })),
          )
        }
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
  }, [userId, tab, catalogReady, isTitipanTab, codes.join('|')])

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}`,
  }))
  const parentOptions = parents.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama} (L4)`,
  }))

  const visibleMappings = (mapping?.mappings ?? []).filter((m) => codes.includes(m.mappingCode))

  const tabLengkap =
    tab === 'setoran' || tab === 'penarikan' || tab === 'kas'
      ? visibleMappings.every((m) => m.lengkap)
      : false

  const onSaveTitipan = async () => {
    setSaving(true)
    try {
      const res = await updateMasterTellerTitipan(titipanCoaId)
      setTitipan(res.titipan)
      setTitipanCoaId(res.titipan.titipanNasabahCoaId)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan')
    } finally {
      setSaving(false)
    }
  }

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
      width: 280,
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

  if (isTitipanTab) {
    return (
      <div>
        <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>
        <Alert
          type={titipan?.lengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            titipan?.lengkap
              ? 'COA Titipan Nasabah sudah diatur — gate transaksi teller terkait boleh lanjut (bersama mapping lain yang wajib).'
              : 'COA Titipan Nasabah belum diatur — transaksi Setoran/Penarikan/Pemindahbukuan akan ditolak: COA Belum diatur'
          }
        />
        <Form layout="vertical" style={{ maxWidth: 480 }}>
          <Form.Item label="COA Titipan Nasabah" required>
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={leafOptions}
              value={titipanCoaId ?? undefined}
              placeholder="Pilih leaf COA"
              onChange={(v) => setTitipanCoaId(v ?? null)}
              loading={loading}
            />
          </Form.Item>
        </Form>
        <Space style={{ marginTop: 8 }}>
          <Button type="primary" loading={saving} onClick={() => void onSaveTitipan()}>
            Simpan
          </Button>
        </Space>
      </div>
    )
  }

  return (
    <div>
      <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>

      {tab === 'setoran' && (
        <>
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message="Kredit setoran selalu ke Titipan Nasabah global. Di Teller: kosongkan dropdown bank = Tunai; pilih anak L4 = Non Tunai."
          />
          <Alert
            type={tabLengkap ? 'success' : 'warning'}
            showIcon
            style={{ marginBottom: 16 }}
            message={
              tabLengkap
                ? 'Mapping Setoran Tunai + Non Tunai lengkap.'
                : 'Mapping Setoran belum lengkap — setoran akan ditolak: COA Belum diatur'
            }
          />
        </>
      )}

      {tab === 'penarikan' && (
        <Alert
          type={tabLengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tabLengkap
              ? 'Mapping Penarikan Tunai + Non Tunai lengkap.'
              : 'Mapping Penarikan belum lengkap — penarikan akan ditolak: COA Belum diatur'
          }
        />
      )}

      {tab === 'kas' && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="Kas Kasanah per user. Transaksi Penerimaan/Pengembalian Kas di Teller akan menyusul."
        />
      )}

      {(tab === 'pendapatan' || tab === 'biaya') && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tab === 'pendapatan'
              ? 'Pendapatan Tunai: Debet leaf. Pendapatan Non Tunai: Debet induk L4. Pendebetan Titipan: COA dari tab Titipan Nasabah; sisi lawan dipilih di Teller.'
              : 'Biaya Tunai: Kredit leaf. Biaya Non Tunai: Kredit induk L4. Pengkreditan Titipan: COA dari tab Titipan Nasabah; sisi lawan dipilih di Teller.'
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
