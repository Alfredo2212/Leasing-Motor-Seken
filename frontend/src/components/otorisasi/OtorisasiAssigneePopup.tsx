import { App } from 'antd'
import { useCallback, useEffect, useRef, useState } from 'react'
import {
  getOtorisasiDetail,
  listPending,
  type OtorisasiDetail,
  type OtorisasiListItem,
  type OtorisasiMutation,
} from '../../api/otorisasi'
import { useAuth } from '../../auth/AuthContext'
import { OtorisasiAssigneeModal } from './OtorisasiAssigneeModal'
import type { PutusanAksi } from './OtorisasiPutusanForm'

/**
 * Polling interval for assignee-side otorisasi popup.
 * TODO(blueprint §14.2 #8): replace/augment with WebSocket when realtime channel is chosen.
 */
const POLL_MS = 7_000

const VANISHED_MSG = 'Permintaan otorisasi sudah tidak menunggu.'

/**
 * Host: polls pending otorisasi while authenticated, filters assignee-only,
 * and drives the shared modal (stack → detail + putusan). Mount once in AppShell.
 * Opens automatically after login when assignee has MENUNGGU items (first poll tick).
 */
export function OtorisasiAssigneePopup() {
  const { user } = useAuth()
  const { message } = App.useApp()
  const userId = user?.id ?? null

  const [assigneeItems, setAssigneeItems] = useState<OtorisasiListItem[]>([])
  const [dismissedIds, setDismissedIds] = useState<Set<number>>(() => new Set())
  const [uiOpen, setUiOpen] = useState(false)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)

  const dismissedRef = useRef(dismissedIds)
  dismissedRef.current = dismissedIds

  const selectedIdRef = useRef(selectedId)
  selectedIdRef.current = selectedId

  const printHoldIdRef = useRef<number | null>(null)

  // Reset session dismissal when user changes (login/logout).
  useEffect(() => {
    setDismissedIds(new Set())
    setUiOpen(false)
    setSelectedId(null)
    setDetail(null)
    setAssigneeItems([])
    printHoldIdRef.current = null
  }, [userId])

  const applyPollResult = useCallback(
    (rows: OtorisasiListItem[], opts?: { afterPutusanId?: number; silentVanish?: boolean }) => {
      if (userId == null) return
      const mine = rows.filter((r) => r.assigneeUserId === userId && r.status === 'MENUNGGU')
      setAssigneeItems(mine)

      const liveIds = new Set(mine.map((r) => r.id))
      // Drop dismissed entries that are no longer pending for this user.
      setDismissedIds((prev) => {
        let changed = false
        const next = new Set<number>()
        for (const id of prev) {
          if (liveIds.has(id)) next.add(id)
          else changed = true
        }
        return changed || next.size !== prev.size ? next : prev
      })

      const holdId = printHoldIdRef.current
      if (holdId != null) {
        setUiOpen(true)
        setSelectedId(holdId)
        return
      }

      const afterId = opts?.afterPutusanId
      const viewingId = selectedIdRef.current

      // Viewing an id that vanished remotely (otor langsung / cabut / putusan lain).
      const vanishedRemotely =
        viewingId != null &&
        !liveIds.has(viewingId) &&
        afterId !== viewingId &&
        !opts?.silentVanish

      if (vanishedRemotely) {
        message.info(VANISHED_MSG)
      }

      if (afterId != null || vanishedRemotely) {
        setSelectedId(null)
        setDetail(null)
      }

      const visible = mine.filter((r) => !dismissedRef.current.has(r.id))
      if (visible.length === 0) {
        setUiOpen(false)
        setSelectedId(null)
        setDetail(null)
        return
      }

      // New undismissed id(s) → ensure modal is shown (incl. post-login Dashboard land).
      setUiOpen(true)

      // If selected detail no longer in live list, return to stack.
      setSelectedId((cur) => {
        if (cur != null && !liveIds.has(cur)) return null
        if (afterId != null) return null
        return cur
      })
    },
    [userId, message],
  )

  const refreshPending = useCallback(
    async (opts?: { afterPutusanId?: number; silentVanish?: boolean }) => {
      if (userId == null) return
      try {
        const rows = await listPending()
        applyPollResult(rows, opts)
      } catch {
        // Silent on background refresh failure.
      }
    },
    [userId, applyPollResult],
  )

  // Polling + visibility pause.
  useEffect(() => {
    if (userId == null) return

    let cancelled = false
    let timer: ReturnType<typeof setTimeout> | null = null

    const clearTimer = () => {
      if (timer != null) {
        clearTimeout(timer)
        timer = null
      }
    }

    const schedule = () => {
      clearTimer()
      timer = setTimeout(() => {
        void tick()
      }, POLL_MS)
    }

    const tick = async () => {
      if (cancelled) return
      if (typeof document !== 'undefined' && document.visibilityState === 'hidden') {
        schedule()
        return
      }
      try {
        const rows = await listPending()
        if (!cancelled) applyPollResult(rows)
      } catch {
        // Silent: popup is best-effort; Inbox pages remain the explicit path.
      }
      if (!cancelled) schedule()
    }

    const onVisibility = () => {
      if (document.visibilityState === 'visible') {
        void tick()
      }
    }

    void tick()
    document.addEventListener('visibilitychange', onVisibility)

    return () => {
      cancelled = true
      clearTimer()
      document.removeEventListener('visibilitychange', onVisibility)
    }
  }, [userId, applyPollResult])

  // Load detail when user picks an item.
  useEffect(() => {
    if (selectedId == null) {
      setDetail(null)
      setDetailLoading(false)
      return
    }

    if (printHoldIdRef.current === selectedId) {
      return
    }

    let cancelled = false
    setDetailLoading(true)
    setDetail(null)
    ;(async () => {
      try {
        const d = await getOtorisasiDetail(selectedId)
        if (!cancelled) {
          // Detail may already be decided if race between list & detail fetch.
          if (d.status !== 'MENUNGGU' || (userId != null && d.assigneeUserId !== userId)) {
            message.info(VANISHED_MSG)
            setSelectedId(null)
            setDetail(null)
            void refreshPending({ silentVanish: true })
            return
          }
          setDetail(d)
        }
      } catch {
        if (!cancelled) {
          message.info(VANISHED_MSG)
          setDetail(null)
          setSelectedId(null)
          void refreshPending({ silentVanish: true })
        }
      } finally {
        if (!cancelled) setDetailLoading(false)
      }
    })()

    return () => {
      cancelled = true
    }
  }, [selectedId, refreshPending, message, userId])

  const visibleItems = assigneeItems.filter((r) => !dismissedIds.has(r.id))
  const holdingPrint = printHoldIdRef.current != null

  const releasePrintHold = () => {
    printHoldIdRef.current = null
  }

  const onDismiss = () => {
    releasePrintHold()
    // Hide current visible stack for this session; requests stay MENUNGGU.
    setDismissedIds((prev) => {
      const next = new Set(prev)
      for (const row of assigneeItems) next.add(row.id)
      return next
    })
    setUiOpen(false)
    setSelectedId(null)
    setDetail(null)
  }

  const onPutusanSuccess = (
    res: OtorisasiMutation,
    aksi: PutusanAksi,
    requestId: number,
  ) => {
    message.success(res.message || 'Putusan otorisasi berhasil')
    if (aksi === 'SETUJU' && res.printValidasi) {
      printHoldIdRef.current = requestId
      setDetail((cur) =>
        cur && cur.id === requestId
          ? {
              ...cur,
              status: res.request.status || 'DISETUJUI',
              canPutus: false,
              canCabut: false,
            }
          : cur,
      )
      setUiOpen(true)
      setSelectedId(requestId)
      return
    }
    releasePrintHold()
    void refreshPending({ afterPutusanId: requestId })
  }

  const onPutusanError = (_requestId: number, _err: Error) => {
    // Error toast already shown by form; refresh to drop stale / race items.
    void refreshPending()
  }

  if (userId == null) return null

  return (
    <OtorisasiAssigneeModal
      open={uiOpen && (visibleItems.length > 0 || holdingPrint)}
      items={visibleItems}
      selectedId={selectedId}
      detail={detail}
      detailLoading={detailLoading}
      onSelect={setSelectedId}
      onBackToList={() => {
        const held = printHoldIdRef.current != null
        releasePrintHold()
        setSelectedId(null)
        setDetail(null)
        if (held) {
          void refreshPending()
        }
      }}
      onDismiss={onDismiss}
      onPutusanSuccess={onPutusanSuccess}
      onPutusanError={onPutusanError}
    />
  )
}
