import { useEffect, useState } from 'react'
import { Alert, Button, Form, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useLocation, useSearchParams } from 'react-router-dom'
import {
  getMasterTransaksiMapping,
  getMasterTransaksiTitipan,
  listCoaLeaves,
  listCoaParentsL4,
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

type TransaksiTab = 'titipan-nasabah' | 'kas' | 'setoran' | 'penarikan' | 'pendapatan' | 'biaya'

const TAB_CODES: Record<Exclude<TransaksiTab, 'titipan-nasabah'>, string[]> = {
  kas: ['KAS_KASANAH', 'KAS_TELLER'],
  setoran: ['SETORAN_NON_TUNAI'],
  penarikan: ['PENARIKAN_NON_TUNAI'],
  pendapatan: ['PENDAPATAN_NON_TUNAI'],
  biaya: ['BIAYA_NON_TUNAI'],
}

const TAB_DESCRIPTIONS: Record<TransaksiTab, string> = {
  'titipan-nasabah':
    'COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
  kas: 'Kas Kasanah & Kas Teller per user. Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller. Mutasi Penerimaan/Pengembalian: menu Transaksi Kas Kasanah.',
  setoran:
    'Setoran Non Tunai: Debet induk L4 bank (anak dipilih di Transaksi). Tunai memakai Kas Teller; Kredit selalu Titipan Nasabah global.',
  penarikan:
    'Penarikan Non Tunai: Kredit induk L4 bank. Tunai memakai Kas Teller; Debet selalu Titipan Nasabah global.',
  pendapatan:
    'Pendapatan Non Tunai: Debet induk L4 bank. Tunai memakai Kas Teller; dari rekening = Titipan Nasabah. Penempatan dipilih di Transaksi.',
  biaya:
    'Biaya Non Tunai: Kredit induk L4 bank. Tunai memakai Kas Teller; dari rekening = Titipan Nasabah. Penempatan dipilih di Transaksi.',
}

function resolveTab(pathname: string): TransaksiTab {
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
  const location = useLocation()
  const [searchParams, setSearchParams] = useSearchParams()
  const tab = resolveTab(location.pathname)
  const isTitipanTab = tab === 'titipan-nasabah'
  const codes = isTitipanTab ? [] : TAB_CODES[tab]
  const urlUserId = parseUserIdParam(searchParams.get('userId'))

  const [users, setUsers] = useState<MasterTransaksiUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(urlUserId)
  const [mapping, setMapping] = useState<MasterTransaksiMapping | null>(null)
  const [titipan, setTitipan] = useState<MasterTransaksiTitipan | null>(null)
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
          listMasterTransaksiUsers(),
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
          message.error(err instanceof Error ? err.message : 'Gagal memuat Master Transaksi')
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
          const data = await getMasterTransaksiTitipan()
          if (cancelled) return
          setTitipan(data)
          setTitipanCoaId(data.titipanNasabahCoaId)
          setMapping(null)
          setRows([])
        } else {
          if (userId == null) return
          const data = await getMasterTransaksiMapping(userId)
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
              ? 'COA Titipan Nasabah sudah diatur — gate transaksi terkait boleh lanjut (bersama mapping lain yang wajib).'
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
            message="Tunai memakai Kas Teller (tab Kas). Non Tunai: isi induk L4 di sini; di Transaksi pilih anak bank atau kosongkan = Tunai. Kredit = Titipan Nasabah global."
          />
          <Alert
            type={tabLengkap ? 'success' : 'warning'}
            showIcon
            style={{ marginBottom: 16 }}
            message={
              tabLengkap
                ? 'Mapping Setoran Non Tunai lengkap (pastikan juga Kas Teller + Titipan Nasabah).'
                : 'Mapping Setoran Non Tunai belum lengkap — setoran non tunai akan ditolak: COA Belum diatur'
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
              ? 'Mapping Penarikan Non Tunai lengkap (Tunai memakai Kas Teller).'
              : 'Mapping Penarikan Non Tunai belum lengkap — penarikan non tunai akan ditolak: COA Belum diatur'
          }
        />
      )}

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

      {(tab === 'pendapatan' || tab === 'biaya') && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tab === 'pendapatan'
              ? 'Hanya induk L4 Non Tunai di master. Tunai = Kas Teller; dari rekening = Titipan Nasabah. Penempatan COA dipilih di menu Transaksi.'
              : 'Hanya induk L4 Non Tunai di master. Tunai = Kas Teller; dari rekening = Titipan Nasabah. Penempatan COA dipilih di menu Transaksi.'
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
