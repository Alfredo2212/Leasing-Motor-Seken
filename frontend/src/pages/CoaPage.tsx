import { useEffect, useMemo, useState, type Key } from 'react'
import {
  Alert,
  Button,
  Checkbox,
  Form,
  Input,
  Space,
  Tag,
  Tree,
  Typography,
  message,
} from 'antd'
import type { DataNode } from 'antd/es/tree'
import {
  createCoa,
  deleteCoa,
  listCoaTree,
  suggestChildKode,
  updateCoa,
  type CoaNode,
} from '../api/coa'

const { Title, Paragraph, Text } = Typography

function badgeFor(node: CoaNode) {
  const tags = []
  if (node.rootLocked) tags.push(<Tag key="lock">Terkunci</Tag>)
  if (node.level === 5) tags.push(<Tag key="leaf" color="blue">Leaf</Tag>)
  else if (node.level >= 2) tags.push(<Tag key="hdr">Header</Tag>)
  if (node.usedFlag) tags.push(<Tag key="used" color="orange">Terpakai</Tag>)
  if (node.amortisasi) tags.push(<Tag key="amor" color="purple">Amortisasi</Tag>)
  return tags
}

function buildPath(nodes: CoaNode[], selected: CoaNode | null): string {
  if (!selected) return '—'
  const byId = new Map(nodes.map((n) => [n.id, n]))
  const parts: string[] = []
  let cur: CoaNode | undefined = selected
  while (cur) {
    parts.unshift(cur.kode)
    cur = cur.parentId != null ? byId.get(cur.parentId) : undefined
  }
  return parts.join(' → ')
}

export function CoaPage() {
  const [nodes, setNodes] = useState<CoaNode[]>([])
  const [loading, setLoading] = useState(false)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const selected = useMemo(
    () => nodes.find((n) => n.id === selectedId) ?? null,
    [nodes, selectedId],
  )

  const load = async (keepSelection = true) => {
    setLoading(true)
    try {
      const data = await listCoaTree()
      setNodes(data)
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
      keterangan: selected.keterangan ?? '',
      amortisasi: selected.amortisasi,
    })
  }, [selected, form])

  const treeData: DataNode[] = useMemo(() => {
    const byParent = new Map<number | null, CoaNode[]>()
    for (const n of nodes) {
      const key = n.parentId
      if (!byParent.has(key)) byParent.set(key, [])
      byParent.get(key)!.push(n)
    }
    for (const list of byParent.values()) {
      list.sort((a, b) => a.kode.localeCompare(b.kode))
    }
    const walk = (parentId: number | null): DataNode[] =>
      (byParent.get(parentId) ?? []).map((n) => ({
        key: String(n.id),
        title: `${n.kode} — ${n.nama}`,
        children: walk(n.id),
      }))
    return walk(null)
  }, [nodes])

  const onSelect = (keys: Key[]) => {
    if (keys.length === 0) {
      setSelectedId(null)
      return
    }
    setSelectedId(Number(keys[0]))
  }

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

  const onAddChild = async () => {
    if (!selected) {
      message.warning('Pilih akun induk terlebih dahulu.')
      return
    }
    if (selected.level >= 5) {
      message.warning('Leaf (level 5) tidak dapat memiliki anak.')
      return
    }
    try {
      setSaving(true)
      const suggest = await suggestChildKode(selected.id)
      const nama = window.prompt(`Nama anak COA (kode usulan ${suggest.suggestedKode}):`)
      if (nama == null || nama.trim() === '') {
        return
      }
      const res = await createCoa({
        parentId: selected.id,
        kode: suggest.suggestedKode,
        nama: nama.trim(),
        keterangan: null,
        amortisasi: false,
      })
      message.success(res.message)
      await load(true)
      setSelectedId(res.coa.id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menambah COA')
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async () => {
    if (!selected) return
    if (selected.rootLocked) {
      message.error('Root COA terkunci dan tidak dapat dihapus.')
      return
    }
    if (selected.usedFlag) {
      message.error('COA sudah pernah dipakai, tidak dapat dihapus')
      return
    }
    if (!window.confirm(`Hapus COA ${selected.kode} — ${selected.nama}?`)) return
    try {
      setSaving(true)
      const res = await deleteCoa(selected.id)
      message.success(res.message)
      setSelectedId(null)
      await load(false)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menghapus COA')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Chart of Account
      </Title>
      <Paragraph type="secondary">
        Pohon 5 level. Hanya leaf (level 5) postable di mapping. Root terkunci.
      </Paragraph>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="Root tidak dapat dihapus / diubah kode & nama. Amortisasi di parent (L2–L4) mewarisi ke anak."
      />

      <div style={{ display: 'flex', gap: 16, alignItems: 'flex-start' }}>
        <div style={{ flex: '0 0 42%', minWidth: 280 }}>
          <Text strong>Pohon COA</Text>
          <div
            style={{
              marginTop: 8,
              border: '1px solid #d9d9d9',
              padding: 8,
              maxHeight: 520,
              overflow: 'auto',
            }}
          >
            <Tree
              treeData={treeData}
              selectedKeys={selectedId != null ? [String(selectedId)] : []}
              onSelect={onSelect}
              defaultExpandAll
              showLine
            />
            {loading ? <Text type="secondary">Memuat…</Text> : null}
          </div>
        </div>

        <div style={{ flex: 1, minWidth: 280 }}>
          <Text strong>Detail</Text>
          {!selected ? (
            <Paragraph type="secondary" style={{ marginTop: 8 }}>
              Pilih akun di pohon untuk melihat / mengubah.
            </Paragraph>
          ) : (
            <div style={{ marginTop: 8 }}>
              <div style={{ marginBottom: 8 }}>{badgeFor(selected)}</div>
              <Paragraph type="secondary" style={{ marginBottom: 12 }}>
                Path: {buildPath(nodes, selected)}
              </Paragraph>
              <Form form={form} layout="vertical">
                <Form.Item label="Kode" name="kode">
                  <Input disabled />
                </Form.Item>
                <Form.Item
                  label="Nama"
                  name="nama"
                  rules={[{ required: true, message: 'Nama wajib diisi' }]}
                >
                  <Input disabled={selected.rootLocked} maxLength={128} />
                </Form.Item>
                <Form.Item label="Keterangan" name="keterangan">
                  <Input.TextArea rows={2} maxLength={255} />
                </Form.Item>
                {selected.level >= 2 && selected.level <= 4 ? (
                  <Form.Item name="amortisasi" valuePropName="checked">
                    <Checkbox>Amortisasi (mewarisi ke semua anak)</Checkbox>
                  </Form.Item>
                ) : null}
                {selected.level === 5 && selected.amortisasi ? (
                  <Paragraph type="secondary">Leaf ini mewarisi flag Amortisasi dari induk.</Paragraph>
                ) : null}
              </Form>
              <Space wrap>
                <Button type="primary" onClick={() => void onSave()} loading={saving}>
                  Simpan
                </Button>
                <Button
                  onClick={() => void onAddChild()}
                  disabled={selected.level >= 5}
                  loading={saving}
                >
                  Tambah Anak
                </Button>
                <Button
                  danger
                  onClick={() => void onDelete()}
                  disabled={selected.rootLocked || selected.usedFlag}
                  loading={saving}
                >
                  Hapus
                </Button>
              </Space>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
