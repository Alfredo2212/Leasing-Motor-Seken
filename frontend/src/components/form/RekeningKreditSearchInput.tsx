import { useState } from 'react'
import { App, Button, Input, List, Modal } from 'antd'
import { lookupKredit, type KreditListItem } from '../../api/kredit'

function dash(v: string | null | undefined): string {
  const t = v?.trim()
  return t ? t : '—'
}

export function formatRekeningKreditRow(item: {
  nomorRekeningKredit?: string | null
  debtorNama?: string | null
  debtorCif?: string | null
}): string {
  return `${dash(item.nomorRekeningKredit)} — ${dash(item.debtorNama)} (CIF ${dash(item.debtorCif)})`
}

export type RekeningKreditSearchInputProps = {
  value?: string
  onChange?: (norek: string) => void
  /** Dipanggil setelah 1 hasil auto-select atau user pilih dari modal. */
  onPicked: (item: KreditListItem) => void | Promise<void>
  /** Loading lookup detail di parent (tombol Cari). */
  loading?: boolean
  disabled?: boolean
  placeholder?: string
  /** Default true — teller transaksi. Agunan boleh false. */
  activeOnly?: boolean
}

/**
 * Input + Cari: cari partial norek/nama/CIF → 0 warning, 1 auto-pick, >1 modal pilih.
 */
export function RekeningKreditSearchInput({
  value,
  onChange,
  onPicked,
  loading = false,
  disabled = false,
  placeholder = 'Cari no. rekening / nama / CIF',
  activeOnly = true,
}: RekeningKreditSearchInputProps) {
  const { message } = App.useApp()
  const [searching, setSearching] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [candidates, setCandidates] = useState<KreditListItem[]>([])

  const busy = searching || loading

  const pick = async (item: KreditListItem) => {
    const norek = item.nomorRekeningKredit?.trim() ?? ''
    onChange?.(norek)
    setModalOpen(false)
    setCandidates([])
    await onPicked(item)
  }

  const doSearch = async () => {
    const q = (value ?? '').trim()
    if (!q) {
      message.warning('Masukkan no. rekening, nama, atau CIF')
      return
    }
    setSearching(true)
    try {
      const list = await lookupKredit(q, { activeOnly })
      if (list.length === 0) {
        message.warning('Rekening tidak ditemukan')
        return
      }
      if (list.length === 1) {
        await pick(list[0]!)
        return
      }
      setCandidates(list)
      setModalOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mencari rekening')
    } finally {
      setSearching(false)
    }
  }

  return (
    <>
      <Input
        value={value}
        disabled={disabled}
        placeholder={placeholder}
        onChange={(e) => onChange?.(e.target.value)}
        onPressEnter={() => void doSearch()}
        addonAfter={
          <Button
            type="link"
            loading={busy}
            disabled={disabled}
            onClick={() => void doSearch()}
            style={{ padding: 0 }}
          >
            Cari
          </Button>
        }
      />

      <Modal
        title="Pilih rekening kredit"
        open={modalOpen}
        onCancel={() => {
          setModalOpen(false)
          setCandidates([])
        }}
        footer={null}
        destroyOnClose
      >
        <List
          size="small"
          dataSource={candidates}
          renderItem={(item) => (
            <List.Item
              style={{ cursor: 'pointer' }}
              onClick={() => void pick(item)}
              actions={[
                <Button
                  key="pilih"
                  type="link"
                  size="small"
                  onClick={(e) => {
                    e.stopPropagation()
                    void pick(item)
                  }}
                >
                  Pilih
                </Button>,
              ]}
            >
              {formatRekeningKreditRow(item)}
            </List.Item>
          )}
        />
      </Modal>
    </>
  )
}
