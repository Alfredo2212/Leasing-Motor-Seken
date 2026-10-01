import { Button, Typography } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import styles from './NominatifKredit.module.css'

const { Title, Paragraph } = Typography

/**
 * Stub Layer 2 — isi detail (data nasabah, rekening, mutasi, export) di Phase berikutnya.
 */
export function LaporanNasabahDetailPage() {
  const navigate = useNavigate()
  const { debiturId } = useParams<{ debiturId: string }>()

  return (
    <div className={styles.page}>
      <Button type="link" style={{ paddingInline: 0 }} onClick={() => navigate('/pelaporan/nasabah')}>
        ← Kembali ke Laporan Nasabah
      </Button>
      <Title level={3} className={styles.title}>
        Detail Nasabah
      </Title>
      <Paragraph type="secondary">
        Detail segera tersedia. ID debitur: {debiturId ?? '—'}.
      </Paragraph>
    </div>
  )
}
