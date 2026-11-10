import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import {
  RESTORE_CONFIRM_TOKEN,
  RESTORE_SQL_EMPTY_MESSAGE,
  RESTORE_SQL_FORMAT_MESSAGE,
  RESTORE_SQL_REQUIRED_MESSAGE,
  isRestoreConfirmEnabled,
  isSqlDumpFilename,
  restoreSqlFileError,
} from './restoreConfirm.ts'

describe('isRestoreConfirmEnabled', () => {
  it('aktif hanya jika centang dan teks persis RESTORE', () => {
    assert.equal(RESTORE_CONFIRM_TOKEN, 'RESTORE')
    assert.equal(isRestoreConfirmEnabled(true, 'RESTORE'), true)
  })

  it('tetap nonaktif tanpa centang', () => {
    assert.equal(isRestoreConfirmEnabled(false, 'RESTORE'), false)
    assert.equal(isRestoreConfirmEnabled(false, ''), false)
  })

  it('menolak huruf kecil, spasi, dan teks lain', () => {
    assert.equal(isRestoreConfirmEnabled(true, 'restore'), false)
    assert.equal(isRestoreConfirmEnabled(true, 'Restore'), false)
    assert.equal(isRestoreConfirmEnabled(true, 'RESTORE '), false)
    assert.equal(isRestoreConfirmEnabled(true, ' RESTORE'), false)
    assert.equal(isRestoreConfirmEnabled(true, 'RESTORE\n'), false)
    assert.equal(isRestoreConfirmEnabled(true, 'RESTORE!'), false)
    assert.equal(isRestoreConfirmEnabled(true, ''), false)
  })
})

describe('isSqlDumpFilename', () => {
  it('menerima .sql tanpa memedulikan huruf besar', () => {
    assert.equal(isSqlDumpFilename('dump.sql'), true)
    assert.equal(isSqlDumpFilename('DUMP.SQL'), true)
    assert.equal(isSqlDumpFilename('cadangan.Sql'), true)
    assert.equal(isSqlDumpFilename('  folder/backup.sql  '), true)
  })

  it('menolak nama kosong, ekstensi lain, dan path berbahaya', () => {
    assert.equal(isSqlDumpFilename(null), false)
    assert.equal(isSqlDumpFilename(''), false)
    assert.equal(isSqlDumpFilename('   '), false)
    assert.equal(isSqlDumpFilename('dump.zip'), false)
    assert.equal(isSqlDumpFilename('dump.sql.exe'), false)
    assert.equal(isSqlDumpFilename('..sql'), false)
    assert.equal(isSqlDumpFilename('foo..bar.sql'), false)
  })
})

describe('restoreSqlFileError', () => {
  it('meminta file, menolak format/ukuran, dan lolos dump valid', () => {
    assert.equal(restoreSqlFileError(null), RESTORE_SQL_REQUIRED_MESSAGE)
    assert.equal(restoreSqlFileError({ name: 'dump.zip', size: 12 }), RESTORE_SQL_FORMAT_MESSAGE)
    assert.equal(restoreSqlFileError({ name: 'dump.sql', size: 0 }), RESTORE_SQL_EMPTY_MESSAGE)
    assert.equal(restoreSqlFileError({ name: 'dump.sql', size: -1 }), RESTORE_SQL_EMPTY_MESSAGE)
    assert.equal(restoreSqlFileError({ name: 'dump.sql', size: 8 }), null)
  })
})
