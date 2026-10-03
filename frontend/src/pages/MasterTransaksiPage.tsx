import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useLocation, useSearchParams } from 'react-router-dom'
import {
  getMasterTransaksiMapping,
  getMasterTransaksiTitipan,
  listCoaLeaves,
  listCoaParentsL2L4,
  listMasterTransaksiUsers,
  updateMasterTransaksiMapping,
  updateMasterTransaksiTitipan,
  type CoaNode,
  type MasterTransaksiMapping,
  type MasterTransaksiMappingItem,
  type MasterTransaksiTitipan,
  type MasterTransaksiUserOption,
} from '../api/coa'

const { Paragraph, Text } = Typography

type RowForm = {
  mappingCode: string
  coaDebitId?: number | null
  coaCreditId?: number | null
}

type TransaksiTab = 'titipan-nasabah' | 'kas' | 'non-tunai'

const TAB_CODES: Record<Exclude<TransaksiTab, 'titipan-nasabah'>, string[]> = {
  kas: ['KAS_KASANAH', 'KAS_TELLER'],
  'non-tunai': ['NON_TUNAI'],
}

const TAB_DESCRIPTIONS: Record<TransaksiTab, string> = {
  'titipan-nasabah':
    'COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
  kas: 'Kas Kasanah & Kas Teller per user. Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller. Mutasi Penerimaan/Pengembalian: menu Transaksi Kas Kasanah.',
  'non-tunai':
    'Satu induk L2–L4 bank Non Tunai per user. Dipakai bersama oleh Setoran, Penarikan, Pendapatan, dan Biaya Non Tunai (anak bank dipilih di menu Transaksi).',
}

function resolveTab(pathname: string): TransaksiTab {
  if (pathname.includes('/titipan-nasabah')) return 'titipan-nasabah'
  if (pathname.includes('/kas')) return 'kas'
  return 'non-tunai'
}

function parseUserIdParam(raw: string | null): number | null {
  if (!raw) return null
  const n = Number(raw)
  return Number.isFinite(n) && n > 0 ? n : null
}

function sideHint(row: MasterTransaksiMappingItem, side: 'debit' | 'credit'): string | null {
  if (side === 'debit') {
    if (row.debitUsesGlobalTitipan) {
      return 'Titipan Nasabah (global) — atur di tab Titipan Nasabah'
    }
    if (!row.debitRequired) {
      return '—'
    }
  }
  if (side === 'credit') {
    if (row.creditUsesGlobalTitipan) {
      return 'Titipan Nasabah (global) — atur di tab Titipan Nasabah'
    }
    if (!row.creditRequired) {
      return '—'
    }
  }
  return null
}

export function MasterTransaksiPage() {
  const { message } = App.useApp()
  const location = useLocation()
  const [searchParams, setSearchParams] = useSearchParams()
  const tab = resolveTab(location.pathname)
  const isTitipanTab = tab === 'titipan-nasabah'
  const isNonTunaiTab = tab === 'non-tunai'
  const codes = isTitipanTab ? [] : TAB_CODES[tab]
  const urlUserId = parseUserIdParam(searchParams.get('userId'))

  const [users, setUsers] = useState<MasterTransaksiUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(urlUserId)
  const [mapping, setMapping] = useState<MasterTransaksiMapping | null>(null)
  const [titipan, setTitipan] = useState<MasterTransaksiTitipan | null>(null)
  const [titipanCoaId, setTitipanCoaId] = useState<number | null>(null)
  const [nonTunaiCoaId, setNonTunaiCoaId] = useState<number | null>(null)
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
          listMasterTransaksiUsers(),
          listCoaLeaves(),
          listCoaParentsL2L4(),
        ])
        if (cancelled) return
        setUsers(userList)
        setLeaves(leafList)
        setParents(parentList)
        setCatalogReady(true)
        if (!isTitipanTab && userId == null && userList.length > 0) {
          const first = userList.find((u) => u.active) ?? userList[0]
          setUserAndUrl(first.id)
        }
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat katalog')
        }
      }
    })()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- bootstrap once
  }, [])

  useEffect(() => {
    if (!catalogReady) return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        if (isTitipanTab) {
          const data = await getMasterTransaksiTitipan()
          if (cancelled) return
          setTitipan(data)
          setTitipanCoaId(data.titipanNasabahCoaId)
        } else if (userId != null) {
          const data = await getMasterTransaksiMapping(userId)
          if (cancelled) return
          setMapping(data)
          const filtered = data.mappings.filter((m) => codes.includes(m.mappingCode))
          setRows(
            filtered.map((m) => ({
              mappingCode: m.mappingCode,
              coaDebitId: m.coaDebitId,
              coaCreditId: m.coaCreditId,
            })),
          )
          if (isNonTunaiTab) {
            const nt = filtered.find((m) => m.mappingCode === 'NON_TUNAI')
            setNonTunaiCoaId(nt?.coaDebitId ?? null)
          }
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
  }, [userId, tab, catalogReady, isTitipanTab, isNonTunaiTab, codes.join('|')])

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}`,
  }))
  const parentOptions = parents.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama} (L${l.level})`,
  }))

  const visibleMappings = (mapping?.mappings ?? []).filter((m) => codes.includes(m.mappingCode))

  const tabLengkap =
    tab === 'kas'
      ? visibleMappings.every((m) => m.lengkap)
      : tab === 'non-tunai'
        ? (visibleMappings.find((m) => m.mappingCode === 'NON_TUNAI')?.lengkap ?? false)
        : false

  const onSaveTitipan = async () => {
    setSaving(true)
    try {
      const res = await updateMasterTransaksiTitipan(titipanCoaId)
      setTitipan(res.titipan)
      setTitipanCoaId(res.titipan.titipanNasabahCoaId)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan')
    } finally {
      setSaving(false)
    }
  }

  const onSaveNonTunai = async () => {
    if (userId == null) return
    setSaving(true)
    try {
      const res = await updateMasterTransaksiMapping(userId, [
        {
          mappingCode: 'NON_TUNAI',
          coaDebitId: nonTunaiCoaId,
          coaCreditId: null,
        },
      ])
      setMapping(res.mapping)
      const nt = res.mapping.mappings.find((m) => m.mappingCode === 'NON_TUNAI')
      setNonTunaiCoaId(nt?.coaDebitId ?? null)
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
      const res = await updateMasterTransaksiMapping(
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

  const columns: ColumnsType<MasterTransaksiMappingItem> = [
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
            placeholder={row.debitAllowsParent ? 'Pilih induk L2–L4' : 'Pilih leaf'}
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
            placeholder={row.creditAllowsParent ? 'Pilih induk L2–L4' : 'Pilih leaf'}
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
              ? 'COA Titipan Nasabah sudah diatur — gate transaksi terkait boleh lanjut (bersama mapping lain yang wajib).'
              : 'COA Titipan Nasabah belum diatur — Setuju dropping & transaksi Setoran/Penarikan/Pemindahbukuan akan ditolak: lengkapi COA Titipan Nasabah di Master Transaksi'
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

  if (isNonTunaiTab) {
    return (
      <div>
        <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="Pemakaian sisi jurnal (otomatis)"
          description={
            <ul style={{ margin: '8px 0 0', paddingLeft: 18 }}>
              <li>
                <Text strong>Setoran</Text> — Debet bank, Kredit Titipan Nasabah
              </li>
              <li>
                <Text strong>Penarikan</Text> — Debet Titipan Nasabah, Kredit bank
              </li>
              <li>
                <Text strong>Pendapatan</Text> — Debet bank, Kredit penempatan (dipilih di Transaksi)
              </li>
              <li>
                <Text strong>Biaya</Text> — Debet sumber (dipilih di Transaksi), Kredit bank
              </li>
            </ul>
          }
        />
        <Alert
          type={tabLengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tabLengkap
              ? 'COA Non Tunai lengkap — Setoran/Penarikan/Pendapatan/Biaya Non Tunai memakai induk L2–L4 ini.'
              : 'COA Non Tunai belum diatur — transaksi Non Tunai akan ditolak: COA Belum diatur'
          }
        />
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
        <Form layout="vertical" style={{ maxWidth: 520 }}>
          <Form.Item
            label="COA Bank Non Tunai (induk L2–L4)"
            required
            extra="Anak leaf (turunan L5) dipilih saat transaksi Non Tunai."
          >
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={parentOptions}
              value={nonTunaiCoaId ?? undefined}
              placeholder="Pilih induk L2–L4"
              onChange={(v) => setNonTunaiCoaId(v ?? null)}
              loading={loading}
              disabled={userId == null}
            />
          </Form.Item>
        </Form>
        <Space style={{ marginTop: 8 }}>
          <Button
            type="primary"
            loading={saving}
            disabled={userId == null}
            onClick={() => void onSaveNonTunai()}
          >
            Simpan
          </Button>
        </Space>
      </div>
    )
  }

  return (
    <div>
      <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>

      {tab === 'kas' && (
        <Alert
          type={tabLengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tabLengkap
              ? 'Kas Kasanah + Kas Teller lengkap.'
              : 'Kas belum lengkap — isi Kas Teller (wajib untuk transaksi Tunai) dan Kas Kasanah.'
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
