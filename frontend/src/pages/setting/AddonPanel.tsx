import { UploadOutlined } from '@ant-design/icons'
import { App, Button, Card, Divider, Empty, Input, Space, Tag, Typography, Upload } from 'antd'
import { useState } from 'react'
import {
  aktifkanAddon,
  MAKS_UKURAN_PAKET,
  pasangAddon,
  type AddonHasil,
  type AddonRingkasan,
} from '../../api/addon'

const { Text, Paragraph } = Typography

function fmtWaktu(iso: string): string {
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

export function AddonPanel({
  data,
  onChange,
}: {
  data: AddonRingkasan
  onChange: (next: AddonRingkasan) => Promise<void>
}) {
  const { message } = App.useApp()
  const [token, setToken] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [busy, setBusy] = useState<'lisensi' | 'paket' | null>(null)

  const jalankan = async (
    jenis: 'lisensi' | 'paket',
    aksi: () => Promise<AddonHasil>,
    sukses: () => void,
  ) => {
    setBusy(jenis)
    try {
      const hasil = await aksi()
      sukses()
      message.success(hasil.pesan)
      await onChange(hasil.ringkasan)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memproses add-on.')
    } finally {
      setBusy(null)
    }
  }

  const onAktifkan = () => {
    const trimmed = token.trim()
    if (!trimmed) {
      message.warning('Masukkan token lisensi.')
      return
    }
    void jalankan(
      'lisensi',
      () => aktifkanAddon(trimmed),
      () => setToken(''),
    )
  }

  const onPilih = (f: File) => {
    if (!f.name.toLowerCase().endsWith('.zip')) {
      message.warning('Pilih file paket add-on berformat .zip.')
    } else if (f.size > MAKS_UKURAN_PAKET) {
      message.warning('Ukuran paket add-on maksimal 5 MB.')
    } else {
      setFile(f)
    }
    return Upload.LIST_IGNORE
  }

  const onPasang = () => {
    if (!file) {
      message.warning('Pilih file paket add-on terlebih dahulu.')
      return
    }
    void jalankan(
      'paket',
      () => pasangAddon(file),
      () => setFile(null),
    )
  }

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      {data.paket.length === 0 ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Belum ada add-on di komputer ini." />
      ) : (
        data.paket.map((p) => (
          <Card
            key={p.nama}
            size="small"
            title={p.nama}
            extra={p.versi ? <Tag color="blue">Versi {p.versi}</Tag> : <Tag>Belum dipasang</Tag>}
          >
            <Space direction="vertical" size={6}>
              <Text type="secondary">
                {p.diaktifkanPada
                  ? `Lisensi diaktifkan ${fmtWaktu(p.diaktifkanPada)}`
                  : 'Lisensi belum aktif di komputer ini'}
              </Text>
              {p.dipasangPada ? (
                <Text type="secondary">
                  Paket dipasang {fmtWaktu(p.dipasangPada)}
                  {p.dipasangOleh ? ` oleh ${p.dipasangOleh}` : ''}
                </Text>
              ) : null}
              {p.fitur.map((f) => (
                <div key={f.kode}>
                  <Text strong style={{ marginRight: 8 }}>
                    {f.label}
                  </Text>
                  <Tag color={f.aktif ? 'green' : 'orange'}>{f.aktif ? 'Aktif' : 'Tidak aktif'}</Tag>
                  {f.alasan ? <Text type="secondary">{f.alasan}</Text> : null}
                </div>
              ))}
            </Space>
          </Card>
        ))
      )}

      {data.bolehKelola ? (
        <div>
          <Divider orientation="left" plain>
            1. Aktifkan lisensi
          </Divider>
          <Space direction="vertical" size={12} style={{ width: '100%' }}>
            <Paragraph type="secondary" style={{ marginBottom: 0 }}>
              Tempel token lisensi modul (kind=MODULE) untuk komputer ini. Token yang lebih baru untuk
              paket yang sama akan menggantikan daftar fiturnya.
            </Paragraph>
            <Input.TextArea
              rows={4}
              value={token}
              onChange={(e) => setToken(e.target.value)}
              placeholder="Tempel token lisensi modul di sini"
              disabled={busy !== null}
            />
            <Button
              type="primary"
              onClick={onAktifkan}
              loading={busy === 'lisensi'}
              disabled={busy === 'paket'}
            >
              Aktifkan
            </Button>
          </Space>

          <Divider orientation="left" plain>
            2. Pasang paket
          </Divider>
          <Space direction="vertical" size={12} style={{ width: '100%' }}>
            <Paragraph type="secondary" style={{ marginBottom: 0 }}>
              Unggah file Xentrix-addon-*.zip (maksimal 5 MB) tanpa diekstrak. Pembaruan paket tidak
              menghapus data yang sudah disimpan.
            </Paragraph>
            <Space wrap>
              <Upload accept=".zip" showUploadList={false} beforeUpload={onPilih} disabled={busy !== null}>
                <Button icon={<UploadOutlined />} disabled={busy !== null}>
                  Pilih file
                </Button>
              </Upload>
              <Text type={file ? undefined : 'secondary'}>{file ? file.name : 'Belum ada file dipilih'}</Text>
              <Button
                type="primary"
                onClick={onPasang}
                loading={busy === 'paket'}
                disabled={!file || busy === 'lisensi'}
              >
                Pasang
              </Button>
            </Space>
          </Space>
        </div>
      ) : (
        <Text type="secondary">Hanya superadmin yang dapat mengelola add-on.</Text>
      )}
    </Space>
  )
}
