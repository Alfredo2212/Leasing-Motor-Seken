import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import {
  BACKUP_TRIAL_BLOCKED_MESSAGE,
  RESTORE_DATABASE_WARNING_DETAIL,
  RESTORE_DATABASE_WARNING_TITLE,
  RESTORE_UPLOADS_WARNING_DETAIL,
  RESTORE_UPLOADS_WARNING_TITLE,
  backupDatabasePageDescription,
  backupHubCardDescription,
  backupHubTrialInfoLine,
  backupLicenseView,
  backupRestoreDatabasePageDescription,
  backupRestoreUploadsPageDescription,
  backupUploadsPageDescription,
  formatBackupSize,
  formatBackupTimestamp,
  isBackupFeatureUnlocked,
  isBackupTrialBlockedError,
} from './backupDisplay.ts'

describe('backupLicenseView', () => {
  it('hanya UNLOCKED yang membuka fitur', () => {
    assert.equal(backupLicenseView('UNLOCKED'), 'unlocked')
    assert.equal(isBackupFeatureUnlocked('UNLOCKED'), true)
    assert.equal(backupLicenseView('TRIAL'), 'blocked')
    assert.equal(backupLicenseView('LOCKED'), 'blocked')
    assert.equal(backupLicenseView('PRE_TRIAL'), 'blocked')
    assert.equal(backupLicenseView(null), 'unknown')
    assert.equal(backupLicenseView(''), 'unknown')
    assert.equal(isBackupFeatureUnlocked('TRIAL'), false)
    assert.equal(isBackupFeatureUnlocked(null), false)
  })
})

describe('backupHubCardDescription', () => {
  it('pengguna terbuka tidak melihat kalimat trial', () => {
    for (const key of ['database', 'restore-database', 'uploads', 'restore-uploads'] as const) {
      const text = backupHubCardDescription(key, 'UNLOCKED')
      assert.equal(text.includes('mode trial'), false)
      assert.equal(text.includes('tidak tersedia'), false)
    }
    assert.match(backupHubCardDescription('database', 'UNLOCKED'), /cadangan otomatis/i)
    assert.match(backupHubCardDescription('uploads', 'UNLOCKED'), /nasabah/)
    assert.match(backupHubCardDescription('uploads', 'UNLOCKED'), /agunan/)
    assert.match(backupHubCardDescription('uploads', 'UNLOCKED'), /avatar/)
    assert.match(backupHubCardDescription('uploads', 'UNLOCKED'), /perusahaan/)
    assert.match(backupHubCardDescription('restore-uploads', 'UNLOCKED'), /Database tidak diubah/)
  })

  it('trial, terkunci, dan pra-trial tetap memakai pesan trial', () => {
    for (const state of ['TRIAL', 'LOCKED', 'PRE_TRIAL']) {
      assert.match(backupHubCardDescription('database', state), /tidak tersedia dalam mode trial/)
      assert.equal(backupHubTrialInfoLine(state), BACKUP_TRIAL_BLOCKED_MESSAGE)
    }
  })

  it('status belum diketahui tidak mengunci copy ke mode trial', () => {
    assert.equal(backupHubCardDescription('database', null).includes('mode trial'), false)
    assert.equal(backupHubTrialInfoLine(null).includes('mode trial'), false)
    assert.match(backupHubTrialInfoLine('UNLOCKED'), /Start of Day/)
    assert.equal(backupHubTrialInfoLine('UNLOCKED').includes(BACKUP_TRIAL_BLOCKED_MESSAGE), false)
  })
})

describe('backupDatabasePageDescription', () => {
  it('membedakan halaman terkunci dan halaman aktif', () => {
    assert.match(backupDatabasePageDescription(true), /lisensi/)
    assert.match(backupDatabasePageDescription(false), /cadangan otomatis/i)
    assert.equal(backupDatabasePageDescription(false).includes('mode trial'), false)
  })
})

describe('backupRestoreDatabasePageDescription', () => {
  it('membedakan halaman terkunci dan halaman aktif', () => {
    assert.match(backupRestoreDatabasePageDescription(true), /lisensi/)
    assert.match(backupRestoreDatabasePageDescription(false), /dump SQL/)
    assert.match(backupRestoreDatabasePageDescription(false), /lisensi/)
    assert.match(backupRestoreDatabasePageDescription(false), /tanggal sistem/)
    assert.equal(backupRestoreDatabasePageDescription(false).includes('mode trial'), false)
  })
})

describe('RESTORE_DATABASE_WARNING', () => {
  it('memperingatkan data, lisensi, dan tanggal sistem diganti', () => {
    assert.match(RESTORE_DATABASE_WARNING_TITLE, /data/)
    assert.match(RESTORE_DATABASE_WARNING_TITLE, /lisensi/)
    assert.match(RESTORE_DATABASE_WARNING_TITLE, /tanggal sistem/)
    assert.match(RESTORE_DATABASE_WARNING_DETAIL, /lisensi/)
    assert.match(RESTORE_DATABASE_WARNING_DETAIL, /hari kerja/)
    assert.match(RESTORE_DATABASE_WARNING_DETAIL, /login/)
  })
})

describe('backupUploadsPageDescription', () => {
  it('membedakan halaman terkunci dan halaman aktif', () => {
    assert.match(backupUploadsPageDescription(true), /lisensi/)
    assert.match(backupUploadsPageDescription(false), /nasabah/)
    assert.match(backupUploadsPageDescription(false), /agunan/)
    assert.match(backupUploadsPageDescription(false), /avatar/)
    assert.match(backupUploadsPageDescription(false), /perusahaan/)
    assert.equal(backupUploadsPageDescription(false).includes('mode trial'), false)
  })
})

describe('backupRestoreUploadsPageDescription', () => {
  it('membedakan halaman terkunci dan halaman aktif', () => {
    assert.match(backupRestoreUploadsPageDescription(true), /lisensi/)
    assert.match(backupRestoreUploadsPageDescription(false), /zip/)
    assert.match(backupRestoreUploadsPageDescription(false), /Database tidak diubah/)
    assert.match(backupRestoreUploadsPageDescription(false), /sesi tetap aktif/)
    assert.equal(backupRestoreUploadsPageDescription(false).includes('mode trial'), false)
  })
})

describe('RESTORE_UPLOADS_WARNING', () => {
  it('memperingatkan foto diganti tanpa logout paksa', () => {
    assert.match(RESTORE_UPLOADS_WARNING_TITLE, /foto/)
    assert.match(RESTORE_UPLOADS_WARNING_DETAIL, /nasabah/)
    assert.match(RESTORE_UPLOADS_WARNING_DETAIL, /Database tidak diubah/)
    assert.match(RESTORE_UPLOADS_WARNING_DETAIL, /tetap login/)
    assert.equal(RESTORE_UPLOADS_WARNING_DETAIL.includes('login kembali'), false)
  })
})

describe('isBackupTrialBlockedError', () => {
  it('mengenali pesan 403 gerbang lisensi', () => {
    assert.equal(isBackupTrialBlockedError(new Error(BACKUP_TRIAL_BLOCKED_MESSAGE)), true)
    assert.equal(
      isBackupTrialBlockedError(new Error(`  ${BACKUP_TRIAL_BLOCKED_MESSAGE}  `)),
      true,
    )
    assert.equal(isBackupTrialBlockedError(new Error('Gagal mengunduh cadangan database.')), false)
    assert.equal(isBackupTrialBlockedError('Tidak dapat digunakan dalam mode trial'), false)
  })
})

describe('formatBackupSize', () => {
  it('menampilkan satuan dan menolak nilai tidak valid', () => {
    assert.equal(formatBackupSize(undefined), '—')
    assert.equal(formatBackupSize(null), '—')
    assert.equal(formatBackupSize(Number.NaN), '—')
    assert.equal(formatBackupSize(-1), '—')
    assert.equal(formatBackupSize(0), '0 B')
    assert.equal(formatBackupSize(512), '512 B')
    assert.equal(formatBackupSize(1024), '1 KB')
    assert.equal(formatBackupSize(1536), '1,5 KB')
    assert.equal(formatBackupSize(1024 * 1024), '1 MB')
    assert.equal(formatBackupSize(1.5 * 1024 * 1024), '1,5 MB')
    assert.equal(formatBackupSize(1024 * 1024 * 1024), '1 GB')
  })
})

describe('formatBackupTimestamp', () => {
  it('menulis waktu WIB dan mengosongkan epoch tidak valid', () => {
    assert.equal(formatBackupTimestamp(Date.UTC(2026, 10, 10, 4, 54, 5)), '10/11/2026 11:54:05')
    assert.equal(formatBackupTimestamp(0), '—')
    assert.equal(formatBackupTimestamp(-1), '—')
    assert.equal(formatBackupTimestamp(Number.NaN), '—')
    assert.equal(formatBackupTimestamp(null), '—')
  })
})
