/** Harus sama persis dengan token server (`BackupConstants.RESTORE_CONFIRM_TOKEN`). */
export const RESTORE_CONFIRM_TOKEN = 'RESTORE'

export type RestoreTarget = 'database' | 'uploads'

/**
 * Tombol restore boleh diklik hanya jika kotak persetujuan dicentang
 * dan teks yang diketik persis `RESTORE` (huruf besar, tanpa spasi).
 */
export function isRestoreConfirmEnabled(acknowledged: boolean, typed: string): boolean {
  return acknowledged === true && typed === RESTORE_CONFIRM_TOKEN
}
