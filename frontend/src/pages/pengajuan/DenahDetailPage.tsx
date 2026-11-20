import { EnvironmentOutlined } from '@ant-design/icons'
import { App, Button, Form, Input, Modal, Space, Switch, Typography } from 'antd'
import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  buangDenahMap,
  fetchDenahBlob,
  generateDenah,
  getDenah,
  saveDenahTambahan,
  setDenahSlotAktif,
  type DenahDetail,
  type DenahSlot,
  type DenahTambahan,
} from '../../api/denah'
import { SettingPageLayout } from '../setting/SettingPageLayout'

const { Text, Paragraph } = Typography
const LOKASI_MAX = 250 * 1024

function koordinatTeks(lat: number | null, lng: number | null) {
  if (lat == null || lng == null) return 'Belum ada koordinat'
  return `${lat}, ${lng}`
}

function parseKoordinat(raw: string): { lat: number | null; lng: number | null } {
  const text = raw.trim()
  if (!text) return { lat: null, lng: null }
  const parts = text.split(',').map((part) => part.trim())
  const lat = Number(parts[0])
  const lng = Number(parts[1])
  if (parts.length !== 2 || !Number.isFinite(lat) || !Number.isFinite(lng)) {
    throw new Error('Koordinat harus berformat latitude, longitude.')
  }
  return { lat, lng }
}

export function DenahDetailPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const params = useParams()
  const debiturId = Number(params.debiturId)
  const [detail, setDetail] = useState<DenahDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [editor, setEditor] = useState<DenahTambahan | null | 'baru'>(null)
  const [foto, setFoto] = useState<File | null>(null)
  const [form] = Form.useForm<{ label: string; alamat: string; koordinat: string; aktif: boolean }>()

  const load = async () => {
    const next = await getDenah(debiturId)
    setDetail(next)
  }

  useEffect(() => {
    if (!Number.isFinite(debiturId)) return
    setLoading(true)
    void load()
      .catch((err: unknown) => {
        message.error(err instanceof Error ? err.message : 'Gagal memuat denah')
      })
      .finally(() => setLoading(false))
  }, [debiturId])

  const run = async (work: () => Promise<void>) => {
    setBusy(true)
    try {
      await work()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memproses denah')
    } finally {
      setBusy(false)
    }
  }

  const bukaEditor = (row?: DenahTambahan) => {
    setFoto(null)
    if (!row) {
      form.setFieldsValue({ label: '', alamat: '', koordinat: '', aktif: true })
      setEditor('baru')
      return
    }
    form.setFieldsValue({
      label: row.label,
      alamat: row.alamatTeks ?? '',
      koordinat: row.lat == null || row.lng == null ? '' : `${row.lat}, ${row.lng}`,
      aktif: row.aktif,
    })
    setEditor(row)
  }

  const simpanTambahan = async () => {
    const values = await form.validateFields()
    const koordinat = parseKoordinat(values.koordinat ?? '')
    const saved = await saveDenahTambahan({
      debiturId,
      id: editor && editor !== 'baru' ? editor.id : undefined,
      label: values.label,
      alamatTeks: values.alamat?.trim() || null,
      lat: koordinat.lat,
      lng: koordinat.lng,
      aktif: values.aktif,
      foto,
    })
    setDetail(saved)
    setEditor(null)
    message.success('Alamat tambahan disimpan.')
  }

  const cetak = () =>
    run(async () => {
      const blob = await fetchDenahBlob(`/api/pengajuan/denah/${debiturId}/pdf`)
      const url = URL.createObjectURL(blob)
      window.open(url, '_blank', 'noopener')
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    })

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Denah Lokasi', to: '/pengajuan/denah' },
        { label: detail ? detail.namaLengkap : 'Detail' },
      ]}
      title={detail ? `${detail.cif} — ${detail.namaLengkap}` : 'Denah Lokasi'}
      description="Tiga slot alamat nasabah hanya ditampilkan. Alamat tambahan dikelola di halaman ini."
      icon={<EnvironmentOutlined />}
      actions={
        <Space>
          <Button onClick={() => navigate('/pengajuan/denah')}>Kembali</Button>
          <Button onClick={() => bukaEditor()} disabled={!detail}>
            Alamat tambahan
          </Button>
          <Button
            loading={busy}
            onClick={() =>
              run(async () => {
                const result = await generateDenah(debiturId)
                message.success(result.message)
                await load()
              })
            }
          >
            Generate Map
          </Button>
          <Button type="primary" loading={busy} onClick={cetak}>
            Print Denah Lokasi
          </Button>
        </Space>
      }
    >
      {loading || !detail ? (
        <Text>Memuat denah…</Text>
      ) : (
        <Space direction="vertical" size={16} style={{ width: '100%' }}>
          {detail.slot.map((slot) => (
            <SlotCard
              key={slot.jenis}
              slot={slot}
              debiturId={detail.debiturId}
              busy={busy}
              onAktif={(aktif) =>
                run(async () => {
                  setDetail(await setDenahSlotAktif(detail.debiturId, slot.jenis, aktif))
                })
              }
              onBuang={() => {
                if (slot.titikId == null) return
                modal.confirm({
                  title: 'Buang peta?',
                  content: 'Berkas peta dihapus. Data alamat nasabah tidak berubah.',
                  okText: 'Buang',
                  cancelText: 'Batal',
                  okButtonProps: { danger: true },
                  onOk: () =>
                    run(async () => {
                      setDetail(await buangDenahMap(slot.titikId as number))
                      message.success('Peta dibuang.')
                    }),
                })
              }}
            />
          ))}
          <Typography.Title level={5}>Alamat tambahan</Typography.Title>
          {detail.tambahan.length === 0 ? (
            <Text type="secondary">Belum ada alamat tambahan.</Text>
          ) : (
            detail.tambahan.map((row) => (
              <TambahanCard
                key={row.id}
                row={row}
                busy={busy}
                onEdit={() => bukaEditor(row)}
                onAktif={(aktif) =>
                  run(async () => {
                    setDetail(
                      await saveDenahTambahan({
                        id: row.id,
                        label: row.label,
                        alamatTeks: row.alamatTeks,
                        lat: row.lat,
                        lng: row.lng,
                        aktif,
                      }),
                    )
                  })
                }
                onBuang={() =>
                  modal.confirm({
                    title: 'Buang peta?',
                    content: 'Alamat tambahan tetap ada. Hanya berkas peta yang dihapus.',
                    okText: 'Buang',
                    cancelText: 'Batal',
                    onOk: () =>
                      run(async () => {
                        setDetail(await buangDenahMap(row.id))
                        message.success('Peta dibuang.')
                      }),
                  })
                }
              />
            ))
          )}
        </Space>
      )}

      <Modal
        title={editor === 'baru' ? 'Alamat tambahan' : 'Ubah alamat tambahan'}
        open={editor != null}
        okText="Simpan"
        cancelText="Batal"
        confirmLoading={busy}
        onCancel={() => setEditor(null)}
        onOk={() => {
          void (async () => {
            setBusy(true)
            try {
              await simpanTambahan()
            } catch (err) {
              if (err && typeof err === 'object' && 'errorFields' in err) return
              message.error(err instanceof Error ? err.message : 'Gagal menyimpan alamat tambahan')
            } finally {
              setBusy(false)
            }
          })()
        }}
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item name="label" label="Label" rules={[{ required: true, message: 'Label wajib diisi.' }]}>
            <Input maxLength={160} placeholder="Contoh: Rumah orang tua" />
          </Form.Item>
          <Form.Item name="alamat" label="Alamat (opsional)">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item
            name="koordinat"
            label="Koordinat"
            extra="Wajib saat Generate Map. Contoh: -6.200000, 106.816666"
          >
            <Input placeholder="-6.200000, 106.816666" />
          </Form.Item>
          <Form.Item label="Foto lokasi (maks. 250 KB)">
            <input
              type="file"
              accept="image/jpeg,image/png"
              onChange={(event) => {
                const file = event.target.files?.[0] ?? null
                if (file && file.size > LOKASI_MAX) {
                  message.error('Foto lokasi maksimal 250 KB.')
                  event.target.value = ''
                  setFoto(null)
                  return
                }
                setFoto(file)
              }}
            />
          </Form.Item>
          <Form.Item name="aktif" label="Aktif" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>
    </SettingPageLayout>
  )
}

function SlotCard(props: {
  slot: DenahSlot
  debiturId: number
  busy: boolean
  onAktif: (aktif: boolean) => void
  onBuang: () => void
}) {
  return (
    <div style={{ border: '1px solid #f0f0f0', borderRadius: 8, padding: 16 }}>
      <Space style={{ width: '100%', justifyContent: 'space-between' }}>
        <Text strong>{props.slot.label}</Text>
        <Space>
          <Text>Aktif</Text>
          <Switch checked={props.slot.aktif} disabled={props.busy} onChange={props.onAktif} />
        </Space>
      </Space>
      <Paragraph style={{ marginBottom: 4 }}>{props.slot.alamat || 'Alamat belum diisi di Nasabah.'}</Paragraph>
      <Text type="secondary">{koordinatTeks(props.slot.lat, props.slot.lng)}</Text>
      <div style={{ marginTop: 8 }}>
        <Text>{props.slot.punyaMap ? 'Peta sudah digenerate' : 'Peta belum digenerate'}</Text>
      </div>
      <Preview
        fotoUrl={
          props.slot.punyaFoto
            ? `/api/pengajuan/denah/${props.debiturId}/slot/${props.slot.jenis}/foto`
            : null
        }
        mapUrl={props.slot.punyaMap && props.slot.titikId ? `/api/pengajuan/denah/titik/${props.slot.titikId}/map` : null}
      />
      {props.slot.punyaMap && props.slot.titikId ? (
        <Button size="small" danger disabled={props.busy} onClick={props.onBuang} style={{ marginTop: 8 }}>
          Buang peta
        </Button>
      ) : null}
    </div>
  )
}

function TambahanCard(props: {
  row: DenahTambahan
  busy: boolean
  onEdit: () => void
  onAktif: (aktif: boolean) => void
  onBuang: () => void
}) {
  return (
    <div style={{ border: '1px solid #f0f0f0', borderRadius: 8, padding: 16 }}>
      <Space style={{ width: '100%', justifyContent: 'space-between' }}>
        <Text strong>{props.row.label}</Text>
        <Space>
          <Button size="small" onClick={props.onEdit}>
            Ubah
          </Button>
          <Text>Aktif</Text>
          <Switch checked={props.row.aktif} disabled={props.busy} onChange={props.onAktif} />
        </Space>
      </Space>
      <Paragraph style={{ marginBottom: 4 }}>{props.row.alamatTeks || 'Tanpa teks alamat.'}</Paragraph>
      <Text type="secondary">{koordinatTeks(props.row.lat, props.row.lng)}</Text>
      <div style={{ marginTop: 8 }}>
        <Text>{props.row.punyaMap ? 'Peta sudah digenerate' : 'Peta belum digenerate'}</Text>
      </div>
      <Preview
        fotoUrl={props.row.punyaFoto ? `/api/pengajuan/denah/tambahan/${props.row.id}/foto` : null}
        mapUrl={props.row.punyaMap ? `/api/pengajuan/denah/titik/${props.row.id}/map` : null}
      />
      {props.row.punyaMap ? (
        <Button size="small" danger disabled={props.busy} onClick={props.onBuang} style={{ marginTop: 8 }}>
          Buang peta
        </Button>
      ) : null}
    </div>
  )
}

function Preview(props: { fotoUrl: string | null; mapUrl: string | null }) {
  const [foto, setFoto] = useState<string | null>(null)
  const [peta, setPeta] = useState<string | null>(null)
  useEffect(() => {
    let fotoUrl: string | null = null
    let petaUrl: string | null = null
    let cancel = false
    void (async () => {
      if (props.fotoUrl) {
        try {
          const blob = await fetchDenahBlob(props.fotoUrl)
          if (cancel) return
          fotoUrl = URL.createObjectURL(blob)
          setFoto(fotoUrl)
        } catch {
          if (!cancel) setFoto(null)
        }
      } else setFoto(null)
      if (props.mapUrl) {
        try {
          const blob = await fetchDenahBlob(props.mapUrl)
          if (cancel) return
          petaUrl = URL.createObjectURL(blob)
          setPeta(petaUrl)
        } catch {
          if (!cancel) setPeta(null)
        }
      } else setPeta(null)
    })()
    return () => {
      cancel = true
      if (fotoUrl) URL.revokeObjectURL(fotoUrl)
      if (petaUrl) URL.revokeObjectURL(petaUrl)
    }
  }, [props.fotoUrl, props.mapUrl])
  if (!foto && !peta) return null
  return (
    <Space style={{ marginTop: 8 }} align="start">
      {foto ? <img src={foto} alt="Foto lokasi" style={{ maxWidth: 220, maxHeight: 140 }} /> : null}
      {peta ? <img src={peta} alt="Peta" style={{ maxWidth: 280, maxHeight: 160 }} /> : null}
    </Space>
  )
}
