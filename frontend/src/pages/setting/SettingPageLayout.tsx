import dayjs from 'dayjs'
import 'dayjs/locale/id'
import type { ReactNode } from 'react'
import { Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import styles from './SettingPage.module.css'

dayjs.locale('id')

const { Title } = Typography

type Crumb = {
  label: string
  to?: string
}

type SettingPageLayoutProps = {
  crumbs: Crumb[]
  title: string
  description: string
  icon: ReactNode
  actions?: ReactNode
  children: ReactNode
  showDate?: boolean
}

export function SettingPageLayout({
  crumbs,
  title,
  description,
  icon,
  actions,
  children,
  showDate = true,
}: SettingPageLayoutProps) {
  const navigate = useNavigate()
  const now = dayjs()

  return (
    <div className={styles.page}>
      <div className={styles.crumbRow}>
        <p className={styles.crumb}>
          {crumbs.map((c, i) => (
            <span key={`${c.label}-${i}`}>
              {i > 0 ? <span className={styles.crumbSep}>›</span> : null}
              {c.to ? (
                <button type="button" className={styles.crumbLink} onClick={() => navigate(c.to!)}>
                  {c.label}
                </button>
              ) : (
                <span className={styles.crumbCurrent}>{c.label}</span>
              )}
            </span>
          ))}
        </p>
        {showDate ? (
          <p className={styles.pageDate}>
            {now.format('dddd, D MMMM YYYY')} | {now.format('HH:mm')} WIB
          </p>
        ) : null}
      </div>

      <div className={styles.pageHeader}>
        <div className={styles.pageIcon} aria-hidden>
          {icon}
        </div>
        <div>
          <Title level={3} className={styles.pageTitle}>
            {title}
          </Title>
          <p className={styles.pageDesc}>{description}</p>
        </div>
        {actions ? <div className={styles.headerActions}>{actions}</div> : null}
      </div>

      {children}
    </div>
  )
}
