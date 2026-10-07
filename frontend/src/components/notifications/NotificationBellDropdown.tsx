import { BellOutlined } from '@ant-design/icons'
import { Badge, Button, Dropdown, Spin } from 'antd'
import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import type { MeNotificationItem, MeNotificationSeverity } from '../../api/notifications'
import { useNotificationFeed } from '../../notifications/NotificationFeedContext'
import styles from './NotificationBellDropdown.module.css'

function severityRowClass(severity: MeNotificationSeverity): string {
  switch (severity) {
    case 'warning':
      return styles.rowWarning
    case 'error':
      return styles.rowError
    default:
      return styles.rowInfo
  }
}

function NotificationRow({
  item,
  onCta,
}: {
  item: MeNotificationItem
  onCta: (path: string) => void
}) {
  return (
    <div className={`${styles.row} ${severityRowClass(item.severity)}`}>
      {item.title?.trim() ? <p className={styles.title}>{item.title}</p> : null}
      <p className={styles.message}>{item.message}</p>
      <div className={styles.rowActions}>
        <Button type="primary" size="small" onClick={() => onCta(item.ctaPath)}>
          {item.ctaLabel}
        </Button>
      </div>
    </div>
  )
}

export function NotificationBellDropdown() {
  const navigate = useNavigate()
  const { items, loading, loadNotifications } = useNotificationFeed()
  const [open, setOpen] = useState(false)

  const badgeCount = items.length

  const panel = useMemo(
    () => (
      <div className={styles.panel}>
        <div className={styles.panelHeader}>Notifikasi</div>
        <div className={styles.panelBody}>
          {loading && items.length === 0 ? (
            <div className={styles.empty}>
              <Spin size="small" />
            </div>
          ) : items.length === 0 ? (
            <div className={styles.empty}>Tidak ada notifikasi</div>
          ) : (
            items.map((item) => (
              <NotificationRow
                key={item.code}
                item={item}
                onCta={(path) => {
                  setOpen(false)
                  navigate(path)
                }}
              />
            ))
          )}
        </div>
      </div>
    ),
    [items, loading, navigate],
  )

  return (
    <Dropdown
      open={open}
      onOpenChange={(next) => {
        setOpen(next)
        if (next) {
          void loadNotifications()
        }
      }}
      trigger={['click']}
      placement="bottomRight"
      dropdownRender={() => panel}
    >
      <Badge count={badgeCount} size="small" offset={[-2, 4]}>
        <button type="button" className={styles.bellBtn} aria-label="Notifikasi">
          <BellOutlined />
        </button>
      </Badge>
    </Dropdown>
  )
}
