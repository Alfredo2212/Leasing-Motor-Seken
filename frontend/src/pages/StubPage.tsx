import { Typography } from 'antd'
import { useParams } from 'react-router-dom'

const { Title, Paragraph } = Typography

export function StubPage() {
  const { name } = useParams()
  const title = (name ?? 'Menu stub').split('-').join(' ')

  return (
    <div>
      <Title level={4}>{title}</Title>
      <Paragraph type="secondary">Halaman stub — belum diimplementasi (Section berikutnya).</Paragraph>
    </div>
  )
}
