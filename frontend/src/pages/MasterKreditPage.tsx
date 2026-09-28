import { useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Form,
  Input,
  Select,
  Space,
  Table,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  createMasterKreditJenisBiaya,
  deleteMasterKreditJenisBiaya,
  getMasterKreditPpka,
  listCoaLeaves,
  listMasterKreditJenisBiaya,
  updateMasterKreditJenisBiaya,
  updateMasterKreditPpka,
  type CoaNode,
  type MasterKreditPpka,
} from '../api/coa'

const { Title, Paragraph, Text } = Typography

type PpkaFormValues = {
  coaAsetPencadanganId?: number | null
  coaBebanPencadanganId?: number | null
  coaPendapatanPemulihanId?: number | null
}

type JenisDraft = {
  key: string
  id?: number
  nama: string
  pair1CoaDebitId?: number | null
  pair1CoaCreditId?: number | null
  pair2CoaDebitId?: number | null
  pair2CoaCreditId?: number | null
  modeAmor?: boolean
  usedFlag?: boolean
  dirty?: boolean
}

function leafIsAmor(leaves: CoaNode[], id?: number | null): boolean {
  if (id == null) return false
  return leaves.find((l) => l.id === id)?.amortisasi === true
}

function computeModeAmor(
  leaves: CoaNode[],
  debitId?: number | null,
  creditId?: number | null,
): boolean {
  const n = (leafIsAmor(leaves, debitId) ? 1 : 0) + (leafIsAmor(leaves, creditId) ? 1 : 0)
  return n === 1
}

export function MasterKreditPage() {
  const [ppka, setPpka] = useState<MasterKreditPpka | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [drafts, setDrafts] = useState<JenisDraft[]>([])
  const [savingPpka, setSavingPpka] = useState(false)
  const [savingJenis, setSavingJenis] = useState(false)
  const [ppkaForm] = Form.useForm<PpkaFormValues>()

  const load = async () => {
    try {
      const [mapping, leafList, jenisList] = await Promise.all([
        getMasterKreditPpka(),
        listCoaLeaves(),
        listMasterKreditJenisBiaya(),
      ])
      setPpka(mapping)
      setLeaves(leafList)
      setDrafts(
        jenisList.map((j) => ({
          key: String(j.id),
          id: j.id,
          nama: j.nama,
          pair1CoaDebitId: j.pair1CoaDebitId,
          pair1CoaCreditId: j.pair1CoaCreditId,
          pair2CoaDebitId: j.pair2CoaDebitId,
          pair2CoaCreditId: j.pair2CoaCreditId,
          modeAmor: j.modeAmor,
          usedFlag: j.usedFlag,
          dirty: false,
        })),
      )
      ppkaForm.setFieldsValue({
        coaAsetPencadanganId: mapping.coaAsetPencadanganId,
        coaBebanPencadanganId: mapping.coaBebanPencadanganId,
        coaPendapatanPemulihanId: mapping.coaPendapatanPemulihanId,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Master Kredit')
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}${l.amortisasi ? ' (amor)' : ''}`,
  }))

  const patchDraft = (key: string, patch: Partial<JenisDraft>) => {
    setDrafts((prev) =>
      prev.map((d) => {
        if (d.key !== key) return d
        const next = { ...d, ...patch, dirty: true }
        next.modeAmor = computeModeAmor(leaves, next.pair1CoaDebitId, next.pair1CoaCreditId)
        if (!next.modeAmor) {
          next.pair2CoaDebitId = null
          next.pair2CoaCreditId = null
        }
        return next
      }),
    )
  }

  const onAddJenis = () => {
    setDrafts((prev) => [
      ...prev,
      {
        key: `new-${Date.now()}`,
        nama: '',
        pair1CoaDebitId: null,
        pair1CoaCreditId: null,
        pair2CoaDebitId: null,
        pair2CoaCreditId: null,
        modeAmor: false,
        dirty: true,
      },
    ])
  }

  const onSaveJenisRow = async (row: JenisDraft) => {
    if (!row.nama.trim()) {
      message.error('Nama biaya wajib diisi.')
      return
    }
    setSavingJenis(true)
    try {
      const payload = {
        nama: row.nama.trim(),
        pair1CoaDebitId: row.pair1CoaDebitId ?? null,
        pair1CoaCreditId: row.pair1CoaCreditId ?? null,
        pair2CoaDebitId: row.modeAmor ? (row.pair2CoaDebitId ?? null) : null,
        pair2CoaCreditId: row.modeAmor ? (row.pair2CoaCreditId ?? null) : null,
      }
      const res =
        row.id == null
          ? await createMasterKreditJenisBiaya(payload)
          : await updateMasterKreditJenisBiaya(row.id, payload)
      message.success(res.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan jenis biaya')
    } finally {
      setSavingJenis(false)
    }
  }

  const onDeleteJenis = async (row: JenisDraft) => {
    if (row.id == null) {
      setDrafts((prev) => prev.filter((d) => d.key !== row.key))
      return
    }
    try {
      const res = await deleteMasterKreditJenisBiaya(row.id)
      message.success(res.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menghapus')
    }
  }

  const onSavePpka = async () => {
    const values = await ppkaForm.validateFields()
    setSavingPpka(true)
    try {
      const res = await updateMasterKreditPpka({
        coaAsetPencadanganId: values.coaAsetPencadanganId ?? null,
        coaBebanPencadanganId: values.coaBebanPencadanganId ?? null,
        coaPendapatanPemulihanId: values.coaPendapatanPemulihanId ?? null,
      })
      setPpka(res.ppka)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan')
    } finally {
      setSavingPpka(false)
    }
  }

  const columns: ColumnsType<JenisDraft> = [
    {
      title: 'Nama biaya',
      dataIndex: 'nama',
      width: 160,
      render: (_, row) => (
        <Input
          value={row.nama}
          placeholder="Contoh: Provisi"
          onChange={(e) => patchDraft(row.key, { nama: e.target.value })}
        />
      ),
    },
    {
      title: 'Pair 1 Debet',
      width: 200,
      render: (_, row) => (
        <Select
          allowClear
          style={{ width: '100%' }}
          options={leafOptions}
          value={row.pair1CoaDebitId ?? undefined}
          onChange={(v) => patchDraft(row.key, { pair1CoaDebitId: v ?? null })}
          placeholder="Leaf"
        />
      ),
    },
    {
      title: 'Pair 1 Kredit',
      width: 200,
      render: (_, row) => (
        <Select
          allowClear
          style={{ width: '100%' }}
          options={leafOptions}
          value={row.pair1CoaCreditId ?? undefined}
          onChange={(v) => patchDraft(row.key, { pair1CoaCreditId: v ?? null })}
          placeholder="Leaf"
        />
      ),
    },
    {
      title: 'Pair 2 (jika amor)',
      width: 280,
      render: (_, row) =>
        row.modeAmor ? (
          <Space direction="vertical" size={4} style={{ width: '100%' }}>
            <Select
              allowClear
              style={{ width: '100%' }}
              options={leafOptions}
              value={row.pair2CoaDebitId ?? undefined}
              onChange={(v) => patchDraft(row.key, { pair2CoaDebitId: v ?? null })}
              placeholder="Pair 2 Debet"
            />
            <Select
              allowClear
              style={{ width: '100%' }}
              options={leafOptions}
              value={row.pair2CoaCreditId ?? undefined}
              onChange={(v) => patchDraft(row.key, { pair2CoaCreditId: v ?? null })}
              placeholder="Pair 2 Kredit"
            />
          </Space>
        ) : (
          <Text type="secondary">—</Text>
        ),
    },
    {
      title: 'Status',
      width: 110,
      render: (_, row) => (
        <Text type="secondary">
          {row.modeAmor ? 'Amor' : 'Langsung'}
          {row.usedFlag ? ' · terpakai' : ''}
        </Text>
      ),
    },
    {
      title: 'Aksi',
      width: 160,
      render: (_, row) => (
        <Space>
          <Button
            type="link"
            size="small"
            loading={savingJenis}
            onClick={() => void onSaveJenisRow(row)}
          >
            Simpan
          </Button>
          <Button type="link" danger size="small" onClick={() => void onDeleteJenis(row)}>
            Hapus
          </Button>
        </Space>
      ),
    },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Master Kredit
      </Title>
      <Paragraph type="secondary">
        Jenis biaya global (Pair 1/2) + Mapping PPKA 3 leaf. Jurnal AUTO = Module 6.3.
      </Paragraph>

      <Title level={5}>Jenis biaya</Title>
      <Table
        size="small"
        rowKey="key"
        pagination={false}
        columns={columns}
        dataSource={drafts}
        style={{ marginBottom: 8 }}
      />
      <Button type="dashed" onClick={onAddJenis} style={{ marginBottom: 24 }}>
        + Tambah biaya
      </Button>

      {ppka && (
        <Alert
          type={ppka.lengkap ? 'success' : 'warning'}
          showIcon
          style={{ marginBottom: 16 }}
          message={
            ppka.lengkap
              ? 'Mapping PPKA lengkap — gate dropping boleh lanjut.'
              : 'Mapping PPKA belum lengkap — Ajukan Dropping akan ditolak: COA Belum diatur'
          }
        />
      )}

      <Title level={5}>Mapping PPKA (fix)</Title>
      <Form form={ppkaForm} layout="vertical" style={{ maxWidth: 480 }}>
        <Form.Item name="coaAsetPencadanganId" label="COA Aset Pencadangan PPKA">
          <Select allowClear options={leafOptions} placeholder="Pilih leaf" />
        </Form.Item>
        <Form.Item name="coaBebanPencadanganId" label="COA Beban Pencadangan PPKA">
          <Select allowClear options={leafOptions} placeholder="Pilih leaf" />
        </Form.Item>
        <Form.Item name="coaPendapatanPemulihanId" label="COA Pendapatan Pemulihan PPKA">
          <Select allowClear options={leafOptions} placeholder="Pilih leaf" />
        </Form.Item>
        <Space>
          <Button type="primary" loading={savingPpka} onClick={() => void onSavePpka()}>
            Simpan PPKA
          </Button>
          <Text type="secondary">Boleh kosong sementara; gate drop wajib ketiga leaf.</Text>
        </Space>
      </Form>
    </div>
  )
}
