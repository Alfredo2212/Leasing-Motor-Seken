import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useLocation, useSearchParams } from 'react-router-dom'
import { formatRp } from '../utils/formatMoney'
import {
  getMasterTransaksiMapping,
  getMasterTransaksiNonTunai,
  getMasterTransaksiTitipan,
  listCoaLeaves,
  listCoaParentsL2L4,
  listMasterTransaksiUsers,
  updateMasterTransaksiMapping,
  updateMasterTransaksiNonTunai,
  updateMasterTransaksiTitipan,
  type CoaNode,
  type MasterTransaksiMapping,
  type MasterTransaksiMappingItem,
  type MasterTransaksiNonTunai,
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

const KAS_CODES = ['KAS_KASANAH', 'KAS_TELLER']

const TAB_DESCRIPTIONS: Record<TransaksiTab, string> = {
  'titipan-nasabah':
    'COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
  kas: 'Kas Kasanah otomatis memakai leaf COA yang dicentang Khasanah (satu untuk semua user). Saldo yang tampil = home cabang user yang dipilih. Kas Teller tetap per user. Tunai memakai Kas Teller. Mutasi Penerimaan/Pengembalian: menu Transaksi Kas Kasanah.',
  'non-tunai':
    'Tiga induk L2–L4 global (Tabungan, Giro, Deposito) untuk semua user. Leaf bank di transaksi Non Tunai = gabungan turunan L5 dari ketiga induk.',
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
  const isKasTab = tab === 'kas'
  const codes = isKasTab ? KAS_CODES : []
  const urlUserId = parseUserIdParam(searchParams.get('userId'))

  const [users, setUsers] = useState<MasterTransaksiUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(urlUserId)
  const [mapping, setMapping] = useState<MasterTransaksiMapping | null>(null)
  const [titipan, setTitipan] = useState<MasterTransaksiTitipan | null>(null)
  const [titipanCoaId, setTitipanCoaId] = useState<number | null>(null)
  const [nonTunai, setNonTunai] = useState<MasterTransaksiNonTunai | null>(null)
  const [tabunganCoaId, setTabunganCoaId] = useState<number | null>(null)
  const [giroCoaId, setGiroCoaId] = useState<number | null>(null)
  const [depositoCoaId, setDepositoCoaId] = useState<number | null>(null)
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
        if (userId == null && userList.length > 0) {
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
        } else if (isNonTunaiTab) {
          const data = await getMasterTransaksiNonTunai()
          if (cancelled) return
          setNonTunai(data)
          setTabunganCoaId(data.tabunganCoaId)
          setGiroCoaId(data.giroCoaId)
          setDepositoCoaId(data.depositoCoaId)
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

  const leafOptions = leaves
    .filter((l) => !l.khasanah)
    .map((l) => ({
      value: l.id,
      label: `${l.kode} — ${l.nama}`,
    }))
  const kasTellerLeafOptions = leaves
    .filter((l) => !l.khasanah)
    .map((l) => ({
      value: l.id,
      label: `${l.kode} — ${l.nama}`,
    }))
  const parentOptions = parents.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama} (L${l.level})`,
  }))

  const visibleMappings = (mapping?.mappings ?? []).filter((m) => codes.includes(m.mappingCode))

  const tabLengkap = isKasTab ? visibleMappings.every((m) => m.lengkap) : false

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
    setSaving(true)
    try {
      const res = await updateMasterTransaksiNonTunai({
        tabunganCoaId,
        giroCoaId,
        depositoCoaId,
      })
      setNonTunai(res.nonTunai)
      setTabunganCoaId(res.nonTunai.tabunganCoaId)
      setGiroCoaId(res.nonTunai.giroCoaId)
      setDepositoCoaId(res.nonTunai.depositoCoaId)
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
        rows
          .filter((r) => r.mappingCode !== 'KAS_KASANAH')
          .map((r) => {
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
        if (row.mappingCode === 'KAS_KASANAH') {
          return (
            <Text type={row.coaDebitLabel ? undefined : 'warning'}>
              {row.coaDebitLabel ?? 'COA Belum diatur'}
            </Text>
          )
        }
        return (
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            style={{ width: '100%', minWidth: 220 }}
            options={
              row.mappingCode === 'KAS_TELLER'
                ? kasTellerLeafOptions
                : optionsFor(row.debitAllowsParent)
            }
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
          type={nonTunai?.lengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            nonTunai?.lengkap
              ? 'COA Non Tunai lengkap — Setoran/Penarikan/Pendapatan/Biaya Non Tunai memakai gabungan leaf dari Tabungan, Giro, dan Deposito.'
              : 'COA Non Tunai belum lengkap — ketiga induk (Tabungan, Giro, Deposito) wajib diisi. Transaksi Non Tunai akan ditolak: COA Belum diatur'
          }
        />
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="COA Tabungan, Giro, dan Deposito tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan)."
        />
        <Form layout="vertical" style={{ maxWidth: 520 }}>
          <Form.Item
            label="COA Tabungan (induk L2–L4)"
            required
            extra="Simpan parsial diizinkan; Non Tunai baru lengkap setelah ketiga induk terisi."
          >
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={parentOptions}
              value={tabunganCoaId ?? undefined}
              placeholder="Pilih induk L2–L4"
              onChange={(v) => setTabunganCoaId(v ?? null)}
              loading={loading}
            />
          </Form.Item>
          <Form.Item label="COA Giro (induk L2–L4)" required>
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={parentOptions}
              value={giroCoaId ?? undefined}
              placeholder="Pilih induk L2–L4"
              onChange={(v) => setGiroCoaId(v ?? null)}
              loading={loading}
            />
          </Form.Item>
          <Form.Item
            label="COA Deposito (induk L2–L4)"
            required
            extra="Anak leaf (turunan L5) dipilih saat transaksi Non Tunai — tanpa label jenis."
          >
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              options={parentOptions}
              value={depositoCoaId ?? undefined}
              placeholder="Pilih induk L2–L4"
              onChange={(v) => setDepositoCoaId(v ?? null)}
              loading={loading}
            />
          </Form.Item>
        </Form>
        <Space style={{ marginTop: 8 }}>
          <Button type="primary" loading={saving} onClick={() => void onSaveNonTunai()}>
            Simpan
          </Button>
        </Space>
      </div>
    )
  }

  return (
    <div>
      <Paragraph type="secondary">{TAB_DESCRIPTIONS[tab]}</Paragraph>

      {isKasTab && (
        <Alert
          type={tabLengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            tabLengkap
              ? 'Kas Kasanah + Kas Teller lengkap.'
              : 'Kas belum lengkap — centang leaf Khasanah di COA dan isi Kas Teller user ini.'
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

      {isKasTab && mapping && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message={
            mapping.kasKasanahKode
              ? `Kas Kasanah ${mapping.kasKasanahKode} — ${mapping.kasKasanahNama ?? ''} · Home cabang ${mapping.homeBranch ?? '—'} · Saldo ${formatRp(mapping.kasKasanahSaldo ?? 0)}`
              : 'Kas Kasanah belum diatur — centang satu leaf Khasanah di Master COA. Transaksi Kas Kasanah akan ditolak: COA Belum diatur.'
          }
        />
      )}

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
