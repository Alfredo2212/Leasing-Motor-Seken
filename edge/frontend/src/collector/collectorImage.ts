export const MAX_JPEG_BYTES = 100 * 1024

const MSG_OVERSIZE =
  'Foto feedback maksimal 100 KB setelah dikecilkan. Kurangi resolusi atau pilih foto lain.'
const MSG_HEIC = 'Foto HEIC tidak bisa diubah. Ambil dari kamera atau ubah ke JPG.'
const MSG_KIND = 'PDF dan video tidak bisa diunggah. Pilih foto JPEG, atau ubah HEIC ke JPG.'

export async function prepareCollectorPhoto(file: File): Promise<File> {
  if (isRejected(file)) {
    throw new Error(MSG_KIND)
  }
  let source: Blob = file
  if (isHeic(file)) {
    try {
      const heic2any = (await import('heic2any')).default
      const converted = await heic2any({ blob: file, toType: 'image/jpeg', quality: 0.85 })
      source = Array.isArray(converted) ? converted[0] : converted
    } catch {
      throw new Error(MSG_HEIC)
    }
  }
  const jpeg = await compressToJpeg(source)
  const base = file.name.replace(/\.[^.]+$/, '') || 'foto'
  return new File([jpeg], `${base}.jpg`, { type: 'image/jpeg' })
}

function isHeic(file: File): boolean {
  const name = file.name.toLowerCase()
  const type = (file.type || '').toLowerCase()
  return name.endsWith('.heic') || name.endsWith('.heif') || type.includes('heic') || type.includes('heif')
}

function isRejected(file: File): boolean {
  const name = file.name.toLowerCase()
  const type = (file.type || '').toLowerCase()
  return (
    name.endsWith('.pdf') ||
    name.endsWith('.mp4') ||
    name.endsWith('.mov') ||
    name.endsWith('.webm') ||
    name.endsWith('.avi') ||
    type.includes('pdf') ||
    type.startsWith('video/')
  )
}

async function compressToJpeg(source: Blob): Promise<Blob> {
  let bitmap: ImageBitmap
  try {
    bitmap = await createImageBitmap(source)
  } catch {
    throw new Error(MSG_HEIC)
  }
  try {
    let quality = 0.85
    let scale = 1
    for (let attempt = 0; attempt < 14; attempt += 1) {
      const width = Math.max(1, Math.round(bitmap.width * scale))
      const height = Math.max(1, Math.round(bitmap.height * scale))
      const canvas = document.createElement('canvas')
      canvas.width = width
      canvas.height = height
      const ctx = canvas.getContext('2d')
      if (!ctx) {
        throw new Error('Browser tidak bisa menyiapkan foto.')
      }
      ctx.drawImage(bitmap, 0, 0, width, height)
      const blob = await new Promise<Blob | null>((resolve) => {
        canvas.toBlob((result) => resolve(result), 'image/jpeg', quality)
      })
      if (blob && blob.size > 0 && blob.size <= MAX_JPEG_BYTES) {
        return blob
      }
      if (quality > 0.45) {
        quality = Math.round((quality - 0.1) * 100) / 100
      } else {
        scale *= 0.72
      }
      if (width < 240 && height < 240 && quality <= 0.45) {
        break
      }
    }
    throw new Error(MSG_OVERSIZE)
  } finally {
    bitmap.close()
  }
}
