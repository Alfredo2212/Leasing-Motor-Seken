import { QuestionCircleOutlined, RightOutlined } from '@ant-design/icons'
import { useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { listVisibleGuides } from '../../bantuan/catalog'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from './BantuanPage.module.css'

export function BantuanHubPage() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const { activeModules } = useBranding()
  const guides = useMemo(
    () => listVisibleGuides(user?.menus, user?.sa, activeModules),
    [user?.menus, user?.sa, activeModules],
  )

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Bantuan' }]}
      title="Pusat Bantuan"
      description="Panduan singkat per halaman menu. Hanya menampilkan modul yang dapat Anda akses."
      icon={<QuestionCircleOutlined />}
    >
      <div className={styles.panel}>
        {guides.length === 0 ? (
          <p className={styles.emptyHint}>Belum ada panduan yang tersedia untuk akun Anda.</p>
        ) : (
          <div className={styles.hubList}>
            {guides.map((g) => (
              <button
                key={g.id}
                type="button"
                className={styles.hubItem}
                onClick={() => navigate(`/bantuan/${g.id}`)}
              >
                <div>
                  <p className={styles.hubItemTitle}>{g.title}</p>
                  <p className={styles.hubItemSummary}>{g.summary}</p>
                </div>
                <div className={styles.hubItemMeta}>
                  {g.route} <RightOutlined />
                </div>
              </button>
            ))}
          </div>
        )}
      </div>
    </SettingPageLayout>
  )
}
