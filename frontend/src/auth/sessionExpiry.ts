type SessionExpiredListener = (message?: string) => void

const listeners = new Set<SessionExpiredListener>()
let lastNotifyAt = 0

/** Register handler for 401 / idle kick → clear auth + redirect login. */
export function onSessionExpired(listener: SessionExpiredListener): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

/**
 * Notify all listeners once (debounce 1s to avoid toast spam from parallel 401s).
 */
export function notifySessionExpired(message?: string): void {
  const now = Date.now()
  if (now - lastNotifyAt < 1000) {
    return
  }
  lastNotifyAt = now
  listeners.forEach((listener) => {
    try {
      listener(message)
    } catch {
      // ignore listener errors
    }
  })
}
