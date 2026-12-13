import { Modal } from 'antd'
import type { ReactNode } from 'react'
import {
  OtorisasiRequestForm,
  type OtorisasiRequestFormProps,
} from './OtorisasiRequestForm'

export type { OtorisasiRequestFormProps, OtorisasiRequestSubmitValues } from './OtorisasiRequestForm'

export type OtorisasiRequestModalProps = OtorisasiRequestFormProps & {
  title: ReactNode
  open: boolean
  onCancel: () => void
  width?: number
  maskClosable?: boolean
  children?: ReactNode
}

/**
 * Shared requester window chrome: Ant Design Modal, footer null, destroyOnClose.
 * children = ringkasan / preview spesifik halaman.
 */
export function OtorisasiRequestModal({
  title,
  open,
  onCancel,
  width,
  maskClosable,
  children,
  ...formProps
}: OtorisasiRequestModalProps) {
  return (
    <Modal
      title={title}
      open={open}
      onCancel={onCancel}
      footer={null}
      destroyOnClose
      width={width}
      maskClosable={maskClosable}
    >
      {children}
      <OtorisasiRequestForm {...formProps} />
    </Modal>
  )
}
