import { ExperimentOutlined } from '@ant-design/icons'
import { App, Alert, Button, Form, Input, InputNumber, Select, Space, Switch, Table, Tag, Typography, Upload } from 'antd'
import { useEffect, useState } from 'react'
import {
  addModelFolder,
  deleteModelFolder,
  getModelAi,
  setFolderCetak,
  trainModel,
  uploadTrainImage,
  type ModelAiPage,
} from '../../api/modelAi'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'

export function ModelAiFotoPage() {
  const { message, modal } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [page, setPage] = useState<ModelAiPage | null>(null)
  const [label, setLabel] = useState('')
  const [source, setSource] = useState('MODEL')
  const [lookback, setLookback] = useState<number | null>(5)

  const load = async () => {
    try {
      setPage(await getModelAi())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Model AI')
    }
  }

  useEffect(() => {
    if (edgeLicensed) void load()
  }, [edgeLicensed])

  const butuhZ = source !== 'MODEL'

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Model AI Foto Agunan' },
      ]}
      title="Model AI Foto Agunan"
      description="Folder latih dan Train PyTorch. Train hanya saat hari CLOSED."
      icon={<ExperimentOutlined />}
    >
      {page && (
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          {!page.trainDiizinkan && (
            <Alert
              type="warning"
              showIcon
              message="Training Model AI hanya boleh setelah EOD dan sebelum SOD (hari CLOSED)."
            />
          )}
          <Typography.Text>
            Model aktif versi {page.modelVersion}. Status train: {page.trainStatus}.
            {page.trainError ? ` ${page.trainError}` : ''}
          </Typography.Text>
          <Space>
            <Input
              value={label}
              placeholder="Nama folder, misalnya Tampak Depan"
              onChange={(event) => setLabel(event.target.value)}
              style={{ width: 280 }}
            />
            <Button
              type="primary"
              onClick={() =>
                void addModelFolder(label.trim())
                  .then(() => {
                    setLabel('')
                    message.success('Folder ditambahkan. Model lama tetap dipakai sampai Train sukses.')
                    return load()
                  })
                  .catch((err: unknown) =>
                    message.error(err instanceof Error ? err.message : 'Gagal menambah folder'),
                  )
              }
            >
              Tambah folder
            </Button>
          </Space>
          <Table
            rowKey="id"
            pagination={false}
            dataSource={page.folders}
            columns={[
              { title: 'Folder', dataIndex: 'label' },
              { title: 'Gambar latih', dataIndex: 'jumlahGambar' },
              {
                title: 'Ikut cetak PDF',
                render: (_, row) => (
                  <Switch
                    checked={row.ikutCetak}
                    onChange={(checked) =>
                      void setFolderCetak(row.id, checked)
                        .then(() => load())
                        .catch((err: unknown) =>
                          message.error(err instanceof Error ? err.message : 'Gagal menyimpan'),
                        )
                    }
                  />
                ),
              },
              {
                title: 'Gambar',
                render: (_, row) => (
                  <Upload
                    accept="image/jpeg,image/png"
                    showUploadList={false}
                    beforeUpload={(file) => {
                      void uploadTrainImage(row.id, file)
                        .then(() => {
                          message.success('Gambar latih ditambahkan')
                          return load()
                        })
                        .catch((err: unknown) =>
                          message.error(err instanceof Error ? err.message : 'Gagal mengunggah'),
                        )
                      return false
                    }}
                  >
                    <Button size="small">Unggah</Button>
                  </Upload>
                ),
              },
              {
                title: '',
                render: (_, row) => (
                  <Button
                    size="small"
                    danger
                    onClick={() =>
                      modal.confirm({
                        title: 'Hapus folder?',
                        content: 'Gambar latih di folder ini ikut terhapus. Model yang sedang dipakai tidak berubah.',
                        okText: 'Hapus',
                        cancelText: 'Batal',
                        okButtonProps: { danger: true },
                        onOk: () => deleteModelFolder(row.id).then(() => load()),
                      })
                    }
                  >
                    Hapus
                  </Button>
                ),
              },
            ]}
          />
          <Form layout="inline">
            <Form.Item label="Sumber Train">
              <Select
                value={source}
                style={{ width: 280 }}
                onChange={setSource}
                options={[
                  { value: 'KEDUANYA', label: 'Folder Model AI dan Foto Agunan' },
                  { value: 'MODEL', label: 'Folder Model AI saja' },
                  { value: 'FOTO', label: 'Foto Agunan saja' },
                ]}
              />
            </Form.Item>
            {butuhZ && (
              <Form.Item label="Z hari kerja">
                <InputNumber min={1} max={60} value={lookback ?? undefined} onChange={setLookback} />
              </Form.Item>
            )}
            <Button
              type="primary"
              disabled={page.trainStatus === 'RUNNING' || !page.trainDiizinkan}
              onClick={() =>
                void trainModel(source, butuhZ ? lookback ?? undefined : undefined)
                  .then(() => {
                    message.success('Train masuk antrean. Hanya jalan saat hari CLOSED.')
                    return load()
                  })
                  .catch((err: unknown) =>
                    message.error(err instanceof Error ? err.message : 'Gagal memulai Train'),
                  )
              }
            >
              Train
            </Button>
          </Form>
          <Tag>Pembagian latih/uji 80/20. Ambang klasifikasi 0,55.</Tag>
        </Space>
      )}
    </SettingPageLayout>
  )
}
