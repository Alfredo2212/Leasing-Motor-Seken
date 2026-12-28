import {
  ApartmentOutlined,
  ArrowRightOutlined,
  BankOutlined,
  CalendarOutlined,
  FileSearchOutlined,
  FundProjectionScreenOutlined,
  InfoCircleOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import type { ReactNode } from 'react'
import { useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

type Tone = 'blue' | 'indigo' | 'amber' | 'teal' | 'slate'

type MasterCard = {
  key: string
  path: string
  title: string
  description: string
  icon: ReactNode
  tone: Tone
  visible: boolean
}

const TONE_CLASS: Record<Tone, string> = {
  blue: styles.toneBlue,
  indigo: styles.toneIndigo,
  amber: styles.toneAmber,
  teal: styles.toneTeal,
  slate: styles.toneSlate,
}

export function MasterHubPage() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<MasterCard[]>(
    () =>
      [
        {
          key: 'operasional',
          path: '/master/operasional',
          title: 'Master Operasional',
          description: 'Hari libur, kalender kerja, dan parameter operasional.',
          icon: <CalendarOutlined />,
          tone: 'teal' as const,
          visible: can('MASTER_OPERASIONAL'),
        },
        {
          key: 'pembukuan',
          path: '/master/pembukuan',
          title: 'Master Pembukuan',
          description: 'Chart of Accounts dan struktur akun buku besar.',
          icon: <BankOutlined />,
          tone: 'indigo' as const,
          visible: can('MASTER_PEMBUKUAN'),
        },
        {
          key: 'transaksi',
          path: '/master/transaksi',
          title: 'Master Transaksi',
          description: 'Titipan Nasabah, Kas, dan tiga induk COA Bank Non Tunai global (Tabungan / Giro / Deposito).',
          icon: <WalletOutlined />,
          tone: 'amber' as const,
          visible: can('MASTER_TRANSAKSI'),
        },
        {
          key: 'kredit',
          path: '/master/kredit',
          title: 'Master Kredit',
          description: 'Produk, auto debet, jadwal, kolektibilitas, pelunasan, peringatan, dan biaya kredit.',
          icon: <ApartmentOutlined />,
          tone: 'blue' as const,
          visible: can('MASTER_KREDIT'),
        },
        {
          key: 'scoring',
          path: '/master/scoring',
          title: 'Parameter Scoring',
          description: 'Bobot indikator 5C, ambang skala, jenis agunan, bobot Rekap 5C, dan nilai default Scoring Kredit.',
          icon: <FundProjectionScreenOutlined />,
          tone: 'indigo' as const,
          visible: can('MASTER_SCORING'),
        },
        {
          key: 'laporan',
          path: '/master/laporan',
          title: 'Master Laporan',
          description: 'Scope cabang laporan TERBATAS per user (SA only).',
          icon: <FileSearchOutlined />,
          tone: 'slate' as const,
          visible: Boolean(user?.sa),
        },
      ].filter((c) => c.visible),
    [user?.menus, user?.sa],
  )

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Master' }]}
      title="Master"
      description="Kelola data master operasional, pembukuan, transaksi, dan kredit"
      icon={<ApartmentOutlined />}
    >
      <div className={styles.grid}>
        {cards.map((card) => (
          <button
            key={card.key}
            type="button"
            className={styles.card}
            onClick={() => navigate(card.path)}
          >
            <div className={styles.cardTop}>
              <span className={`${styles.cardIcon} ${TONE_CLASS[card.tone]}`} aria-hidden>
                {card.icon}
              </span>
              <span className={styles.cardGo} aria-hidden>
                <ArrowRightOutlined />
              </span>
            </div>
            <h3 className={styles.cardTitle}>{card.title}</h3>
            <p className={styles.cardDesc}>{card.description}</p>
          </button>
        ))}
      </div>

      <div className={styles.infoBar}>
        <div>
          <p className={styles.infoBarTitle}>
            <InfoCircleOutlined /> Informasi Master
          </p>
          <ul className={styles.infoMeta}>
            <li>
              Akses diberikan <strong>per grup Master</strong> (Operasional, Pembukuan, Transaksi,
              Kredit)
            </li>
            <li>
              Parent <strong>Master</strong> muncul jika minimal satu grup aktif
            </li>
          </ul>
        </div>
      </div>
    </SettingPageLayout>
  )
}
