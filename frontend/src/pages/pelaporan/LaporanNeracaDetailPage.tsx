import { Link, useParams, useSearchParams } from 'react-router-dom'
import { Alert, Button, Typography } from 'antd'
import shared from './NominatifKredit.module.css'
import styles from './LaporanNeraca.module.css'

const { Title, Paragraph, Text } = Typography

const SECTION_LABEL: Record<string, string> = {
  aset: 'Aset',
  kewajiban: 'Kewajiban',
  modal: 'Modal',
}

/**
 * Placeholder Layer 2 — rute sudah aktif agar navigasi dari header Layer 1 berfungsi.
 * Tree COA penuh dikerjakan di Phase C.
 */
export function LaporanNeracaDetailPage() {
  const { section } = useParams<{ section: string }>()
  const [searchParams] = useSearchParams()
  const periode = searchParams.get('periode')
  const pembanding = searchParams.get('pembanding')

  const sectionKey = (section ?? '').toLowerCase()
  const sectionLabel = SECTION_LABEL[sectionKey] ?? section ?? '—'

  const backQs = new URLSearchParams()
  if (periode) backQs.set('periode', periode)
  if (pembanding) backQs.set('pembanding', pembanding)
  const backTo = `/pelaporan/neraca${backQs.toString() ? `?${backQs.toString()}` : ''}`

  return (
    <div className={shared.page}>
      <div className={shared.header}>
        <div>
          <Title level={3} className={shared.title}>
            Laporan Neraca — {sectionLabel}
          </Title>
          <p className={shared.subtitle}>
            Rincian hierarki akun (Layer 2) untuk seksi {sectionLabel}.
          </p>
        </div>
        <Link to={backTo}>
          <Button>Kembali ke ringkasan</Button>
        </Link>
      </div>

      <div className={styles.placeholderBox}>
        <Alert
          type="info"
          showIcon
          message="Layer 2 belum diimplementasi (Phase C)"
          description={
            <div>
              <Paragraph style={{ marginBottom: 8 }}>
                Halaman ini adalah placeholder. Pohon COA aktif (L2→L5) akan ditampilkan di fase
                berikutnya.
              </Paragraph>
              <Text type="secondary">
                Seksi: <Text code>{sectionKey || '—'}</Text>
                {periode ? (
                  <>
                    {' '}
                    · Periode: <Text code>{periode}</Text>
                  </>
                ) : null}
                {pembanding ? (
                  <>
                    {' '}
                    · Pembanding: <Text code>{pembanding}</Text>
                  </>
                ) : null}
              </Text>
            </div>
          }
        />
      </div>
    </div>
  )
}
