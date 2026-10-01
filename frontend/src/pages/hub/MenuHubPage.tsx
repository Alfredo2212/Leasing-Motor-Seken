import { ArrowRightOutlined, InfoCircleOutlined } from '@ant-design/icons'
import type { ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

export type HubTone = 'blue' | 'indigo' | 'amber' | 'teal' | 'slate'

export type HubCard = {
  key: string
  path: string
  title: string
  description: string
  icon: ReactNode
  tone: HubTone
}

const TONE_CLASS: Record<HubTone, string> = {
  blue: styles.toneBlue,
  indigo: styles.toneIndigo,
  amber: styles.toneAmber,
  teal: styles.toneTeal,
  slate: styles.toneSlate,
}

type MenuHubPageProps = {
  crumbs: { label: string; to?: string }[]
  title: string
  description: string
  icon: ReactNode
  cards: HubCard[]
  infoTitle: string
  infoItems: ReactNode[]
}

export function MenuHubPage({
  crumbs,
  title,
  description,
  icon,
  cards,
  infoTitle,
  infoItems,
}: MenuHubPageProps) {
  const navigate = useNavigate()

  return (
    <SettingPageLayout crumbs={crumbs} title={title} description={description} icon={icon}>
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
            <InfoCircleOutlined /> {infoTitle}
          </p>
          <ul className={styles.infoMeta}>
            {infoItems.map((item, idx) => (
              <li key={idx}>{item}</li>
            ))}
          </ul>
        </div>
      </div>
    </SettingPageLayout>
  )
}
