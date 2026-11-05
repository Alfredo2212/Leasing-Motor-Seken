import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import {
  TRIAL_DISPLAY_NAME,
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
