import { Tag } from 'antd'
import dayjs from 'dayjs'
import 'dayjs/locale/id'
import type { SuratPkField } from '../../../api/suratPk'
import { formatRp } from '../../../utils/formatMoney'
import type { Kelengkapan, StatusField } from './suratPkForm'

const STATUS: Record<StatusField, { warna?: string; label: string }> = {
  TERISI: { warna: 'green', label: 'Terisi' },
  KOSONG: { warna: 'gold', label: 'Kosong' },
  DIUBAH: { warna: 'blue', label: 'Diubah' },
  RUMUS: { label: 'Rumus' },
  OPSIONAL: { label: 'Opsional' },
}

export function StatusFieldTag({ status }: { status: StatusField }) {
  const s = STATUS[status]
  return (
    <Tag color={s.warna} bordered={false} data-status={status}>
      {s.label}
    </Tag>
  )
}

export function KelengkapanTag({ k }: { k: Kelengkapan }) {
  return (
    <Tag color={k.lengkap ? 'green' : 'gold'} bordered={false}>
      {k.lengkap ? 'Lengkap' : `${k.kosong.length} kosong`} · {k.terisi}/{k.total}
    </Tag>
  )
}

export function StatusKreditTag({ status }: { status: string }) {
  switch (status) {
    case 'DRAFT_INPUT':
      return <Tag color="gold">Draft</Tag>
    case 'MENUNGGU_OTORISASI_DROPPING':
      return <Tag color="blue">Menunggu otorisasi</Tag>
    case 'ACTIVE':
      return <Tag color="green">Aktif</Tag>
    default:
      return <Tag>{status}</Tag>
  }
}

export function fmtTanggal(iso: string): string {
  return dayjs(iso).locale('id').format('DD MMMM YYYY')
}

export function fmtWaktu(iso: string): string {
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

/** Teks tampilan nilai field; null bila kosong. */
export function fmtNilai(field: SuratPkField, nilai: string | null = field.nilai): string | null {
  if (nilai == null || nilai === '') return null
  if (field.tipe === 'TANGGAL') return fmtTanggal(nilai)
  if (field.tipe !== 'ANGKA') return nilai
  switch (field.kode) {
    case 'JATUH_TEMPO_HARI':
    case 'TAHUN':
      return nilai
    case 'JANGKA_WAKTU':
      return `${nilai} bulan`
    default:
      return formatRp(Number(nilai))
  }
}
