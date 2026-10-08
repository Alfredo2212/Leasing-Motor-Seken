import type { jsPDF } from 'jspdf'
import type { CompanyBranding } from '../api/branding'
import { brandingLogoUrl, getPublicBranding } from '../api/branding'
import { DEFAULT_SYSTEM_NAME } from '../branding/brandingDefaults'

/** Fields used on PDF/Excel letterhead (kop surat). */
export type LetterheadBranding = {
  namaPdf: string
  alamat: string
  telepon: string
  emailPerusahaan: string
  /** When false, PDF/Excel helpers omit letterhead. Default true. */
  kopSuratAktif: boolean
  hasLogo: boolean
  logoUrl: string | null
}

export type LetterheadAssets = LetterheadBranding & {
  /** Data URL for jsPDF addImage; null when logo missing or fetch failed. */
  logoDataUrl: string | null
  logoFormat: 'PNG' | 'JPEG' | 'WEBP' | null
}

export type DrawPdfLetterheadOptions = {
  marginX?: number
  marginY?: number
  /** Max logo edge length in pt (default 48). */
  logoSize?: number
}

/**
 * SheetJS community build does not embed images without extra deps.
 * Excel letterhead is text-only (namaPdf + contact lines).
 */
export const EXCEL_LETTERHEAD_LOGO_LIMITATION =
  'Logo tidak disematkan di Excel (SheetJS tanpa image API). Identitas perusahaan tetap di baris atas sebagai teks.'

function trimOrEmpty(value: string | null | undefined): string {
  return value?.trim() ?? ''
}

/** Resolve letterhead fields with safe defaults (never throws). */
export function resolveLetterheadBranding(
  branding: CompanyBranding | null | undefined,
): LetterheadBranding {
  const namaPdf =
    trimOrEmpty(branding?.namaPdf) ||
    trimOrEmpty(branding?.namaSistem) ||
    DEFAULT_SYSTEM_NAME
  const hasLogo = Boolean(branding?.hasLogo)
  // Missing / undefined → ON (backward compatible)
  const kopSuratAktif = branding?.kopSuratAktif !== false
  return {
    namaPdf,
    alamat: trimOrEmpty(branding?.alamat),
    telepon: trimOrEmpty(branding?.telepon),
    emailPerusahaan: trimOrEmpty(branding?.emailPerusahaan),
    kopSuratAktif,
    hasLogo,
    logoUrl: hasLogo ? brandingLogoUrl(branding?.updatedAt) : null,
  }
}

function detectImageFormat(dataUrl: string, contentType: string | null): 'PNG' | 'JPEG' | 'WEBP' | null {
  const lower = (contentType ?? '').toLowerCase()
  if (lower.includes('png') || dataUrl.startsWith('data:image/png')) return 'PNG'
  if (lower.includes('jpeg') || lower.includes('jpg') || dataUrl.startsWith('data:image/jpeg')) {
    return 'JPEG'
  }
  if (lower.includes('webp') || dataUrl.startsWith('data:image/webp')) return 'WEBP'
  // jsPDF often accepts JPEG/PNG; default PNG for unknown binary that decoded
  if (dataUrl.startsWith('data:image/')) return 'PNG'
  return null
}

async function fetchLogoAsDataUrl(
  url: string,
): Promise<{ dataUrl: string; format: 'PNG' | 'JPEG' | 'WEBP' } | null> {
  try {
    const res = await fetch(url, { credentials: 'include' })
    if (!res.ok) return null
    const blob = await res.blob()
    if (!blob.size) return null
    const dataUrl = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => {
        if (typeof reader.result === 'string') resolve(reader.result)
        else reject(new Error('Gagal membaca logo'))
      }
      reader.onerror = () => reject(reader.error ?? new Error('Gagal membaca logo'))
      reader.readAsDataURL(blob)
    })
    const format = detectImageFormat(dataUrl, blob.type)
    if (!format) return null
    return { dataUrl, format }
  } catch {
    return null
  }
}

/**
 * Load branding (+ optional logo bytes) for export.
 * Uses public API so it works from any authenticated pelaporan screen.
 * Never throws — returns text-only defaults on failure.
 */
export async function loadLetterheadAssets(
  branding?: CompanyBranding | null,
): Promise<LetterheadAssets> {
  let source = branding ?? null
  if (!source) {
    try {
      source = await getPublicBranding()
    } catch {
      source = null
    }
  }

  const resolved = resolveLetterheadBranding(source)
  // Skip logo fetch when kop is OFF (not drawn anyway)
  if (!resolved.kopSuratAktif || !resolved.hasLogo || !resolved.logoUrl) {
    return { ...resolved, logoDataUrl: null, logoFormat: null }
  }

  const logo = await fetchLogoAsDataUrl(resolved.logoUrl)
  return {
    ...resolved,
    logoDataUrl: logo?.dataUrl ?? null,
    logoFormat: logo?.format ?? null,
  }
}

function contactLine(telepon: string, email: string): string {
  if (telepon && email) return `Telepon: ${telepon} · Email: ${email}`
  if (telepon) return `Telepon: ${telepon}`
  if (email) return `Email: ${email}`
  return ''
}

/**
 * Draw company kop (top-left) on a jsPDF document.
 * Returns Y (pt) where report content (title) should start.
 * Safe when logo is missing — text-only kop, never crashes.
 */
export function drawPdfLetterhead(
  doc: jsPDF,
  branding: LetterheadAssets | LetterheadBranding,
  opts?: DrawPdfLetterheadOptions,
): number {
  const marginX = opts?.marginX ?? 40
  const marginY = opts?.marginY ?? 28
  const logoSize = opts?.logoSize ?? 48

  // Kop OFF: draw nothing; content starts at the same top margin as letterhead
  if (branding.kopSuratAktif === false) {
    return marginY
  }

  const assets = branding as LetterheadAssets
  const hasImage = Boolean(assets.logoDataUrl && assets.logoFormat)

  let textX = marginX
  let textStartY = marginY + 11

  if (hasImage) {
    try {
      doc.addImage(
        assets.logoDataUrl!,
        assets.logoFormat!,
        marginX,
        marginY,
        logoSize,
        logoSize,
        undefined,
        'FAST',
      )
      textX = marginX + logoSize + 10
      textStartY = marginY + 12
    } catch {
      // Corrupt / unsupported image → fall back to text-only
      textX = marginX
      textStartY = marginY + 11
    }
  }

  const pageWidth = doc.internal.pageSize.getWidth()
  const maxTextWidth = Math.max(120, pageWidth - textX - marginX)

  let y = textStartY
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(12)
  doc.setTextColor(20)
  const nameLines = doc.splitTextToSize(branding.namaPdf, maxTextWidth) as string[]
  for (const line of nameLines.slice(0, 2)) {
    doc.text(line, textX, y)
    y += 14
  }

  doc.setFont('helvetica', 'normal')
  doc.setFontSize(8)
  doc.setTextColor(80)

  if (branding.alamat) {
    const addrLines = doc.splitTextToSize(branding.alamat, maxTextWidth) as string[]
    for (const line of addrLines.slice(0, 3)) {
      doc.text(line, textX, y)
      y += 11
    }
  }

  const contact = contactLine(branding.telepon, branding.emailPerusahaan)
  if (contact) {
    const contactLines = doc.splitTextToSize(contact, maxTextWidth) as string[]
    for (const line of contactLines.slice(0, 2)) {
      doc.text(line, textX, y)
      y += 11
    }
  }

  doc.setTextColor(0)

  const logoBottom = hasImage ? marginY + logoSize : marginY
  const contentStart = Math.max(logoBottom, y) + 14
  return contentStart
}

/**
 * Text-only Excel preamble rows for company identity.
 * Logo is omitted (see EXCEL_LETTERHEAD_LOGO_LIMITATION).
 * Returns [] when kop surat is OFF (no identity rows).
 */
export function buildExcelLetterheadRows(
  branding: LetterheadBranding | LetterheadAssets,
): string[][] {
  if (branding.kopSuratAktif === false) return []

  const rows: string[][] = [[branding.namaPdf]]
  if (branding.alamat) rows.push([branding.alamat])
  const contact = contactLine(branding.telepon, branding.emailPerusahaan)
  if (contact) rows.push([contact])
  return rows
}

/**
 * Convenience: letterhead rows + blank separator before report content.
 * Returns [] when kop surat is OFF (no preamble, no blank separator).
 */
export function excelLetterheadPreamble(
  branding: LetterheadBranding | LetterheadAssets,
): string[][] {
  const rows = buildExcelLetterheadRows(branding)
  if (!rows.length) return []
  return [...rows, []]
}
