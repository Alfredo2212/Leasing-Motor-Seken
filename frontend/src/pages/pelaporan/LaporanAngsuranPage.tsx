import { Tabs, Typography } from 'antd'
import { CollectionJtoPage } from '../CollectionJtoPage'
import { CollectionKolekPage } from '../CollectionKolekPage'

const { Title, Paragraph, Text } = Typography

/** Laporan Angsuran — tab JTO (per angsuran) + Kolek (per kontrak). */
export function LaporanAngsuranPage() {
  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Laporan Angsuran
      </Title>
      <Paragraph type="secondary">
        Pantau jadwal angsuran yang masih berjalan: tab <Text strong>JTO</Text> per angsuran jatuh
        tempo, tab <Text strong>Kolek</Text> per kontrak menurut kolektabilitas.
      </Paragraph>

      <Tabs
        defaultActiveKey="jto"
        items={[
          {
            key: 'jto',
            label: 'JTO',
            children: <CollectionJtoPage embedded />,
          },
          {
            key: 'kolek',
            label: 'Kolek',
            children: <CollectionKolekPage embedded />,
          },
        ]}
      />
    </div>
  )
}
