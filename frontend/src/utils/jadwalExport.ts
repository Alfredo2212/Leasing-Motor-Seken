import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import { drawPdfLetterhead, loadLetterheadAssets } from './companyLetterhead'

export type JadwalPdfRow = {
  noAngsuran: number
  tglJatuhTempo: string
  pokok: number
  bunga: number
  total: number
  sisaPokokSetelah: number
  statusLabel: string
}

export type JadwalPdfPayload = {
  nomorKontrak: string
  nomorRekeningKredit: string | null
  noReferensiInternal: string
  debtorNama: string | null
  debtorCif: string | null
  productNama: string | null
  plafon: number | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  metodeBunga: string
  totalAngsuran: number
  angsuranPokokBulan: number
  angsuranBungaBulan: number
  totalAngsuranBulan: number
  jadwal: JadwalPdfRow[]
}

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleDateString('id-ID')
}

/** Cetak tabel angsuran resmi (hanya untuk mode live). */
export async function exportJadwalAngsuranPdf(
  data: JadwalPdfPayload,
  filename?: string,
): Promise<void> {
  const letterhead = await loadLetterheadAssets()
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  const kontrak = data.nomorKontrak || '—'
  const safeName = (data.nomorKontrak || data.noReferensiInternal || 'jadwal')
    .replace(/[^\w.-]+/g, '_')
    .slice(0, 48)

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Jadwal Angsuran Kredit', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Diekspor: ${new Date().toLocaleString('id-ID')}`, 40, y)
  doc.setTextColor(0)
  y += 16

  const meta: string[] = [
    `Nomor Kontrak: ${kontrak}`,
    `No. Rekening Kredit: ${data.nomorRekeningKredit ?? '—'}`,
    `No. Referensi: ${data.noReferensiInternal}`,
    `Nasabah: ${data.debtorNama ?? '—'}${data.debtorCif ? ` · ${data.debtorCif}` : ''}`,
    `Produk: ${data.productNama ?? '—'}`,
    `Plafon: ${formatRp(data.plafon)} · Tenor: ${data.tenorBulan != null ? `${data.tenorBulan} bln` : '—'} · Bunga: ${data.sukuBungaFlat != null ? `${data.sukuBungaFlat}% (${data.metodeBunga || 'FLAT'})` : '—'}`,
    `Total angsuran: ${formatRp(data.totalAngsuran)} · Pokok/bln: ${formatRp(data.angsuranPokokBulan)} · Bunga/bln: ${formatRp(data.angsuranBungaBulan)} · Total/bln: ${formatRp(data.totalAngsuranBulan)}`,
  ]

  doc.setFontSize(8)
  for (const line of meta) {
    doc.text(line, 40, y)
    y += 12
  }

  autoTable(doc, {
    startY: y + 8,
    head: [
      [
        'No.',
        'Tgl Jatuh Tempo',
        'Pokok (Rp)',
        'Bunga (Rp)',
        'Total (Rp)',
        'Sisa Pokok (Rp)',
        'Status',
      ],
    ],
    body: data.jadwal.map((r) => [
      String(r.noAngsuran),
      formatDate(r.tglJatuhTempo),
      formatRp(r.pokok),
      formatRp(r.bunga),
      formatRp(r.total),
      formatRp(r.sisaPokokSetelah),
      r.statusLabel,
    ]),
    styles: { fontSize: 7, cellPadding: 3 },
    headStyles: { fillColor: [0, 45, 98], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 36 },
      2: { halign: 'right' },
      3: { halign: 'right' },
      4: { halign: 'right' },
      5: { halign: 'right' },
    },
  })

  doc.save(filename ?? `jadwal-angsuran-${safeName}.pdf`)
}
