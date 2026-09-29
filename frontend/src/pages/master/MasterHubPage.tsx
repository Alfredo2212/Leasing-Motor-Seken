import {
  ApartmentOutlined,
  ArrowRightOutlined,
  BankOutlined,
  CalendarOutlined,
  ClockCircleOutlined,
  ClusterOutlined,
  InfoCircleOutlined,
  PercentageOutlined,
  AppstoreOutlined,
  ScheduleOutlined,
  ThunderboltOutlined,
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
          key: 'auto-debet',
          path: '/master/auto-debet',
          title: 'Pengaturan Auto Debet',
          description: 'Thresh denda harian dan mode perhitungan denda otomatis.',
          icon: <ThunderboltOutlined />,
          tone: 'amber' as const,
          visible: can('MASTER_AUTO_DEBET'),
        },
        {
          key: 'jadwal-kredit',
          path: '/master/jadwal-kredit',
          title: 'Pengaturan Jadwal Kredit',
          description: 'Mode JTO dan cara hitung tunggakan terhadap hari libur.',
          icon: <ScheduleOutlined />,
          tone: 'blue' as const,
          visible: can('MASTER_JADWAL_KREDIT'),
        },
        {
          key: 'hari-libur',
          path: '/master/hari-libur',
          title: 'Pengaturan Hari Libur',
          description: 'Libur mingguan, tanggal libur tambahan, dan override hari masuk.',
          icon: <CalendarOutlined />,
          tone: 'teal' as const,
          visible: can('MASTER_HARI_LIBUR'),
        },
        {
          key: 'kolektibilitas',
          path: '/master/kolektibilitas',
          title: 'Pengaturan Kolektibilitas',
          description: 'Band hari KOL1–5, persen PPKA, dan urutan pemotongan P/B/D.',
          icon: <ClusterOutlined />,
          tone: 'indigo' as const,
          visible: can('MASTER_KOLEKTIBILITAS'),
        },
        {
          key: 'pelunasan',
          path: '/master/pelunasan',
          title: 'Pengaturan Pelunasan Dipercepat',
          description: 'Mode bunga dan penalty default untuk pelunasan dipercepat.',
          icon: <PercentageOutlined />,
          tone: 'slate' as const,
          visible: can('MASTER_PELUNASAN'),
        },
        {
          key: 'produk',
          path: '/master/produk',
          title: 'Produk',
          description: 'Kelola daftar produk pembiayaan yang tersedia di sistem.',
          icon: <AppstoreOutlined />,
          tone: 'blue' as const,
          visible: can('MASTER_PRODUK'),
        },
        {
          key: 'coa',
          path: '/master/coa',
          title: 'Chart of Account',
          description: 'Susun struktur akun buku besar hingga level leaf.',
          icon: <BankOutlined />,
          tone: 'indigo' as const,
          visible: can('MASTER_COA'),
        },
        {
          key: 'teller',
          path: '/master/teller',
          title: 'COA Teller',
          description: 'Mapping COA setoran/reversal per user teller.',
          icon: <WalletOutlined />,
          tone: 'teal' as const,
          visible: can('MASTER_TELLER'),
        },
        {
          key: 'kredit',
          path: '/master/kredit',
          title: 'COA Biaya Kredit',
          description: 'Mapping COA PPKA dan jenis biaya kredit.',
          icon: <ClockCircleOutlined />,
          tone: 'amber' as const,
          visible: can('MASTER_KREDIT'),
        },
      ].filter((c) => c.visible),
    [user?.menus, user?.sa],
  )

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Master' }]}
      title="Master"
      description="Kelola parameter kredit, produk, dan mapping akun sesuai kebutuhan perusahaan"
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
              Akses diberikan <strong>per kartu / menu</strong>
            </li>
            <li>
              Parent <strong>Master</strong> muncul jika minimal satu kartu aktif
            </li>
          </ul>
        </div>
      </div>
    </SettingPageLayout>
  )
}
