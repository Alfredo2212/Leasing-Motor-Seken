import { formatRp } from '../utils/formatMoney'
import type { PrintValidasiHeader, PrintValidasiLines } from './types'

function formatTanggalBisnis(isoDate: string | null | undefined): string {
  const raw = (isoDate ?? '').trim()
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(raw)
  if (!m) return raw || '-'
  return `${m[3]}/${m[2]}/${m[1]}`
}

function formatJam(iso: string | null | undefined): string {
  if (!iso) return '-'
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return '-'
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(dt)
  const get = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === type)?.value ?? '00'
  return `${get('hour')}:${get('minute')}:${get('second')}`
}

function dash(v: string | null | undefined): string {
  const t = (v ?? '').trim()
  return t.length > 0 ? t : '-'
}

export function formatPrintValidasiLines(header: PrintValidasiHeader): PrintValidasiLines {
  const line1 = [
    dash(header.noTransaksi),
    dash(header.jenisLabel),
    formatTanggalBisnis(header.tanggalBisnis),
    formatJam(header.waktu),
    formatRp(header.nominal),
  ].join('  ')
  const line2 = [dash(header.baris2), dash(header.userUsername), dash(header.otorUsername)].join('  ')
  return { line1, line2 }
}

function escapeHtml(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
}

function buildPrintDocument(lines: PrintValidasiLines): string {
  return `<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="utf-8" />
  <title>Cetak validasi</title>
  <style>
    @page { size: 210mm 148.5mm; margin: 8mm 10mm; }
    html, body { margin: 0; padding: 0; }
    body {
      font-family: "Times New Roman", Times, serif;
      font-size: 12pt;
      line-height: 1.35;
      color: #000;
      text-align: left;
    }
    p { margin: 0 0 2mm 0; }
  </style>
</head>
<body>
  <p>${escapeHtml(lines.line1)}</p>
  <p>${escapeHtml(lines.line2)}</p>
</body>
</html>`
}

/**
 * Buka dialog cetak browser untuk header 1/2 A4. Tidak mengekspor PDF laporan.
 */
export function printValidasiHeader(header: PrintValidasiHeader): Promise<void> {
  const lines = formatPrintValidasiLines(header)
  const iframe = document.createElement('iframe')
  iframe.setAttribute('aria-hidden', 'true')
  iframe.style.position = 'fixed'
  iframe.style.left = '-10000px'
  iframe.style.top = '0'
  iframe.style.width = '210mm'
  iframe.style.height = '148.5mm'
  iframe.style.border = '0'
  document.body.appendChild(iframe)

  const win = iframe.contentWindow
  const doc = iframe.contentDocument
  if (!win || !doc) {
    iframe.remove()
    return Promise.reject(new Error('Jendela cetak tidak tersedia.'))
  }

  doc.open()
  doc.write(buildPrintDocument(lines))
  doc.close()

  return new Promise((resolve, reject) => {
    const cleanup = () => {
      iframe.remove()
    }
    win.addEventListener('afterprint', cleanup)
    window.setTimeout(() => {
      try {
        win.focus()
        win.print()
        resolve()
      } catch (err) {
        cleanup()
        reject(err instanceof Error ? err : new Error('Gagal membuka dialog cetak.'))
      }
    }, 50)
    window.setTimeout(cleanup, 60_000)
  })
}
