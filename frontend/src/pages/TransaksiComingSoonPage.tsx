import { Alert, Typography } from 'antd'

const { Title, Paragraph } = Typography

/** Placeholder menu Transaksi yang belum diimplementasi penuh. */
export function TransaksiComingSoonPage({ title }: { title: string }) {
  return (
    <div>
      <Title level={4}>{title}</Title>
      <Paragraph type="secondary">Menu sudah tersedia di akses; transaksi penuh menyusul.</Paragraph>
      <Alert
        type="info"
        showIcon
        message="Fitur ini belum aktif"
        description="Selesaikan dulu Master Titipan Nasabah, mapping Setoran/Penarikan, lalu transaksi Setoran → Penarikan → Pemindahbukuan. Pendapatan dan Biaya menyusul."
      />
    </div>
  )
}
