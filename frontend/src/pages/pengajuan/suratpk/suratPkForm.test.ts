import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import type { SuratPkField } from '../../../api/suratPk.ts'
import {
  keadaanUnduhan,
  kelengkapan,
  komponenTotalKosong,
  pertahankanEdits,
  petunjukIsi,
  rencanaSalin,
  statusField,
  terisi,
  totalSewaBeli,
  type Keadaan,
} from './suratPkForm.ts'

function f(kode: string, extra: Partial<SuratPkField> = {}): SuratPkField {
  return {
    kode,
    label: kode,
    sel: 'A1',
    tipe: 'TEKS',
    jenis: 'JELAS',
    nilai: null,
    sumber: 'Nasabah',
    rumus: false,
    nilaiAsli: null,
    asliRumus: false,
    ikutTanggal: false,
    diubah: false,
    manual: false,
    wajib: false,
    kendaraan: false,
    terkunci: false,
    asliBerubah: false,
    nilaiAsliLama: null,
    opsional: false,
    asal: 'Nasabah',
    setelahSimpan: null,
    ...extra,
  }
}

const k = (field: SuratPkField, nilai: string | null, diubah = false): Keadaan => ({ field, nilai, diubah })

describe('status Surat PK', () => {
  it('menilai isian terisi atau kosong', () => {
    assert.equal(terisi(k(f('A'), null)), false)
    assert.equal(terisi(k(f('A'), '  ')), false)
    assert.equal(terisi(k(f('A'), '-')), false)
    assert.equal(terisi(k(f('A'), '-', true)), true)
    assert.equal(terisi({ ...k(f('A'), '-'), salinanStaf: true }), true)
    assert.equal(terisi(k(f('A', { tipe: 'ANGKA' }), '0')), true)
    assert.equal(terisi(k(f('A'), null, true)), false)
  })

  it('menentukan status per field', () => {
    assert.equal(statusField(k(f('A'), 'x')), 'TERISI')
    assert.equal(statusField(k(f('A', { manual: true }), 'x', true)), 'TERISI')
    assert.equal(statusField(k(f('A'), 'x', true)), 'DIUBAH')
    assert.equal(statusField(k(f('A', { asliRumus: true }), 'x')), 'RUMUS')
    assert.equal(statusField(k(f('A', { asliRumus: true }), null)), 'KOSONG')
    assert.equal(statusField(k(f('A'), null, true)), 'KOSONG')
    assert.equal(statusField(k(f('A', { opsional: true }), null)), 'OPSIONAL')
  })

  it('menghitung kelengkapan tanpa field opsional', () => {
    const opsional = k(f('C', { opsional: true, manual: true }), null)
    const r = kelengkapan([k(f('A'), 'x'), k(f('B', { manual: true }), null), opsional])
    assert.deepEqual([r.total, r.terisi, r.lengkap], [2, 1, false])
    assert.deepEqual(r.kosong.map((x) => x.kode), ['B'])
    assert.equal(kelengkapan([k(f('A'), 'x'), opsional]).lengkap, true)
    assert.equal(kelengkapan([]).lengkap, true)
  })

  it('memperhitungkan nama penyimpan saat Simpan & Unduh', () => {
    const adm = k(f('ADM', { setelahSimpan: 'Rina' }), null)
    assert.equal(terisi(keadaanUnduhan(adm, false)), false)
    assert.equal(terisi(keadaanUnduhan(adm, true)), true)
    assert.equal(terisi(keadaanUnduhan({ ...adm, diubah: true }, true)), false)
  })

  it('menghitung total K50 dan komponen yang kosong', () => {
    const v: Record<string, string> = { HARGA_OTR: '10500000', UANG_MUKA: '4500000', ADMINISTRASI: '1109800', BUNGA: '1806200', POKOK: '7109800' }
    assert.equal(totalSewaBeli((c) => v[c] ?? null), 8916000)
    assert.equal(totalSewaBeli((c) => (c === 'HARGA_OTR' ? '100' : null)), 100)
    assert.equal(totalSewaBeli((c) => (c === 'HARGA_OTR' ? '0.1' : c === 'BUNGA' ? '0.2' : null)), 0.3)
    assert.deepEqual(komponenTotalKosong([f('POKOK'), f('BUNGA'), f('ADMINISTRASI')]).map((x) => x.kode), ['BUNGA', 'ADMINISTRASI'])
  })

  it('memberi petunjuk pengisian', () => {
    assert.equal(petunjukIsi(k(f('A'), 'x'), true), null)
    assert.equal(petunjukIsi(k(f('A'), null), true), 'Belum ada di data Nasabah. Isi di sini untuk surat ini.')
    assert.equal(petunjukIsi(k(f('A'), null), false), 'Belum ada di data Nasabah.')
    assert.equal(petunjukIsi(k(f('A', { manual: true }), null), true), 'Isi langsung di sini.')
    assert.equal(petunjukIsi(k(f('A', { terkunci: true }), null), true), 'Pilih agunan terlebih dahulu.')
  })

  it('merencanakan salinan dan menandai isian yang tertimpa', () => {
    const keadaan = new Map([
      ['A', k(f('A'), null)],
      ['B', k(f('B'), 'lama')],
      ['C', k(f('C'), 'sama')],
    ])
    const r = rencanaSalin(
      [
        { kode: 'A', nilai: 'baru' },
        { kode: 'B', nilai: 'baru' },
        { kode: 'C', nilai: 'sama' },
        { kode: 'Z', nilai: 'x' },
      ],
      keadaan,
    )
    assert.deepEqual(r.isi.map((i) => i.field.kode), ['A', 'B'])
    assert.deepEqual(r.tertimpa.map((x) => x.kode), ['B'])
  })

  it('mempertahankan perubahan saat muat ulang', () => {
    const e = { revert: false as const, nilai: 'x' }
    const edits = { A: e, B: e, C: e }
    const fields = [f('A'), f('B', { kendaraan: true }), f('C', { kendaraan: true, terkunci: true })]
    assert.deepEqual(Object.keys(pertahankanEdits(edits, fields, true)), ['A', 'B'])
    assert.deepEqual(Object.keys(pertahankanEdits(edits, fields, false)), ['A'])
  })
})
