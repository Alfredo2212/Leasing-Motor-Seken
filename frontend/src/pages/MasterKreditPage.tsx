import { useEffect, useState } from 'react'
import { Alert, Typography, message } from 'antd'
import { getMasterKreditStub } from '../api/coa'

const { Title, Paragraph } = Typography

export function MasterKreditPage() {
  const [info, setInfo] = useState<string>('Segera dilengkapi di Module 6')

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const res = await getMasterKreditStub()
        if (!cancelled) setInfo(res.message)
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat')
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Master Kredit
      </Title>
      <Paragraph type="secondary">
        Mapping global jenis biaya kredit, Pair 1/2 amortisasi, dan blok PPKA (3 leaf). Detail di
        Module 6.
      </Paragraph>
      <Alert type="info" showIcon message={info} />
    </div>
  )
}
