import {
  CameraOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  ThunderboltOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { App, Avatar, Button, Calendar, DatePicker, Form, Input, Spin, Typography, Upload } from 'antd'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import 'dayjs/locale/id'
import { useEffect, useMemo, useState } from 'react'
import { meAvatarUrl, updateOwnProfile, uploadOwnAvatar } from '../api/auth'
import { getDashboardStats, type DashboardStatBlock } from '../api/dashboardStats'
import {
  getCalendarMeta,
  getCalendarNotes,
  getStickyNote,
  saveCalendarNote,
  saveStickyNote,
  type CalendarMeta,
} from '../api/notes'
import { useAuth } from '../auth/AuthContext'
import { DashboardChatPanel } from '../components/dashboard/DashboardChatPanel'
import styles from './DashboardPage.module.css'

dayjs.locale('id')

type ProfileFormValues = {
  fullName: string
  nik?: string
  email?: string
  phone?: string
  jabatan?: string
  departemen?: string
}

function isLiburDay(date: Dayjs, meta: CalendarMeta | null): boolean {
  if (!meta) return false
  const key = date.format('YYYY-MM-DD')
  if (meta.hariMasukOverride.includes(key)) return false
  if (meta.liburTambahan.includes(key)) return true
  // dayjs: Sunday=0 … Saturday=6 → ISO Monday=1 … Sunday=7
  const isoDow = date.day() === 0 ? 7 : date.day()
  return meta.liburFixDays.includes(isoDow)
}

function accountStatusLabel(status?: string | null): string {
  switch (status) {
    case 'ACTIVE':
      return 'Aktif'
    case 'INACTIVE':
      return 'Nonaktif'
    case 'LOCKED':
      return 'Terkunci'
    default:
      return status?.trim() || '—'
  }
}

export function DashboardPage() {
  const { message } = App.useApp()
  const { user, avatarRevision, applyUser } = useAuth()
  const [form] = Form.useForm<ProfileFormValues>()
  const [saving, setSaving] = useState(false)
  const [uploading, setUploading] = useState(false)

  const [stickyContent, setStickyContent] = useState('')
  const [stickySaving, setStickySaving] = useState(false)
  const [stickyLoaded, setStickyLoaded] = useState(false)

  const [calendarPanel, setCalendarPanel] = useState<Dayjs>(() => dayjs())
  const [selectedDate, setSelectedDate] = useState<Dayjs>(() => dayjs())
  const [dayNoteContent, setDayNoteContent] = useState('')
  const [dayNoteDirty, setDayNoteDirty] = useState(false)
  const [dayNoteSaving, setDayNoteSaving] = useState(false)
  const [notesByDate, setNotesByDate] = useState<Record<string, string>>({})
  const [calendarMeta, setCalendarMeta] = useState<CalendarMeta | null>(null)
  const [notesLoading, setNotesLoading] = useState(false)

  const [statsMonth, setStatsMonth] = useState<Dayjs>(() => dayjs())
  const [statsBlocks, setStatsBlocks] = useState<DashboardStatBlock[]>([])
  const [statsMonthLabel, setStatsMonthLabel] = useState('')
  const [statsLoading, setStatsLoading] = useState(false)

  const name = user?.fullName?.trim() || user?.username || 'Pengguna'
  const nowLabel = dayjs().format('dddd, D MMMM YYYY | HH:mm [WIB]')
  const avatarSrc =
    user?.hasAvatar && user.id != null ? meAvatarUrl(avatarRevision) : undefined

  const selectedDateKey = selectedDate.format('YYYY-MM-DD')
  const selectedIsLibur = useMemo(
    () => isLiburDay(selectedDate, calendarMeta),
    [selectedDate, calendarMeta],
  )

  useEffect(() => {
    if (!user) return
    form.setFieldsValue({
      fullName: user.fullName ?? '',
      nik: user.nik ?? undefined,
      email: user.email ?? undefined,
      phone: user.phone ?? undefined,
      jabatan: user.jabatan ?? undefined,
      departemen: user.departemen ?? undefined,
    })
  }, [user, form])

  useEffect(() => {
    if (!user) return
    let cancelled = false
    ;(async () => {
      try {
        const sticky = await getStickyNote()
        if (cancelled) return
        setStickyContent(sticky.content)
        setStickyLoaded(true)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat catatan tempel')
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [user])

  useEffect(() => {
    if (!user) return
    let cancelled = false
    ;(async () => {
      try {
        const meta = await getCalendarMeta()
        if (!cancelled) setCalendarMeta(meta)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat data hari libur')
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [user])

  useEffect(() => {
    if (!user) return
    let cancelled = false
    const from = calendarPanel.startOf('month').format('YYYY-MM-DD')
    const to = calendarPanel.endOf('month').format('YYYY-MM-DD')
    ;(async () => {
      setNotesLoading(true)
      try {
        const notes = await getCalendarNotes(from, to)
        if (cancelled) return
        const map: Record<string, string> = {}
        for (const n of notes) {
          if (n.content?.trim()) map[n.date] = n.content
        }
        setNotesByDate((prev) => {
          // Keep notes outside current month panel so day-switch doesn't flash empty
          const next: Record<string, string> = {}
          for (const [k, v] of Object.entries(prev)) {
            if (k < from || k > to) next[k] = v
          }
          return { ...next, ...map }
        })
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat catatan kalender')
        }
      } finally {
        if (!cancelled) setNotesLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [user, calendarPanel])

  useEffect(() => {
    setDayNoteContent(notesByDate[selectedDateKey] ?? '')
    setDayNoteDirty(false)
  }, [selectedDateKey])

  useEffect(() => {
    if (dayNoteDirty) return
    setDayNoteContent(notesByDate[selectedDateKey] ?? '')
  }, [notesByDate, selectedDateKey, dayNoteDirty])

  useEffect(() => {
    if (!user) return
    let cancelled = false
    ;(async () => {
      setStatsLoading(true)
      try {
        const data = await getDashboardStats(statsMonth.year(), statsMonth.month() + 1)
        if (cancelled) return
        setStatsBlocks(data.blocks)
        setStatsMonthLabel(data.monthLabel)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat statistik bulanan')
          setStatsBlocks([])
          setStatsMonthLabel('')
        }
      } finally {
        if (!cancelled) setStatsLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [user, statsMonth])

  const onSaveProfile = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateOwnProfile({
        fullName: values.fullName.trim(),
        nik: values.nik?.trim() || null,
        email: values.email?.trim() || null,
        phone: values.phone?.trim() || null,
        jabatan: values.jabatan?.trim() || null,
        departemen: values.departemen?.trim() || null,
      })
      applyUser(result.user)
      message.success(result.message)
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) {
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal memperbarui profil')
    } finally {
      setSaving(false)
    }
  }

  const onAvatarFile = async (file: File) => {
    setUploading(true)
    try {
      const result = await uploadOwnAvatar(file)
      applyUser(result.user, { avatarChanged: true })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunggah foto profil')
    } finally {
      setUploading(false)
    }
  }

  const onSaveSticky = async () => {
    setStickySaving(true)
    try {
      const result = await saveStickyNote(stickyContent)
      setStickyContent(result.data.content)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan catatan tempel')
    } finally {
      setStickySaving(false)
    }
  }

  const onSaveDayNote = async () => {
    setDayNoteSaving(true)
    try {
      const result = await saveCalendarNote(selectedDateKey, dayNoteContent)
      const nextContent = result.data.content ?? ''
      setDayNoteContent(nextContent)
      setDayNoteDirty(false)
      setNotesByDate((prev) => {
        const next = { ...prev }
        if (nextContent.trim()) next[selectedDateKey] = nextContent
        else delete next[selectedDateKey]
        return next
      })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan catatan tanggal')
    } finally {
      setDayNoteSaving(false)
    }
  }

  const cellRender = (current: Dayjs, info: { type?: string }) => {
    if (info.type !== 'date') return null
    const key = current.format('YYYY-MM-DD')
    const libur = isLiburDay(current, calendarMeta)
    const hasNote = Boolean(notesByDate[key]?.trim())
    if (!libur && !hasNote) return null
    return (
      <span className={styles.calMarks} aria-hidden={!libur && !hasNote}>
        {libur ? <span className={styles.calDotLibur} title="Hari libur" /> : null}
        {hasNote ? <span className={styles.calDotNote} title="Ada catatan" /> : null}
      </span>
    )
  }

  return (
    <div className={styles.page}>
      <section className={styles.hero}>
        <div className={styles.heroBg} />
        <div className={styles.heroOverlay} />
        <div className={styles.heroContent}>
          <div className={styles.heroCopy}>
            <Typography.Title level={3} className={styles.heroTitle}>
              Selamat Datang, {name}!
            </Typography.Title>
            <p className={styles.heroDate}>{nowLabel}</p>
            {user?.lastLoginAt ? (
              <p className={styles.heroSub}>
                Login terakhir: {dayjs(user.lastLoginAt).format('dddd, D MMMM YYYY HH:mm')}
              </p>
            ) : null}
            <p className={styles.heroSub}>
              Pantau pengajuan, pencairan, dan kolektabilitas dalam satu tampilan.
            </p>
          </div>
          <div className={styles.heroPills}>
            <div className={styles.heroPill}>
              <ThunderboltOutlined />
              <span>Proses Cepat</span>
            </div>
            <div className={styles.heroPill}>
              <TeamOutlined />
              <span>Layanan Profesional</span>
            </div>
            <div className={styles.heroPill}>
              <SafetyCertificateOutlined />
              <span>Solusi Terpercaya</span>
            </div>
          </div>
        </div>
      </section>

      {/* Slot A — Phase 1: self-service profile + avatar */}
      <section className={styles.profileSection} data-dashboard-slot="A" aria-label="Profil saya">
        <header className={styles.sectionHead}>
          <h3>Profil Saya</h3>
          <span>Data pribadi — sama dengan Setting → Pengguna &amp; Akses</span>
        </header>

        <div className={styles.profileCard}>
          <div className={styles.profileAvatarCol}>
            <Avatar
              size={96}
              src={avatarSrc}
              icon={!avatarSrc ? <UserOutlined /> : undefined}
              style={{ background: 'var(--mk-primary)' }}
            />
            <Upload
              accept="image/jpeg,image/png,image/jpg"
              maxCount={1}
              showUploadList={false}
              beforeUpload={(file) => {
                void onAvatarFile(file)
                return false
              }}
            >
              <Button icon={<CameraOutlined />} loading={uploading}>
                Ganti foto
              </Button>
            </Upload>
            <p className={styles.avatarHint}>JPG/PNG, maks. 2MB</p>
          </div>

          <div className={styles.profileFormCol}>
            <Form form={form} layout="vertical" requiredMark={false}>
              <div className={styles.profileGrid}>
                <Form.Item label="Username">
                  <Input value={user?.username ?? ''} disabled />
                </Form.Item>
                <Form.Item
                  name="fullName"
                  label="Nama Lengkap"
                  rules={[{ required: true, message: 'Nama lengkap wajib diisi' }]}
                >
                  <Input />
                </Form.Item>
                <Form.Item name="nik" label="NIK / Employee ID">
                  <Input />
                </Form.Item>
                <Form.Item name="email" label="Email">
                  <Input type="email" />
                </Form.Item>
                <Form.Item name="phone" label="No. HP">
                  <Input />
                </Form.Item>
                <Form.Item name="jabatan" label="Jabatan">
                  <Input placeholder="Contoh: Credit Analyst" />
                </Form.Item>
                <Form.Item name="departemen" label="Departemen">
                  <Input placeholder="Contoh: Kredit" />
                </Form.Item>
                <Form.Item label="Role (keterangan)">
                  <Input value={user?.roleLabel?.trim() || '—'} disabled />
                </Form.Item>
                <Form.Item label="Status Akun">
                  <Input value={accountStatusLabel(user?.accountStatus)} disabled />
                </Form.Item>
                <Form.Item label="Akses Mulai">
                  <Input
                    value={
                      user?.accessStartAt
                        ? dayjs(user.accessStartAt).format('DD/MM/YYYY')
                        : '—'
                    }
                    disabled
                  />
                </Form.Item>
                <Form.Item label="Akses Berakhir">
                  <Input
                    value={
                      user?.accessEndAt ? dayjs(user.accessEndAt).format('DD/MM/YYYY') : '—'
                    }
                    disabled
                  />
                </Form.Item>
              </div>
              <div className={styles.profileActions}>
                <Button type="primary" loading={saving} onClick={() => void onSaveProfile()}>
                  Simpan profil
                </Button>
              </div>
            </Form>
          </div>
        </div>
      </section>

      {/* Slot B — Phase 2: sticky note + calendar + day note */}
      <section className={styles.notesSection} data-dashboard-slot="B" aria-label="Catatan pribadi">
        <header className={styles.sectionHead}>
          <h3>Catatan Pribadi</h3>
          <span>Hanya Anda yang dapat melihat catatan ini</span>
        </header>

        <div className={styles.notesGrid}>
          <div className={styles.stickyCard}>
            <div className={styles.stickyHead}>
              <h4>Catatan Tempel</h4>
              <span>{stickyLoaded ? 'Privat' : 'Memuat…'}</span>
            </div>
            <Input.TextArea
              className={styles.stickyInput}
              value={stickyContent}
              onChange={(e) => setStickyContent(e.target.value)}
              placeholder="Tulis catatan cepat di sini…"
              autoSize={{ minRows: 8, maxRows: 14 }}
              maxLength={20000}
            />
            <div className={styles.notesActions}>
              <Button type="primary" loading={stickySaving} onClick={() => void onSaveSticky()}>
                Simpan catatan
              </Button>
            </div>
          </div>

          <div className={styles.calendarCard}>
            <div className={styles.calendarLegend}>
              <span>
                <i className={styles.calDotLibur} /> Libur
              </span>
              <span>
                <i className={styles.calDotNote} /> Ada catatan
              </span>
            </div>
            <Calendar
              fullscreen={false}
              value={selectedDate}
              onSelect={(date) => {
                setSelectedDate(date)
                if (!date.isSame(calendarPanel, 'month')) {
                  setCalendarPanel(date)
                }
              }}
              onPanelChange={(date) => {
                setCalendarPanel(date)
              }}
              cellRender={cellRender}
            />
            {notesLoading ? <p className={styles.notesHint}>Memuat catatan bulan ini…</p> : null}
          </div>

          <div className={styles.dayNoteCard}>
            <div className={styles.dayNoteHead}>
              <h4>Catatan Tanggal</h4>
              <span className={styles.dayNoteDate}>
                {selectedDate.format('dddd, D MMMM YYYY')}
                {selectedIsLibur ? ' · Libur' : ''}
              </span>
            </div>
            <Input.TextArea
              value={dayNoteContent}
              onChange={(e) => {
                setDayNoteDirty(true)
                setDayNoteContent(e.target.value)
              }}
              placeholder="Catatan untuk tanggal ini…"
              autoSize={{ minRows: 8, maxRows: 14 }}
              maxLength={20000}
            />
            <div className={styles.notesActions}>
              <Button type="primary" loading={dayNoteSaving} onClick={() => void onSaveDayNote()}>
                Simpan catatan tanggal
              </Button>
            </div>
            <p className={styles.notesHint}>
              Mengosongkan isi lalu menyimpan akan menghapus catatan tanggal tersebut.
            </p>
          </div>
        </div>
      </section>

      {/* Slot C — Phase 3: monthly menu / otorisasi stats */}
      <section className={styles.statsSection} data-dashboard-slot="C" aria-label="Statistik bulanan">
        <header className={styles.sectionHead}>
          <div className={styles.statsHeadLeft}>
            <h3>Statistik Bulanan</h3>
            <span>
              {statsMonthLabel
                ? `Aktivitas pribadi · ${statsMonthLabel}`
                : 'Aktivitas pribadi sesuai menu yang Anda miliki'}
            </span>
          </div>
          <DatePicker
            picker="month"
            value={statsMonth}
            allowClear={false}
            format="MMMM YYYY"
            disabledDate={(current) => current != null && current.isAfter(dayjs(), 'month')}
            onChange={(value) => {
              if (value) setStatsMonth(value)
            }}
            className={styles.statsMonthPicker}
          />
        </header>

        {statsLoading ? (
          <div className={styles.statsLoading}>
            <Spin tip="Memuat statistik…" />
          </div>
        ) : statsBlocks.length === 0 ? (
          <p className={styles.statsEmpty}>
            Tidak ada menu yang dapat dihitung untuk periode ini. Statistik muncul jika Anda
            memiliki akses Inbox/Outbox Otorisasi atau menu Transaksi.
          </p>
        ) : (
          <div className={styles.statsGrid}>
            {statsBlocks.map((block) => (
              <article key={block.menuCode} className={styles.statsCard}>
                <div className={styles.statsCardHead}>
                  <h4>{block.title}</h4>
                  <span>
                    {block.kind === 'OTORISASI'
                      ? 'Otorisasi'
                      : block.kind === 'TRANSAKSI'
                        ? 'Transaksi'
                        : block.kind}
                  </span>
                </div>
                <div className={styles.statsCounts}>
                  {block.counts.map((c) => (
                    <div key={c.key} className={styles.statsCountItem}>
                      <span className={styles.statsCountValue}>{c.value}</span>
                      <span className={styles.statsCountLabel}>{c.label}</span>
                    </div>
                  ))}
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* Slot D — Phase 4: common chatbox */}
      {user?.id != null ? <DashboardChatPanel currentUserId={user.id} /> : null}
    </div>
  )
}
