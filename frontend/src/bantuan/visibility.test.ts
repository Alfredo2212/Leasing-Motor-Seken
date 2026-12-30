import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import type { HelpGuide } from './types.ts'
import { filterVisibleGuides } from './visibility.ts'

type G = Pick<HelpGuide, 'id' | 'menuCode' | 'addonModule'>

const guides: G[] = [
  { id: 'umum', menuCode: null },
  { id: 'master', menuCode: 'MASTER_KREDIT' },
  { id: 'surat', menuCode: 'PENGAJUAN_SURAT_PK', addonModule: 'SURAT_PK' },
  { id: 'mapping', menuCode: 'MASTER_KREDIT', addonModule: 'SURAT_PK' },
]

const ids = (menus: string[], sa: boolean, modules: string[]) =>
  filterVisibleGuides(guides, menus, sa, modules).map((g) => g.id)

describe('filterVisibleGuides', () => {
  it('menyembunyikan panduan add-on saat modul mati, termasuk untuk SA', () => {
    assert.deepEqual(ids([], true, []), ['umum', 'master'])
    assert.deepEqual(ids(['MASTER_KREDIT', 'PENGAJUAN_SURAT_PK'], false, []), ['umum', 'master'])
  })

  it('mengikuti hak menu saat modul aktif', () => {
    assert.deepEqual(ids([], true, ['SURAT_PK']), ['umum', 'master', 'surat', 'mapping'])
    assert.deepEqual(ids(['PENGAJUAN_SURAT_PK'], false, ['SURAT_PK']), ['umum', 'surat'])
    assert.deepEqual(ids([], false, ['SURAT_PK']), ['umum'])
  })
})
