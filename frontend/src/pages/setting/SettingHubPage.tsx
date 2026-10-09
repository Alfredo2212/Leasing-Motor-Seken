import {
  ArrowRightOutlined,
  BgColorsOutlined,
  ColumnHeightOutlined,
  InfoCircleOutlined,
  NumberOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  TeamOutlined,
  UnorderedListOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import type { ReactNode } from 'react'
import { useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { SettingPageLayout } from './SettingPageLayout'
import styles from './SettingPage.module.css'

type Tone = 'blue' | 'indigo' | 'amber' | 'teal' | 'slate'

type SettingCard = {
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

export function SettingHubPage() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const canUser = hasMenu(user?.menus, 'SETTING_USER', user?.sa)
  const canPenomoran = hasMenu(user?.menus, 'SETTING_PENOMORAN', user?.sa)
  const canSistem = hasMenu(user?.menus, 'SETTING_SISTEM', user?.sa)
  const canKolomLaporan = hasMenu(user?.menus, 'SETTING_KOLOM_LAPORAN', user?.sa)

  const cards = useMemo<SettingCard[]>(
    () =>
      [
        {
          key: 'sistem',
          path: '/setting/sistem',
          title: 'Pengaturan Sistem',
          description: 'Atur nama, logo, warna, dan kontak perusahaan untuk tampilan aplikasi.',
          icon: <BgColorsOutlined />,
          tone: 'blue' as const,
          visible: canSistem,
        },
        {
          key: 'users',
          path: '/setting/users',
          title: 'Pengguna & Akses',
          description:
            'Kelola pengguna sistem, profil, status akun, dan informasi login.',
          icon: <TeamOutlined />,
          tone: 'blue' as const,
          visible: canUser,
        },
        {
          key: 'menu',
          path: '/setting/menu',
          title: 'Aktifkan Menu',
          description: 'Atur menu yang boleh diakses tiap user di sidebar aplikasi.',
          icon: <UnorderedListOutlined />,
          tone: 'indigo' as const,
          visible: canUser,
        },
        {
          key: 'hak',
          path: '/setting/hak',
          title: 'Hak Otorisasi',
          description: 'Tetapkan hak memutus otorisasi (dropping, transaksi, reversal, pelunasan).',
          icon: <SafetyCertificateOutlined />,
          tone: 'amber' as const,
          visible: canUser,
        },
        {
          key: 'limit',
          path: '/setting/limit',
          title: 'Limit Transaksi',
          description: 'Atur batas nominal transaksi dan reversal per user sebelum wajib otorisasi.',
          icon: <WalletOutlined />,
          tone: 'teal' as const,
          visible: canUser,
        },
        {
          key: 'penomoran',
          path: '/setting/penomoran',
          title: 'Penomoran',
          description: 'Konfigurasi kode tengah nomor kontrak dan prefix rekening kredit.',
          icon: <NumberOutlined />,
          tone: 'slate' as const,
          visible: canPenomoran,
        },
        {
          key: 'kolom-laporan',
          path: '/setting/kolom-laporan',
          title: 'Kolom Laporan',
          description:
            'Atur kolom yang tampil dan urutannya pada daftar laporan (berlaku untuk seluruh perusahaan).',
          icon: <ColumnHeightOutlined />,
          tone: 'teal' as const,
          visible: canKolomLaporan,
        },
        {
          key: 'keamanan',
          path: '/setting/keamanan/sesi',
          title: 'Keamanan',
          description: 'Atur waktu session autokick dan parameter keamanan sesi login.',
          icon: <SafetyCertificateOutlined />,
          tone: 'indigo' as const,
          visible: canUser,
        },
      ].filter((c) => c.visible),
    [canUser, canPenomoran, canSistem, canKolomLaporan],
  )

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Setting' }]}
      title="Setting"
      description="Kelola konfigurasi sistem sesuai kebutuhan perusahaan"
      icon={<SettingOutlined />}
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
            <InfoCircleOutlined /> Informasi Sistem
          </p>
          <ul className={styles.infoMeta}>
            <li>
              Versi Aplikasi: <strong>v1.0.0</strong>
            </li>
            <li>
              Status Sistem: <span className={styles.statusDot} />
              <strong>Online</strong>
            </li>
          </ul>
        </div>
      </div>
    </SettingPageLayout>
  )
}
