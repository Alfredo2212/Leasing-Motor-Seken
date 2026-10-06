import { useEffect, useRef, useState } from 'react'
import { useBusinessDay } from './BusinessDayContext'
import styles from './SystemDateClock.module.css'

const DAYS_ID = [
  'Minggu',
  'Senin',
  'Selasa',
  'Rabu',
  'Kamis',
  'Jumat',
  'Sabtu',
] as const

const MONTHS_ID = [
  'Januari',
  'Februari',
  'Maret',
  'April',
  'Mei',
  'Juni',
  'Juli',
  'Agustus',
  'September',
  'Oktober',
  'November',
  'Desember',
] as const

const TIME_FMT = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Jakarta',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

const FLASH_MS = 1000

function formatTanggalSistem(iso: string | null): string {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  const year = Number(y)
  const monthIdx = Number(m) - 1
  const day = Number(d)
  const month = MONTHS_ID[monthIdx]
  if (!month || !Number.isFinite(year) || !Number.isFinite(day)) return iso
  // Parse sebagai tanggal kalender lokal (bukan UTC) agar hari tidak bergeser.
  const weekday = DAYS_ID[new Date(year, monthIdx, day).getDay()]
  return `${weekday}, ${day} ${month} ${year}`
}

function formatJamServer(epochMs: number): string {
  const parts = TIME_FMT.formatToParts(new Date(epochMs))
  const hour = parts.find((p) => p.type === 'hour')?.value ?? '00'
  const minute = parts.find((p) => p.type === 'minute')?.value ?? '00'
  const second = parts.find((p) => p.type === 'second')?.value ?? '00'
  return `${hour.padStart(2, '0')}:${minute.padStart(2, '0')}:${second.padStart(2, '0')}`
}

/** Render teks jam/tanggal; karakter yang berubah merah selama 1 detik. */
function FlashText({ text }: { text: string }) {
  const prevRef = useRef(text)
  const primedRef = useRef(false)
  const [flashMask, setFlashMask] = useState<boolean[]>(() => text.split('').map(() => false))

  useEffect(() => {
    const prev = prevRef.current
    if (prev === text) return
    // Skip flash pertama kali teks “nyata” muncul (hindari merah massal setelah Memuat…).
    if (!primedRef.current) {
      primedRef.current = true
      prevRef.current = text
      return
    }
    const mask = text.split('').map((ch, i) => prev[i] !== ch)
    setFlashMask(mask)
    prevRef.current = text
    const t = window.setTimeout(() => {
      setFlashMask(text.split('').map(() => false))
    }, FLASH_MS)
    return () => window.clearTimeout(t)
  }, [text])

  return (
    <span className={styles.value} aria-live="polite">
      {text.split('').map((ch, i) => (
        <span key={i} className={flashMask[i] ? styles.flash : undefined}>
          {ch}
        </span>
      ))}
    </span>
  )
}

/** Tanggal sistem (EOD) + jam wall-clock server di top bar. */
export function SystemDateClock() {
  const { tanggalSistem, clockOffsetMs, loading } = useBusinessDay()
  const [epochMs, setEpochMs] = useState(() => Date.now() + clockOffsetMs)

  useEffect(() => {
    setEpochMs(Date.now() + clockOffsetMs)
    const id = window.setInterval(() => {
      setEpochMs(Date.now() + clockOffsetMs)
    }, 250)
    return () => window.clearInterval(id)
  }, [clockOffsetMs])

  const tanggal = formatTanggalSistem(tanggalSistem)
  const jam = formatJamServer(epochMs)
  const body = loading && !tanggalSistem ? 'Memuat…' : `${tanggal}, ${jam}`

  return (
    <div className={styles.clock} title={`Tanggal Sistem : ${body}`}>
      <span className={styles.label}>Tanggal Sistem :</span>{' '}
      <FlashText text={body} />
    </div>
  )
}
