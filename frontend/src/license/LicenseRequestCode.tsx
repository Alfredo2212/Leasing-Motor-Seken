import { App } from 'antd'
import styles from './LicenseRequestCode.module.css'

type LicenseRequestCodeProps = {
  code: string | null | undefined
}

/** Kode permintaan lisensi. Klik menyalin bentuk bertanda pisah. */
export function LicenseRequestCode({ code }: LicenseRequestCodeProps) {
  const { message } = App.useApp()
  const value = code?.trim() ?? ''

  const copy = async () => {
    if (!value) {
      return
    }
    try {
      await navigator.clipboard.writeText(value)
      message.success('Kode permintaan disalin')
    } catch {
      message.error('Gagal menyalin kode permintaan')
    }
  }

  return (
    <div className={styles.field}>
      <div className={styles.label}>Permintaan kode lisensi</div>
      <button
        type="button"
        className={styles.code}
        onClick={() => void copy()}
        disabled={!value}
        aria-label="Salin permintaan kode lisensi"
      >
        {value || '—'}
      </button>
    </div>
  )
}
