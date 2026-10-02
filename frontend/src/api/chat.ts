import { readJsonOrThrow } from './http'

export type ChatMessage = {
  id: number
  userId: number
  username: string
  displayName: string
  body: string
  createdAt: string
}

export type ChatRealtimeEvent = {
  type: 'NEW' | 'DELETED' | string
  message?: ChatMessage | null
  messageId?: number | null
}

function normalizeMessage(raw: Partial<ChatMessage> | null | undefined): ChatMessage | null {
  if (!raw || typeof raw.id !== 'number') return null
  return {
    id: raw.id,
    userId: typeof raw.userId === 'number' ? raw.userId : 0,
    username: typeof raw.username === 'string' ? raw.username : '',
    displayName: typeof raw.displayName === 'string' ? raw.displayName : raw.username || 'Pengguna',
    body: typeof raw.body === 'string' ? raw.body : '',
    createdAt: typeof raw.createdAt === 'string' ? raw.createdAt : '',
  }
}

export async function getChatMessages(since?: string): Promise<ChatMessage[]> {
  const qs = since ? `?${new URLSearchParams({ since })}` : ''
  const response = await fetch(`/api/me/chat/messages${qs}`, {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ messages?: Partial<ChatMessage>[] }>(
    response,
    'Gagal memuat riwayat chat',
  )
  if (!Array.isArray(body.messages)) return []
  return body.messages
    .map((m) => normalizeMessage(m))
    .filter((m): m is ChatMessage => m != null)
}

export async function sendChatMessage(
  bodyText: string,
): Promise<{ message: string; data: ChatMessage }> {
  const response = await fetch('/api/me/chat/messages', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ body: bodyText }),
  })
  const body = await readJsonOrThrow<{ message?: string; data?: Partial<ChatMessage> }>(
    response,
    'Gagal mengirim pesan',
  )
  const data = normalizeMessage(body.data)
  if (!data) {
    throw new Error('Respons pesan tidak valid')
  }
  return {
    message: body.message ?? 'Pesan terkirim',
    data,
  }
}

export async function deleteChatMessage(id: number): Promise<string> {
  const response = await fetch(`/api/me/chat/messages/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ message?: string }>(response, 'Gagal menghapus pesan')
  return body.message ?? 'Pesan dihapus'
}

/**
 * Subscribe to common-room SSE. Caller must close the EventSource on unmount.
 */
export function openChatStream(
  onEvent: (event: ChatRealtimeEvent) => void,
  onError?: (err: Event) => void,
): EventSource {
  const source = new EventSource('/api/me/chat/stream', { withCredentials: true })
  source.addEventListener('chat', (ev) => {
    try {
      const data = JSON.parse((ev as MessageEvent).data as string) as ChatRealtimeEvent
      if (data.type === 'NEW' && data.message) {
        const msg = normalizeMessage(data.message)
        if (msg) onEvent({ type: 'NEW', message: msg, messageId: msg.id })
      } else if (data.type === 'DELETED') {
        onEvent({
          type: 'DELETED',
          messageId: typeof data.messageId === 'number' ? data.messageId : null,
        })
      }
    } catch {
      // ignore malformed payloads
    }
  })
  source.onerror = (err) => {
    onError?.(err)
  }
  return source
}
