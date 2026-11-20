import type { ReactNode } from 'react'
import { Tabs } from 'antd'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from './MasterGroupLayout.module.css'

export type MasterGroupTab = {
  key: string
  path: string
  label: string
}

type Crumb = {
  label: string
  to?: string
}

type MasterGroupLayoutProps = {
  title: string
  description: string
  icon: ReactNode
  tabs: MasterGroupTab[]
  /** Defaults to Dashboard → Master → title */
  crumbs?: Crumb[]
}

export function MasterGroupLayout({
  title,
  description,
  icon,
  tabs,
  crumbs,
}: MasterGroupLayoutProps) {
  const location = useLocation()
  const navigate = useNavigate()

  const activeKey =
    tabs
      .filter(
        (t) => location.pathname === t.path || location.pathname.startsWith(`${t.path}/`),
      )
      .sort((a, b) => b.path.length - a.path.length)[0]?.key ?? tabs[0]?.key

  const resolvedCrumbs =
    crumbs ??
    ([{ label: 'Dashboard', to: '/' }, { label: 'Master', to: '/master' }, { label: title }] as Crumb[])

  return (
    <SettingPageLayout
      crumbs={resolvedCrumbs}
      title={title}
      description={description}
      icon={icon}
    >
      <div className={styles.tabsWrap}>
        <Tabs
          activeKey={activeKey}
          onChange={(key) => {
            const tab = tabs.find((t) => t.key === key)
            if (tab) {
              navigate({ pathname: tab.path, search: location.search })
            }
          }}
          items={tabs.map((t) => ({ key: t.key, label: t.label }))}
        />
      </div>
      <div className={styles.outlet}>
        <Outlet />
      </div>
    </SettingPageLayout>
  )
}
