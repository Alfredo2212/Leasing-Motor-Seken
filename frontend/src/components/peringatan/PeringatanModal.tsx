import { WarningOutlined } from '@ant-design/icons'
import { Button, Modal } from 'antd'
import styles from './PeringatanModal.module.css'

export type PeringatanModalProps = {
  open: boolean
  title: string
  message: string
  facts?: { label: string; value: string }[]
  okText?: string
  cancelText?: string
  confirmLoading?: boolean
  onConfirm: () => void
  onCancel: () => void
}

export function PeringatanModal({
  open,
  title,
  message,
  facts,
  okText = 'Lanjutkan',
  cancelText = 'Batal',
  confirmLoading = false,
  onConfirm,
  onCancel,
}: PeringatanModalProps) {
  const factRows = facts ?? []

  return (
    <Modal
      open={open}
      title={null}
      centered
      width={480}
      destroyOnClose
      maskClosable={false}
      keyboard
      closable={{ 'aria-label': 'Tutup' }}
      onCancel={onCancel}
      footer={
        <div className={styles.footer}>
          <Button htmlType="button" onClick={onCancel}>
            {cancelText}
          </Button>
          <Button
            htmlType="button"
            type="primary"
            loading={confirmLoading}
            onClick={onConfirm}
          >
            {okText}
          </Button>
        </div>
      }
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
      <div className={styles.iconTile} aria-hidden="true">
        <WarningOutlined />
      </div>
      <h2 className={styles.title}>{title}</h2>
      <p className={styles.message}>{message}</p>
      {factRows.length > 0 ? (
        <dl className={styles.facts}>
          {factRows.map((fact, index) => (
            <div key={`${index}-${fact.label}`} className={styles.fact}>
              <dt className={styles.factLabel}>{fact.label}</dt>
              <dd className={styles.factValue}>{fact.value}</dd>
            </div>
          ))}
        </dl>
      ) : null}
    </Modal>
  )
}
