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

type MasterGroupLayoutProps = {
  title: string
  description: string
  icon: ReactNode
  tabs: MasterGroupTab[]
}

export function MasterGroupLayout({ title, description, icon, tabs }: MasterGroupLayoutProps) {
  const location = useLocation()
  const navigate = useNavigate()

  const activeKey =
    tabs.find(
      (t) => location.pathname === t.path || location.pathname.startsWith(`${t.path}/`),
    )?.key ?? tabs[0]?.key

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Master', to: '/master' }, { label: title }]}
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
