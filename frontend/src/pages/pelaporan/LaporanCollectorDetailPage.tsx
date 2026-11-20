import { useEffect, useState } from 'react'
import { App, Button, Space, Typography } from 'antd'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import {
  collectorFotoUrl,
  exportLaporanCollectorDetailPdf,
  getLaporanCollector,
  type LaporanCollectorDetail,
} from '../../api/laporanCollector'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import { SolutionOutlined } from '@ant-design/icons'

function formatWib(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

function jenisLabel(jenis: string): string {
  if (jenis === 'TELEPON') return 'Telepon'
  if (jenis === 'KUNJUNGAN') return 'Kunjungan'
  if (jenis === 'SP') return 'SP'
  return jenis
}

export function LaporanCollectorDetailPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const { cif } = useParams()
  const backHref = (() => {
    const qs = searchParams.toString()
    return qs ? `/pelaporan/collector?${qs}` : '/pelaporan/collector'
  })()
  const [detail, setDetail] = useState<LaporanCollectorDetail | null>(null)

  useEffect(() => {
    if (!cif) return
    void getLaporanCollector(cif)
      .then(setDetail)
      .catch((err) => {
        message.error(err instanceof Error ? err.message : 'Gagal memuat detail Collector')
      })
  }, [cif])

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pelaporan', to: '/pelaporan' },
        { label: 'Laporan Collector', to: '/pelaporan/collector' },
        { label: cif ?? 'Detail' },
      ]}
      title={detail ? `${detail.nama} (${detail.cif})` : 'Laporan Collector'}
      description="Semua feedback CIF, terbaru di atas. Data immutable."
      icon={<SolutionOutlined />}
    >
      <Space style={{ marginBottom: 16 }}>
        <Button onClick={() => navigate(backHref)}>Kembali</Button>
        {cif ? (
          <Button onClick={() => void exportLaporanCollectorDetailPdf(cif)}>PDF detail</Button>
        ) : null}
      </Space>
      {!detail ? (
        <Typography.Paragraph>Memuat…</Typography.Paragraph>
      ) : (
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          {detail.items.map((item) => (
            <div
              key={item.id}
              style={{
                background: '#fff',
                border: '1px solid #e5e7eb',
                padding: 16,
                borderRadius: 8,
              }}
            >
              <Typography.Text strong>
                {jenisLabel(item.jenis)} · {formatWib(item.submittedAt)} · {item.submitterName}
              </Typography.Text>
              <Typography.Paragraph style={{ marginTop: 8 }}>{item.keterangan}</Typography.Paragraph>
              {item.hasFoto ? (
                <img
                  src={collectorFotoUrl(item.id)}
                  alt="Foto feedback"
                  style={{ maxWidth: 280, display: 'block' }}
                />
              ) : null}
            </div>
          ))}
        </Space>
      )}
    </SettingPageLayout>
  )
}
