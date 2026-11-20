import { useEffect, useMemo, useState } from 'react'
import { App, Button, Card, Image, Input, Space, Tag, Typography, Upload } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import {
  deleteFotoAgunan,
  downloadFotoAgunanPdf,
  getFotoAgunan,
  moveFotoAgunan,
  uploadFotoAgunan,
  type FotoDetail,
  type FotoFileItem,
} from '../../api/bap'

function formatWib(iso: string): string {
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

export function FotoAgunanDetailPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const params = useParams()
  const bapId = Number(params.id)
  const [detail, setDetail] = useState<FotoDetail | null>(null)
  const [loading, setLoading] = useState(false)
  const [folderBaru, setFolderBaru] = useState('')
  const [folderUpload, setFolderUpload] = useState('Mentah')

  const load = async () => {
    setLoading(true)
    try {
      setDetail(await getFotoAgunan(bapId))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat paket Foto Agunan')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (Number.isFinite(bapId)) void load()
  }, [bapId])

  const flat = useMemo(() => {
    if (!detail) return true
    return detail.folders.every((folder) => folder.label.toLowerCase() === 'mentah')
  }, [detail])

  const files = detail?.folders.flatMap((folder) => folder.files) ?? []

  const onMove = (file: FotoFileItem) => {
    let target = file.folder
    modal.confirm({
      title: 'Pindah foto',
      content: (
        <Input
          defaultValue={file.folder}
          placeholder="Nama folder"
          onChange={(event) => {
            target = event.target.value
          }}
        />
      ),
      okText: 'Pindah',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          setDetail(await moveFotoAgunan(bapId, file.id, target.trim()))
          message.success('Foto dipindahkan. Batch dikunci sebagai Final.')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal memindahkan foto')
          throw err
        }
      },
    })
  }

  const onDelete = (file: FotoFileItem) => {
    modal.confirm({
      title: 'Hapus foto?',
      content: `${file.originalName} dihapus dari paket. Status Final tidak kembali ke Mentah.`,
      okText: 'Hapus',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          setDetail(await deleteFotoAgunan(bapId, file.id))
          message.success('Foto dihapus')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menghapus foto')
          throw err
        }
      },
    })
  }

  const renderFile = (file: FotoFileItem) => (
    <Card key={file.id} size="small" style={{ width: 220 }}>
      <Image
        src={`/api/pengajuan/bap/foto/${bapId}/files/${file.id}/content`}
        alt={file.originalName}
        height={140}
        style={{ objectFit: 'cover' }}
      />
      <Typography.Text ellipsis style={{ display: 'block', marginTop: 8 }}>
        {file.originalName}
      </Typography.Text>
      <Space style={{ marginTop: 8 }}>
        <Button size="small" onClick={() => onMove(file)}>
          Pindah
        </Button>
        <Button size="small" danger onClick={() => onDelete(file)}>
          Hapus
        </Button>
      </Space>
    </Card>
  )

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Button type="link" onClick={() => navigate('/pengajuan/bap/foto')} style={{ paddingLeft: 0 }}>
        Kembali ke daftar
      </Button>
      {detail && (
        <>
          <Space wrap>
            <Typography.Title level={4} style={{ margin: 0 }}>
              {detail.namaDebitur}
            </Typography.Title>
            {detail.klasifikasi === 'FINAL' ? <Tag color="green">Final</Tag> : <Tag>Mentah</Tag>}
            {!detail.aktif && <Tag>Nonaktif</Tag>}
          </Space>
          <Typography.Text type="secondary">
            Submit {formatWib(detail.submittedAt)}. Upaya cek ulang {detail.cekUlangUpaya} dari 3.
            Nonaktif paket mengikuti Laporan BAP.
          </Typography.Text>
          <Space wrap>
            <Input
              value={folderUpload}
              onChange={(event) => setFolderUpload(event.target.value)}
              placeholder="Folder tujuan unggah"
              style={{ width: 220 }}
            />
            <Upload
              accept="image/jpeg,image/png"
              showUploadList={false}
              beforeUpload={async (file) => {
                try {
                  setDetail(await uploadFotoAgunan(bapId, file, folderUpload.trim() || 'Mentah'))
                  message.success('Foto ditambahkan')
                } catch (err) {
                  message.error(err instanceof Error ? err.message : 'Gagal menambah foto')
                }
                return false
              }}
            >
              <Button type="primary" loading={loading}>
                Tambah foto
              </Button>
            </Upload>
            <Button
              onClick={() =>
                void downloadFotoAgunanPdf(bapId).catch((err: unknown) => {
                  message.error(err instanceof Error ? err.message : 'Gagal mencetak PDF Foto Agunan')
                })
              }
            >
              Cetak PDF
            </Button>
          </Space>
          <Space.Compact>
            <Input
              value={folderBaru}
              placeholder="Nama folder baru"
              onChange={(event) => setFolderBaru(event.target.value)}
              style={{ width: 220 }}
            />
            <Button
              onClick={() => {
                const name = folderBaru.trim()
                if (!name) {
                  message.warning('Nama folder wajib diisi.')
                  return
                }
                setFolderUpload(name)
                message.info(`Unggah berikutnya masuk ke folder ${name}.`)
              }}
            >
              Pakai folder
            </Button>
          </Space.Compact>
          {flat ? (
            <Space wrap>{files.map(renderFile)}</Space>
          ) : (
            detail.folders.map((folder) => (
              <div key={folder.label}>
                <Typography.Title level={5}>{folder.label}</Typography.Title>
                <Space wrap>{folder.files.map(renderFile)}</Space>
              </div>
            ))
          )}
        </>
      )}
    </Space>
  )
}
