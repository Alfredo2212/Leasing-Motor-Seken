import { Typography } from 'antd'
import styles from '../setting/SettingPage.module.css'

export function MasterLainnyaOtorisasiEmailPage() {
  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
      <Typography.Paragraph>Pengaturan email otorisasi menyusul.</Typography.Paragraph>
    </div>
  )
}
