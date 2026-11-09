import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import { getPublicBranding } from '../api/branding'
import {
  drawPdfLetterhead,
  loadLetterheadAssets,
  resolveLetterheadBranding,
  type LetterheadAssets,
} from '../utils/companyLetterhead'
import type { GuideBlock, HelpGuide } from './types'

const HELP_LETTERHEAD_FALLBACK = 'Xentrix - Pusat Bantuan'
const HELP_LETTERHEAD_GLOBAL = 'Xentrix'

async function loadHelpLetterhead(): Promise<LetterheadAssets> {
  let branding = null
  try {
    branding = await getPublicBranding()
  } catch {
    branding = null
  }
  const assets = await loadLetterheadAssets()
  const rawNama = branding?.namaPdf?.trim() || branding?.namaSistem?.trim() || ''
  // Branding perusahaan → jika kosong: Xentrix - Pusat Bantuan (fallback konteks bantuan)
  const namaPdf = rawNama || HELP_LETTERHEAD_FALLBACK || HELP_LETTERHEAD_GLOBAL
  const base = resolveLetterheadBranding(branding)
  return {
    ...assets,
    ...base,
    namaPdf,
  }
}

function writeParagraph(doc: jsPDF, text: string, x: number, y: number, maxWidth: number): number {
  const lines = doc.splitTextToSize(text, maxWidth) as string[]
  doc.text(lines, x, y)
  return y + lines.length * 13 + 4
}

function ensureSpace(doc: jsPDF, y: number, need: number, marginBottom = 48): number {
  const pageH = doc.internal.pageSize.getHeight()
  if (y + need <= pageH - marginBottom) return y
  doc.addPage()
  return 40
}

export async function exportGuidePdf(guide: HelpGuide): Promise<void> {
  const letterhead = await loadHelpLetterhead()
  const doc = new jsPDF({ orientation: 'portrait', unit: 'pt', format: 'a4' })
  const marginX = 40
  const pageW = doc.internal.pageSize.getWidth()
  const maxWidth = pageW - marginX * 2

  let y = drawPdfLetterhead(doc, letterhead)

  doc.setFont('helvetica', 'bold')
  doc.setFontSize(16)
  doc.setTextColor(0)
  doc.text(guide.title, marginX, y)
  y += 18

  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(90)
  y = writeParagraph(doc, guide.summary, marginX, y, maxWidth)
  doc.text(`Route aplikasi: ${guide.route}`, marginX, y)
  y += 12
  doc.text(`Diekspor: ${new Date().toLocaleString('id-ID')}`, marginX, y)
  y += 18
  doc.setTextColor(0)

  for (const section of guide.sections) {
    y = ensureSpace(doc, y, 36)
    doc.setFont('helvetica', 'bold')
    doc.setFontSize(12)
    doc.text(section.title, marginX, y)
    y += 16
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(10)

    for (const block of section.blocks) {
      y = renderBlock(doc, block, marginX, y, maxWidth)
    }
    y += 8
  }

  const safe = guide.id.replace(/[^\w.-]+/g, '_').slice(0, 48)
  doc.save(`panduan-${safe}.pdf`)
}

function renderBlock(
  doc: jsPDF,
  block: GuideBlock,
  x: number,
  startY: number,
  maxWidth: number,
): number {
  let y = startY
  switch (block.type) {
    case 'p': {
      y = ensureSpace(doc, y, 28)
      return writeParagraph(doc, block.text, x, y, maxWidth)
    }
    case 'note': {
      y = ensureSpace(doc, y, 36)
      doc.setTextColor(60)
      y = writeParagraph(doc, `Catatan: ${block.text}`, x, y, maxWidth)
      doc.setTextColor(0)
      return y
    }
    case 'ul':
    case 'ol': {
      for (let i = 0; i < block.items.length; i++) {
        const prefix = block.type === 'ol' ? `${i + 1}. ` : '• '
        y = ensureSpace(doc, y, 24)
        y = writeParagraph(doc, `${prefix}${block.items[i]}`, x, y, maxWidth)
      }
      return y + 2
    }
    case 'table': {
      y = ensureSpace(doc, y, 60)
      autoTable(doc, {
        startY: y,
        head: [block.headers],
        body: block.rows,
        styles: { fontSize: 8, cellPadding: 4, overflow: 'linebreak' },
        headStyles: { fillColor: [0, 45, 98], textColor: 255 },
        alternateRowStyles: { fillColor: [245, 247, 250] },
        margin: { left: x, right: x },
      })
      const last = (doc as jsPDF & { lastAutoTable?: { finalY: number } }).lastAutoTable
      return (last?.finalY ?? y) + 12
    }
    default:
      return y
  }
}
