import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { RESTORE_CONFIRM_TOKEN, isRestoreConfirmEnabled } from './restoreConfirm.ts'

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
