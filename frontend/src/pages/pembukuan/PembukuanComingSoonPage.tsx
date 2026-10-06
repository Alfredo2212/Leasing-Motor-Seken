import { Alert, Typography } from 'antd'

const { Title, Paragraph } = Typography

/** Placeholder menu Pembukuan Inventaris / BDD — transaksi penuh di phase berikutnya. */
export function PembukuanComingSoonPage({ title }: { title: string }) {
  return (
    <div>
      <Title level={4}>{title}</Title>
      <Paragraph type="secondary">
        Menu sudah tersedia di akses; transaksi penuh menyusul setelah Master Pembukuan Inventaris /
        BDD lengkap.
      </Paragraph>
      <Alert
        type="info"
        showIcon
        message="Fitur ini belum aktif"
        description="Atur induk COA di Master Pembukuan → Inventaris / BDD terlebih dahulu. Form transaksi, preview jadwal, otorisasi, dan jurnal akan menyusul."
      />
    </div>
  )
}
