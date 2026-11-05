/** Nama tampilan saat trialDisplay aktif. Tidak ditulis ke branding. */
export const TRIAL_DISPLAY_NAME = 'MODE TRIAL'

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
