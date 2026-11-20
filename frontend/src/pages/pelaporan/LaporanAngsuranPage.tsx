import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Alert, Tabs, Typography } from 'antd'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { CollectionJtoPage } from '../CollectionJtoPage'
import { CollectionKolekPage } from '../CollectionKolekPage'
import { useCabangFilter } from '../../hooks/useCabangFilter'

const { Title, Paragraph, Text } = Typography

type AngsuranTab = 'jto' | 'kolek'

function tabFromUrl(raw: string | null): AngsuranTab {
  return raw === 'kolek' ? 'kolek' : 'jto'
}

/** Laporan Angsuran — tab JTO (per angsuran) + Kolek (per kontrak). */
export function LaporanAngsuranPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const [activeTab, setActiveTab] = useState<AngsuranTab>(
    tabFromUrl(searchParams.get('tab')),
  )

  useEffect(() => {
    setActiveTab(tabFromUrl(searchParams.get('tab')))
  }, [searchParams])

  const onTabChange = (key: string) => {
    const next = key as AngsuranTab
    setActiveTab(next)
    setSearchParams(
      (prev) => {
        const p = new URLSearchParams(prev)
        p.set('tab', next)
        return p
      },
      { replace: true },
    )
  }

  const cabangProps = {
    cabang: cabangFilter.cabang,
    showKolomCabang: cabangFilter.showKolomCabang,
    scopeEmpty: cabangFilter.empty,
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Laporan Angsuran
      </Title>
      <Paragraph type="secondary">
        Pantau jadwal angsuran yang masih berjalan: tab <Text strong>JTO</Text> per angsuran jatuh
        tempo, tab <Text strong>Kolek</Text> per kontrak menurut kolektabilitas.
      </Paragraph>

      {cabangFilter.empty ? (
        <Alert type="warning" showIcon style={{ marginBottom: 16 }} message={cabangFilter.emptyMessage} />
      ) : (
        <div style={{ marginBottom: 16 }}>
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            onChange={(kode) => cabangFilter.setCabang(kode)}
          />
        </div>
      )}

      <Tabs
        activeKey={activeTab}
        onChange={onTabChange}
        items={[
          {
            key: 'jto',
            label: 'JTO',
            children: <CollectionJtoPage embedded {...cabangProps} />,
          },
          {
            key: 'kolek',
            label: 'Kolek',
            children: <CollectionKolekPage embedded {...cabangProps} />,
          },
        ]}
      />
    </div>
  )
}