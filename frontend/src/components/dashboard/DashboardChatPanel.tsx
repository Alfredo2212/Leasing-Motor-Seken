import { DeleteOutlined, SendOutlined } from '@ant-design/icons'
import { App, Button, Input, Popconfirm, Spin } from 'antd'
import dayjs from 'dayjs'
import { useEffect, useRef, useState } from 'react'
import {
  deleteChatMessage,
  getChatMessages,
  openChatStream,
  sendChatMessage,
  type ChatMessage,
} from '../../api/chat'
import styles from '../../pages/DashboardPage.module.css'

type Props = {
  currentUserId: number
}

function formatChatTime(iso: string): string {
  if (!iso) return ''
  const d = dayjs(iso)
  if (!d.isValid()) return ''
  const today = dayjs()
  if (d.isSame(today, 'day')) return d.format('HH:mm')
  if (d.isSame(today.subtract(1, 'day'), 'day')) return `Kemarin ${d.format('HH:mm')}`
  return d.format('D MMM YYYY HH:mm')
}

export function DashboardChatPanel({ currentUserId }: Props) {
  const { message } = App.useApp()
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const [draft, setDraft] = useState('')
  const [connected, setConnected] = useState(false)
  const listRef = useRef<HTMLDivElement | null>(null)
  const stickToBottomRef = useRef(true)

  const scrollToBottom = () => {
    const el = listRef.current
    if (!el) return
    el.scrollTop = el.scrollHeight
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        const rows = await getChatMessages()
        if (cancelled) return
        setMessages(rows)
        requestAnimationFrame(() => scrollToBottom())
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat riwayat chat')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    const source = openChatStream(
      (event) => {
        setConnected(true)
        if (event.type === 'NEW' && event.message) {
          const incoming = event.message
          setMessages((prev) => {
            if (prev.some((m) => m.id === incoming.id)) return prev
            return [...prev, incoming]
          })
          if (stickToBottomRef.current) {
            requestAnimationFrame(() => scrollToBottom())
          }
        } else if (event.type === 'DELETED' && event.messageId != null) {
          const id = event.messageId
          setMessages((prev) => prev.filter((m) => m.id !== id))
        }
      },
      () => {
        setConnected(false)
      },
    )
    source.addEventListener('ready', () => setConnected(true))
    return () => {
      source.close()
      setConnected(false)
    }
  }, [])

  const onListScroll = () => {
    const el = listRef.current
    if (!el) return
    const distance = el.scrollHeight - el.scrollTop - el.clientHeight
    stickToBottomRef.current = distance < 48
  }

  const onSend = async () => {
    const text = draft.trim()
    if (!text || sending) return
    setSending(true)
    try {
      const result = await sendChatMessage(text)
      setDraft('')
      setMessages((prev) => {
        if (prev.some((m) => m.id === result.data.id)) return prev
        return [...prev, result.data]
      })
      stickToBottomRef.current = true
      requestAnimationFrame(() => scrollToBottom())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengirim pesan')
    } finally {
      setSending(false)
    }
  }

  const onDelete = async (id: number) => {
    try {
      await deleteChatMessage(id)
      setMessages((prev) => prev.filter((m) => m.id !== id))
      message.success('Pesan dihapus')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menghapus pesan')
    }
  }

  return (
    <section className={styles.chatSection} data-dashboard-slot="D" aria-label="Chat bersama">
      <header className={styles.sectionHead}>
        <div className={styles.chatHeadLeft}>
          <h3>Chat Bersama</h3>
          <span>
            Ruang umum · 30 hari terakhir
            {connected ? ' · Terhubung' : ' · Menghubungkan…'}
          </span>
        </div>
      </header>

      <div className={styles.chatPanel}>
        <div
          ref={listRef}
          className={styles.chatList}
          onScroll={onListScroll}
          role="log"
          aria-live="polite"
        >
          {loading ? (
            <div className={styles.chatLoading}>
              <Spin tip="Memuat chat…" />
            </div>
          ) : messages.length === 0 ? (
            <p className={styles.chatEmpty}>
              Belum ada pesan dalam 30 hari terakhir. Mulai percakapan di bawah.
            </p>
          ) : (
            messages.map((m) => {
              const mine = m.userId === currentUserId
              return (
                <article
                  key={m.id}
                  className={`${styles.chatBubble} ${mine ? styles.chatBubbleMine : ''}`}
                >
                  <div className={styles.chatBubbleMeta}>
                    <strong>{m.displayName || m.username}</strong>
                    <span>{formatChatTime(m.createdAt)}</span>
                  </div>
                  <p className={styles.chatBubbleBody}>{m.body}</p>
                  {mine ? (
                    <div className={styles.chatBubbleActions}>
                      <Popconfirm
                        title="Hapus pesan ini?"
                        description="Pesan hanya dihapus dari tampilan; Anda tidak dapat membatalkan."
                        okText="Hapus"
                        cancelText="Batal"
                        okButtonProps={{ danger: true }}
                        onConfirm={() => void onDelete(m.id)}
                      >
                        <Button
                          type="text"
                          size="small"
                          danger
                          icon={<DeleteOutlined />}
                          aria-label="Hapus pesan"
                        >
                          Hapus
                        </Button>
                      </Popconfirm>
                    </div>
                  ) : null}
                </article>
              )
            })
          )}
        </div>

        <div className={styles.chatComposer}>
          <Input.TextArea
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            placeholder="Tulis pesan untuk semua pengguna…"
            autoSize={{ minRows: 2, maxRows: 4 }}
            maxLength={2000}
            onPressEnter={(e) => {
              if (!e.shiftKey) {
                e.preventDefault()
                void onSend()
              }
            }}
          />
          <Button
            type="primary"
            icon={<SendOutlined />}
            loading={sending}
            disabled={!draft.trim()}
            onClick={() => void onSend()}
          >
            Kirim
          </Button>
        </div>
        <p className={styles.chatHint}>
          Enter untuk kirim · Shift+Enter baris baru · Hanya pesan Anda yang dapat dihapus
        </p>
      </div>
    </section>
  )
}
