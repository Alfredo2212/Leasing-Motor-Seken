import { WarningOutlined } from '@ant-design/icons'
import { App, Button, Checkbox, Input, Modal } from 'antd'
import { useId, useState } from 'react'
import {
  RESTORE_CONFIRM_TOKEN,
  isRestoreConfirmEnabled,
  type RestoreTarget,
} from '../../backup/restoreConfirm'
import styles from './RestoreConfirmModal.module.css'

const COPY: Record<
  RestoreTarget,
  { title: string; message: string; checkbox: string; okText: string }
> = {
  database: {
    title: 'Konfirmasi restore database',
    message:
      'Seluruh database akan diganti dengan isi file dump, termasuk lisensi dan hari kerja. Setelah berhasil, sesi berakhir dan Anda harus login kembali.',
    checkbox: 'Saya memahami seluruh data database akan diganti.',
    okText: 'Restore database',
  },
  uploads: {
    title: 'Konfirmasi restore uploads',
    message:
      'File unggahan nasabah, agunan, avatar, dan perusahaan akan diganti. Database tidak diubah.',
    checkbox: 'Saya memahami file unggahan yang ada akan diganti.',
    okText: 'Restore uploads',
  },
}

export type RestoreConfirmSectionProps = {
  target: RestoreTarget
  /** Nama file yang akan diunggah, bila sudah dipilih. */
  filename?: string | null
  confirmLoading?: boolean
  onConfirm: () => void | Promise<void>
  /** Jika diisi, tombol Batal ditampilkan. */
  onCancel?: () => void
}

export type RestoreConfirmModalProps = Omit<RestoreConfirmSectionProps, 'onCancel'> & {
  open: boolean
  onCancel: () => void
}

/**
 * Kotak centang + ketik persis RESTORE + tombol bahaya.
 * Dipakai di dalam modal atau langsung di halaman.
 * Kesalahan dari `onConfirm` ditampilkan lewat `App.useApp().message`.
 */
export function RestoreConfirmSection({
  target,
  filename,
  confirmLoading = false,
  onConfirm,
  onCancel,
}: RestoreConfirmSectionProps) {
  const { message } = App.useApp()
  const inputId = useId()
  const [acknowledged, setAcknowledged] = useState(false)
  const [typed, setTyped] = useState('')
  const copy = COPY[target]
  const canConfirm = isRestoreConfirmEnabled(acknowledged, typed)
  const fileLabel = filename?.trim() ?? ''

  async function handleConfirm() {
    if (!isRestoreConfirmEnabled(acknowledged, typed) || confirmLoading) {
      message.warning('Centang persetujuan dan ketik persis RESTORE untuk melanjutkan.')
      return
    }
    try {
      await onConfirm()
    } catch (err) {
      message.error(err instanceof Error && err.message.trim() ? err.message : 'Restore gagal.')
    }
  }

  return (
    <div>
      <div className={styles.iconTile} aria-hidden="true">
        <WarningOutlined />
      </div>
      <h2 className={styles.title}>{copy.title}</h2>
      <p className={styles.message}>{copy.message}</p>
      {fileLabel ? (
        <p className={styles.file}>
          <span className={styles.fileLabel}>File</span>
          {fileLabel}
        </p>
      ) : null}
      <div className={styles.fields}>
        <Checkbox
          checked={acknowledged}
          disabled={confirmLoading}
          onChange={(event) => setAcknowledged(event.target.checked)}
        >
          {copy.checkbox}
        </Checkbox>
        <div>
          <label className={styles.tokenLabel} htmlFor={inputId}>
            Ketik {RESTORE_CONFIRM_TOKEN}
          </label>
          <Input
            id={inputId}
            value={typed}
            disabled={confirmLoading}
            placeholder={RESTORE_CONFIRM_TOKEN}
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            maxLength={16}
            onChange={(event) => setTyped(event.target.value)}
            onPressEnter={() => {
              if (canConfirm && !confirmLoading) {
                void handleConfirm()
              }
            }}
          />
          <p className={styles.tokenHint}>Huruf harus persis {RESTORE_CONFIRM_TOKEN}, tanpa spasi.</p>
        </div>
      </div>
      <div className={styles.actions}>
        {onCancel ? (
          <Button htmlType="button" disabled={confirmLoading} onClick={onCancel}>
            Batal
          </Button>
        ) : null}
        <Button
          htmlType="button"
          type="primary"
          danger
          disabled={!canConfirm}
          loading={confirmLoading}
          onClick={() => {
            void handleConfirm()
          }}
        >
          {copy.okText}
        </Button>
      </div>
    </div>
  )
}

/** Dialog konfirmasi restore. Tidak memakai API statis `Modal.confirm` / `message`. */
export function RestoreConfirmModal({
  open,
  onCancel,
  confirmLoading = false,
  ...section
}: RestoreConfirmModalProps) {
  function handleCancel() {
    if (confirmLoading) return
    onCancel()
  }

  return (
    <Modal
      open={open}
      title={null}
      centered
      width={520}
      destroyOnClose
      maskClosable={false}
      keyboard={!confirmLoading}
      closable={confirmLoading ? false : { 'aria-label': 'Tutup' }}
      onCancel={handleCancel}
      footer={null}
      classNames={{
        content: styles.content,
        body: styles.body,
      }}
      styles={{
        content: {
          background: '#fff',
          borderRadius: 16,
        },
      }}
    >
      <RestoreConfirmSection
        {...section}
        confirmLoading={confirmLoading}
        onCancel={handleCancel}
      />
    </Modal>
  )
}
