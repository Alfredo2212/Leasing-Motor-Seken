import { FilePdfOutlined, QuestionCircleOutlined } from '@ant-design/icons'
import { App, Button, Spin } from 'antd'
import { useMemo, useState } from 'react'
import { Navigate, useNavigate, useParams } from 'react-router-dom'
import { getHelpGuide, listVisibleGuides } from '../../bantuan/catalog'
import { exportGuidePdf } from '../../bantuan/exportGuidePdf'
import { GuideBody } from '../../bantuan/GuideBody'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from './BantuanPage.module.css'

export function BantuanGuidePage() {
  const { message } = App.useApp()
  const { guideId } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const { activeModules, loading } = useBranding()
  const [exporting, setExporting] = useState(false)

  const visible = useMemo(
    () => listVisibleGuides(user?.menus, user?.sa, activeModules),
    [user?.menus, user?.sa, activeModules],
  )
  const guide = guideId ? getHelpGuide(guideId) : undefined
  const allowed = Boolean(guide && visible.some((g) => g.id === guide.id))

  if (!guideId) {
    return <Navigate to="/bantuan" replace />
  }
  // Wait for the license status before redirecting away from an add-on guide.
  if (guide?.addonModule && loading) {
    return (
      <div style={{ padding: 48, textAlign: 'center' }}>
        <Spin />
      </div>
    )
  }
  if (!guide || !allowed) {
    return <Navigate to="/bantuan" replace />
  }

  const onExport = async () => {
    setExporting(true)
    try {
      await exportGuidePdf(guide)
      message.success('PDF panduan diunduh')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengekspor PDF')
    } finally {
      setExporting(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Bantuan', to: '/bantuan' },
        { label: guide.title },
      ]}
      title={guide.title}
      description={guide.summary}
      icon={<QuestionCircleOutlined />}
      actions={
        <Button
          type="primary"
          icon={<FilePdfOutlined />}
          loading={exporting}
          onClick={() => void onExport()}
        >
          Unduh PDF
        </Button>
      }
    >
      <div className={styles.panel}>
        <div className={styles.toc}>
          {guide.sections.map((s) => (
            <button
              key={s.id}
              type="button"
              className={styles.tocLink}
              onClick={() => {
                document.getElementById(s.id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
              }}
            >
              {s.title}
            </button>
          ))}
          <Button type="link" onClick={() => navigate('/bantuan')}>
            ← Kembali ke daftar
          </Button>
        </div>
        <GuideBody sections={guide.sections} />
      </div>
    </SettingPageLayout>
  )
}
