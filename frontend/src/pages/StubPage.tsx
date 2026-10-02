import { useEffect, useState } from 'react'
import { App, Typography } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import { menuCodeForPath } from '../access/menuCatalog'
import { checkStubAccess } from '../api/users'

const { Title, Paragraph } = Typography

export function StubPage() {
  const { message } = App.useApp()
  const { name } = useParams()
  const navigate = useNavigate()
  const [ready, setReady] = useState(false)
  const title = (name ?? 'Menu stub').split('-').join(' ')
  const path = `/stub/${name ?? ''}`
  const menuCode = menuCodeForPath(path)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      if (!menuCode || menuCode === 'DASHBOARD') {
        if (!cancelled) setReady(true)
        return
      }
      try {
        await checkStubAccess(menuCode)
        if (!cancelled) setReady(true)
      } catch (err) {
        const text = err instanceof Error ? err.message : 'Akses menu ditolak'
        message.error(text)
        navigate('/', { replace: true })
      }
    })()
    return () => {
      cancelled = true
    }
  }, [menuCode, navigate, message])

  if (!ready) {
    return <Paragraph type="secondary">Memeriksa akses menu…</Paragraph>
  }

  return (
    <div>
      <Title level={4}>{title}</Title>
      <Paragraph type="secondary">
        Halaman stub — belum diimplementasi (Section berikutnya).
        {menuCode ? ` Menu: ${menuCode}` : ''}
      </Paragraph>
    </div>
  )
}
