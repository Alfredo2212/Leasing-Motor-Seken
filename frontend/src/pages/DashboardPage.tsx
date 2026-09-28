import { Typography } from 'antd'

const { Title, Paragraph } = Typography

export function DashboardPage() {
  return (
    <div>
      <Title level={3}>Dashboard</Title>
      <Paragraph>
        Selamat datang di <strong>MotoKredit</strong>. Notebook kosong — tanpa KPI / chart / tabel.
      </Paragraph>
    </div>
  )
}
