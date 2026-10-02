type SessionExpiredListener = (message?: string) => void
type MustChangeListener = (message?: string) => void

const sessionListeners = new Set<SessionExpiredListener>()
const mustChangeListeners = new Set<MustChangeListener>()
let lastSessionNotifyAt = 0
let lastMustChangeNotifyAt = 0

/** Register handler for 401 / idle kick → clear auth + redirect login. */
export function onSessionExpired(listener: SessionExpiredListener): () => void {
  sessionListeners.add(listener)
  return () => {
    sessionListeners.delete(listener)
  }
}

/**
 * Notify all listeners once (debounce 1s to avoid toast spam from parallel 401s).
 */
export function notifySessionExpired(message?: string): void {
  const now = Date.now()
  if (now - lastSessionNotifyAt < 1000) {
    return
  }
  lastSessionNotifyAt = now
  sessionListeners.forEach((listener) => {
    try {
      listener(message)
    } catch {
      // ignore listener errors
    }
  })
}

/** Register handler for must-change gate → redirect /ganti-password. */
export function onMustChangePassword(listener: MustChangeListener): () => void {
  mustChangeListeners.add(listener)
  return () => {
    mustChangeListeners.delete(listener)
  }
}

export function notifyMustChangePassword(message?: string): void {
  const now = Date.now()
  if (now - lastMustChangeNotifyAt < 1000) {
    return
  }
  lastMustChangeNotifyAt = now
  mustChangeListeners.forEach((listener) => {
    try {
      listener(message)
    } catch {
      // ignore listener errors
    }
  })
}
