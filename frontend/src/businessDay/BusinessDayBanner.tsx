import { Alert, Button } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { hasMenu } from '../access/menuCatalog'
import { useBusinessDay } from './BusinessDayContext'

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

/** Banner global saat hari CLOSED — laporan tetap, transaksi diblokir. */
export function BusinessDayBanner() {
  const { isClosed, tanggalSistem, loading } = useBusinessDay()
  const { user } = useAuth()
  const navigate = useNavigate()
  const canSod = hasMenu(user?.menus, 'EOD', Boolean(user?.sa))

  if (loading || !isClosed) return null

  return (
    <Alert
      type="success"
      showIcon
      style={{ marginBottom: 16 }}
      message={`Hari operasional tertutup (tanggal sistem ${formatDateId(tanggalSistem)})`}
      description={
        canSod
          ? 'Transaksi dan proses yang menulis jurnal belum tersedia. Lakukan Start of Day untuk membuka hari.'
          : 'Transaksi dan proses yang menulis jurnal belum tersedia. Hubungi petugas yang memiliki menu End of Day / Start of Day.'
      }
      action={
        canSod ? (
          <Button size="small" type="primary" onClick={() => navigate('/eod')}>
            Start of Day
          </Button>
        ) : undefined
      }
    />
  )
}
