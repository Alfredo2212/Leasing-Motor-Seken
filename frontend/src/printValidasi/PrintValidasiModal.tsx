import { App, Button, Modal, Typography } from 'antd'
import { formatPrintValidasiLines, printValidasiHeader } from './printValidasiHeader'
import type { PrintValidasiHeader } from './types'

const { Paragraph, Text } = Typography

type Props = {
  open: boolean
  header: PrintValidasiHeader | null
  onNanti: () => void
  onPrinted: () => void
}

export function PrintValidasiModal({ open, header, onNanti, onPrinted }: Props) {
  const { message } = App.useApp()
  const lines = header ? formatPrintValidasiLines(header) : null

  const onCetak = () => {
    if (!header) {
      message.error('Header cetak validasi tidak tersedia.')
      return
    }
    void (async () => {
      try {
        await printValidasiHeader(header)
        onPrinted()
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal mencetak header validasi.')
      }
    })()
  }

  return (
    <Modal
      title="Cetak validasi"
      open={open}
      onCancel={onNanti}
      destroyOnClose
      footer={[
        <Button key="nanti" onClick={onNanti}>
          Nanti
        </Button>,
        <Button key="cetak" type="primary" onClick={onCetak}>
          Cetak
        </Button>,
      ]}
    >
      <Paragraph>
        Transaksi berhasil diposting. Masukkan kertas 1/2 A4, lalu cetak header transaksi.
      </Paragraph>
      {lines && (
        <div
          style={{
            fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace',
            fontSize: 13,
            lineHeight: 1.5,
            whiteSpace: 'pre-wrap',
          }}
        >
          <div>
            <Text>{lines.line1}</Text>
          </div>
          <div>
            <Text>{lines.line2}</Text>
          </div>
        </div>
      )}
    </Modal>
  )
}
