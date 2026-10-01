import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { Alert, Button, Typography } from 'antd'
import shared from './NominatifKredit.module.css'
import styles from './LaporanLabaRugi.module.css'

const { Title, Paragraph } = Typography

const SECTION_LABEL: Record<string, string> = {
  pendapatan: 'Pendapatan',
  beban: 'Beban',
}

/**
 * Stub Layer 2 — rincian penuh menyusul di Phase 3.
 * Route sudah terdaftar agar navigasi dari Layer 1 tidak 404.
 */
export function LaporanLabaRugiDetailPage() {
  const navigate = useNavigate()
  const { section } = useParams<{ section: string }>()
  const [searchParams] = useSearchParams()

  const label = section ? (SECTION_LABEL[section] ?? section) : '—'
  const qs = searchParams.toString()
  const backTo = qs ? `/pelaporan/laba-rugi?${qs}` : '/pelaporan/laba-rugi'

  return (
    <div className={shared.page}>
      <div className={shared.header}>
        <div>
          <Button type="link" onClick={() => navigate(backTo)} style={{ paddingLeft: 0 }}>
            ← Kembali ke ringkasan
          </Button>
          <Title level={3} className={shared.title}>
            Rincian {label}
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0 }}>
            Detail pohon COA untuk seksi ini akan tersedia pada tahap berikutnya.
          </Paragraph>
        </div>
      </div>

      <div className={styles.placeholderBox}>
        <Alert
          type="info"
          showIcon
          message="Rincian menyusul"
          description={`Halaman detail ${label.toLowerCase()} belum diisi. Kembali ke ringkasan untuk melihat Layer 1.`}
        />
      </div>
    </div>
  )
}
