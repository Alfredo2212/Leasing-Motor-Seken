import { useEffect, useState } from 'react'
import { Alert, Typography, message } from 'antd'
import { getMasterTellerStub } from '../api/coa'

const { Title, Paragraph } = Typography

export function MasterTellerPage() {
  const [info, setInfo] = useState<string>('Segera dilengkapi di Module 6')

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const res = await getMasterTellerStub()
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
        Master — Master Teller
      </Title>
      <Paragraph type="secondary">
        Mapping COA per user untuk setoran TUNAI/TRANSFER dan pelunasan (Pokok / Bunga / Penalty /
        Denda).
      </Paragraph>
      <Alert type="info" showIcon message={info} />
    </div>
  )
}
