/** Nama tampilan saat trialDisplay aktif. Tidak ditulis ke branding. */
export const TRIAL_DISPLAY_NAME = 'MODE TRIAL'

export const LICENSE_LOCKED_CODE = 'LICENSE_LOCKED'

export const LICENSE_LOCKED_MESSAGE =
  'Masa uji coba berakhir. Masukkan kode lisensi untuk membuka aplikasi.'

/** Setelah unlock sukses. User dan master COA tidak diubah. Dipakai LoginPage dan EodPage. */
export const LICENSE_UNLOCK_SUCCESS_MESSAGE =
  'Lisensi berhasil dibuka. Transaksi, jurnal, dan agunan telah direset. Akun pengguna tidak diubah.'

/**
 * Pesan 403 LICENSE_LOCKED, atau null bila respons bukan kunci lisensi.
 * Dipakai fetchMe / readJsonOrThrow agar sesi lokal dijatuhkan lewat sinyal yang sudah ada.
 */
export function licenseLockNotice(
  status: number,
  body: { code?: unknown; message?: unknown },
): string | null {
  if (status !== 403 || body.code !== LICENSE_LOCKED_CODE) {
    return null
  }
  if (typeof body.message === 'string' && body.message.trim()) {
    return body.message
  }
  return LICENSE_LOCKED_MESSAGE
}

export class LicenseLockedError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'LicenseLockedError'
  }
}

/** Judul, nama di login, dan merek sidebar. Selain itu tetap namaSistem. */
export function resolveLicenseDisplayName(namaSistem: string, trialDisplay: boolean): string {
  return trialDisplay ? TRIAL_DISPLAY_NAME : namaSistem
}

/** Popup SOD hanya saat hari tertutup dan fase masih TRIAL. */
export function shouldPromptTrialLicense(
  dayStatus: string | null | undefined,
  state: string | null | undefined,
): boolean {
  return dayStatus === 'CLOSED' && state === 'TRIAL'
}
