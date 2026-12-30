import { Tag } from 'antd'
import dayjs from 'dayjs'
import 'dayjs/locale/id'
import type { SuratPkField } from '../../../api/suratPk'
import { formatRp } from '../../../utils/formatMoney'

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

/** Teks tampilan nilai field; null bila kosong. */
export function fmtNilai(field: SuratPkField): string | null {
  if (field.nilai == null || field.nilai === '') return null
  if (field.tipe === 'TANGGAL') return fmtTanggal(field.nilai)
  if (field.tipe !== 'ANGKA') return field.nilai
  switch (field.kode) {
    case 'JATUH_TEMPO_HARI':
    case 'TAHUN':
      return field.nilai
    case 'JANGKA_WAKTU':
      return `${field.nilai} bulan`
    default:
      return formatRp(Number(field.nilai))
  }
}
