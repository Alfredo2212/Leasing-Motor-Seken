import { useEffect, useState } from 'react'
import { Alert, Button, Form, Select, Space, Typography, message } from 'antd'
import {
  getMasterKreditPpka,
  getMasterKreditStub,
  listCoaLeaves,
  updateMasterKreditPpka,
  type CoaNode,
  type MasterKreditPpka,
} from '../api/coa'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  coaAsetPencadanganId?: number | null
  coaBebanPencadanganId?: number | null
  coaPendapatanPemulihanId?: number | null
}

export function MasterKreditPage() {
  const [info, setInfo] = useState('Jenis biaya Pair 1/2 = Module 6')
  const [ppka, setPpka] = useState<MasterKreditPpka | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    try {
      const [stub, mapping, leafList] = await Promise.all([
        getMasterKreditStub(),
        getMasterKreditPpka(),
        listCoaLeaves(),
      ])
      setInfo(stub.message)
      setPpka(mapping)
      setLeaves(leafList)
      form.setFieldsValue({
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
    label: `${l.kode} — ${l.nama}`,
  }))

  const onSave = async () => {
    const values = await form.validateFields()
    setSaving(true)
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
      setSaving(false)
    }
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Master Kredit
      </Title>
      <Paragraph type="secondary">
        Skeleton Section 3.2: blok Mapping PPKA (3 leaf). Jenis biaya Pair 1/2 = Module 6.
      </Paragraph>
      <Alert type="info" showIcon message={info} style={{ marginBottom: 16 }} />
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
      <Form form={form} layout="vertical" style={{ maxWidth: 480 }}>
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
          <Button type="primary" loading={saving} onClick={() => void onSave()}>
            Simpan
          </Button>
          <Text type="secondary">Boleh kosong sementara; gate drop wajib ketiga leaf.</Text>
        </Space>
      </Form>
    </div>
  )
}
