import { useCallback, useEffect, useState } from 'react'
import type { PrintValidasiHeader } from './types'

/**
 * Kesempatan cetak hanya hidup di layar yang baru saja POSTED.
 * Unmount / ganti aksi membuang kesempatan. Tidak ada antrian.
 */
export function usePrintValidasi() {
  const [header, setHeader] = useState<PrintValidasiHeader | null>(null)
  const [modalOpen, setModalOpen] = useState(false)

  const discard = useCallback(() => {
    setHeader(null)
    setModalOpen(false)
  }, [])

  const offer = useCallback((next: PrintValidasiHeader) => {
    setHeader(next)
    setModalOpen(true)
  }, [])

  const onNanti = useCallback(() => {
    setModalOpen(false)
  }, [])

  const reopen = useCallback(() => {
    setModalOpen(true)
  }, [])

  const onPrinted = useCallback(() => {
    setHeader(null)
    setModalOpen(false)
  }, [])

  useEffect(() => {
    return () => {
      setHeader(null)
      setModalOpen(false)
    }
  }, [])

  return {
    header,
    modalOpen,
    canPrint: header != null,
    offer,
    discard,
    onNanti,
    reopen,
    onPrinted,
  }
}
