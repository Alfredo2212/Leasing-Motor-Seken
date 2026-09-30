import { Alert, Typography } from 'antd'

const { Title, Paragraph } = Typography

/** Placeholder laporan Pelaporan yang belum diimplementasi penuh. */
export function LaporanComingSoonPage({
  title,
  description,
}: {
  title: string
  description?: string
}) {
  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        {title}
      </Title>
      <Paragraph type="secondary">
        {description ??
          'Menu sudah tersedia di akses; isi laporan lengkap akan dikerjakan bertahap (UI + backend).'}
      </Paragraph>
      <Alert
        type="info"
        showIcon
        message="Laporan belum aktif"
        description="Halaman ini masih placeholder. Kirim screenshot / spesifikasi kolom filter agar bisa diimplementasikan."
      />
    </div>
  )
}
