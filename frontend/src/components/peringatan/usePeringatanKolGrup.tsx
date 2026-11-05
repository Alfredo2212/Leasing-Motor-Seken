import { useRef, useState } from 'react'
import { App } from 'antd'
import { cekPeringatanKolGrup, type PeringatanKolGrup } from '../../api/kredit'
import { PeringatanModal } from './PeringatanModal'

const JUDUL = 'KOL grup nasabah'

type DialogState = {
  open: boolean
  message: string
  facts: { label: string; value: string }[]
}

const TUTUP: DialogState = { open: false, message: '', facts: [] }

function teksFakta(value: string | null | undefined): string {
  const text = value?.trim()
  return text ? text : '—'
}

function faktaKol(check: PeringatanKolGrup): { label: string; value: string }[] {
  return [
    { label: 'CIF', value: teksFakta(check.cif) },
    { label: 'Nama', value: teksFakta(check.nama) },
    { label: 'KOL', value: check.kol == null ? '—' : String(check.kol) },
  ]
}

function pesanKol(kol: number | null): string {
  const n = kol == null ? '—' : String(kol)
  return `Nasabah ini di KOL ${n} sekarang. Apakah Anda yakin untuk melanjutkan?`
}

/**
 * Dialog KOL grup sebelum dropping. Sakelar mati atau KOL 1: lanjut tanpa dialog.
 * Batal hanya menutup dialog dan tidak memanggil aksi.
 */
export function usePeringatanKolGrup() {
  const { message } = App.useApp()
  const [dialog, setDialog] = useState<DialogState>(TUTUP)
  const [confirming, setConfirming] = useState(false)
  const openRef = useRef(false)
  const confirmingRef = useRef(false)
  const inFlightRef = useRef(false)
  const lanjutRef = useRef<(() => Promise<void>) | null>(null)

  const batal = () => {
    if (confirmingRef.current) return
    lanjutRef.current = null
    openRef.current = false
    setDialog(TUTUP)
  }

  const lanjutkan = async () => {
    const lanjut = lanjutRef.current
    if (!lanjut || confirmingRef.current) return
    confirmingRef.current = true
    setConfirming(true)
    try {
      await lanjut()
    } finally {
      lanjutRef.current = null
      openRef.current = false
      confirmingRef.current = false
      setConfirming(false)
      setDialog(TUTUP)
    }
  }

  const denganPeringatan = async (loanId: number, lanjut: () => Promise<void>) => {
    if (openRef.current || confirmingRef.current || inFlightRef.current) return
    inFlightRef.current = true
    let lanjutSekarang = false
    try {
      const check = await cekPeringatanKolGrup(loanId)
      if (check.perluPeringatan) {
        lanjutRef.current = lanjut
        openRef.current = true
        setDialog({
          open: true,
          message: pesanKol(check.kol),
          facts: faktaKol(check),
        })
        return
      }
      lanjutSekarang = true
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memeriksa peringatan KOL grup')
      return
    } finally {
      inFlightRef.current = false
    }
    if (lanjutSekarang) {
      await lanjut()
    }
  }

  const modal = (
    <PeringatanModal
      open={dialog.open}
      title={JUDUL}
      message={dialog.message}
      facts={dialog.facts}
      confirmLoading={confirming}
      onConfirm={() => void lanjutkan()}
      onCancel={batal}
    />
  )

  return { denganPeringatan, modal, terbuka: dialog.open }
}
