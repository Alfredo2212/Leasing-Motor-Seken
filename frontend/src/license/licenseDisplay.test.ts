import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import {
  LICENSE_LOCKED_MESSAGE,
  LICENSE_UNLOCK_SUCCESS_MESSAGE,
  TRIAL_DISPLAY_NAME,
  licenseLockNotice,
  resolveLicenseDisplayName,
  shouldPromptTrialLicense,
} from './licenseDisplay.ts'

describe('resolveLicenseDisplayName', () => {
  it('menampilkan MODE TRIAL hanya saat trialDisplay aktif', () => {
    assert.equal(resolveLicenseDisplayName('MotoKredit', true), TRIAL_DISPLAY_NAME)
    assert.equal(resolveLicenseDisplayName('PT Sejahtera', true), 'MODE TRIAL')
  })

  it('mempertahankan nama sistem asli saat trialDisplay mati', () => {
    assert.equal(resolveLicenseDisplayName('MotoKredit', false), 'MotoKredit')
    assert.equal(resolveLicenseDisplayName('PT Sejahtera', false), 'PT Sejahtera')
  })
})

describe('licenseLockNotice', () => {
  it('mengenali 403 LICENSE_LOCKED dan memakai pesan server', () => {
    assert.equal(
      licenseLockNotice(403, {
        code: 'LICENSE_LOCKED',
        message: LICENSE_LOCKED_MESSAGE,
      }),
      LICENSE_LOCKED_MESSAGE,
    )
  })

  it('memakai pesan cadangan bila message kosong', () => {
    assert.equal(licenseLockNotice(403, { code: 'LICENSE_LOCKED', message: '  ' }), LICENSE_LOCKED_MESSAGE)
  })

  it('mengabaikan 403 lain dan status lain', () => {
    assert.equal(licenseLockNotice(403, { code: 'OTHER', message: 'Akses ditolak' }), null)
    assert.equal(licenseLockNotice(401, { code: 'LICENSE_LOCKED', message: 'x' }), null)
    assert.equal(licenseLockNotice(200, { code: 'LICENSE_LOCKED' }), null)
  })
})

describe('shouldPromptTrialLicense', () => {
  it('hanya saat hari CLOSED dan fase TRIAL', () => {
    assert.equal(shouldPromptTrialLicense('CLOSED', 'TRIAL'), true)
    assert.equal(shouldPromptTrialLicense('OPEN', 'TRIAL'), false)
    assert.equal(shouldPromptTrialLicense('CLOSED', 'PRE_TRIAL'), false)
    assert.equal(shouldPromptTrialLicense('CLOSED', 'LOCKED'), false)
    assert.equal(shouldPromptTrialLicense('CLOSED', 'UNLOCKED'), false)
    assert.equal(shouldPromptTrialLicense(undefined, 'TRIAL'), false)
    assert.equal(shouldPromptTrialLicense('CLOSED', null), false)
  })
})

describe('LICENSE_UNLOCK_SUCCESS_MESSAGE', () => {
  it('menyebut reset transaksi dan akun pengguna yang tetap', () => {
    assert.match(LICENSE_UNLOCK_SUCCESS_MESSAGE, /direset/i)
    assert.match(LICENSE_UNLOCK_SUCCESS_MESSAGE, /jurnal/i)
    assert.match(LICENSE_UNLOCK_SUCCESS_MESSAGE, /agunan/i)
    assert.match(LICENSE_UNLOCK_SUCCESS_MESSAGE, /tidak diubah/i)
  })
})
