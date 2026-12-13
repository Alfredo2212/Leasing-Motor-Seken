import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import type { LedgerLokalPersediaanHint } from '../api/transaksi.ts'
import {
  PESAN_DUPLIKAT_JUAL,
  applyJualKreditLine,
  duplicateJualIds,
  isJualPersediaan,
  jualKreditComplete,
  jualUnitMarker,
} from './ledgerLokalPersediaanJual.ts'

const hint: LedgerLokalPersediaanHint = {
  coaId: 15,
  leafUnderPersediaanKendaraan: true,
  units: [
    { id: 1, ringkasan: 'Motor Honda Beat B 1234 XY', harga: 1500000, kodeCabang: '001' },
    { id: 2, ringkasan: 'Motor Yamaha NMAX B 9999 ZZ', harga: 2500000, kodeCabang: '002' },
  ],
}

describe('jual tunai kendaraan di Ledger Lokal', () => {
  it('pemilih hanya untuk Kredit leaf persediaan', () => {
    assert.equal(isJualPersediaan(hint, 'C'), true)
    assert.equal(isJualPersediaan(hint, 'D'), false)
    assert.equal(
      isJualPersediaan({ ...hint, leafUnderPersediaanKendaraan: false }, 'C'),
      false,
    )
    assert.equal(isJualPersediaan(undefined, 'C'), false)
  })

  it('baris Kredit lengkap hanya bila unit, harga buku, dan cabang unit cocok', () => {
    assert.equal(
      jualKreditComplete({ persediaanId: 1, nominal: 1500000, kodeCabang: '001' }, hint),
      true,
    )
    assert.equal(
      jualKreditComplete({ persediaanId: 1, nominal: 1500000, kodeCabang: ' 001 ' }, hint),
      true,
    )
    assert.equal(jualKreditComplete({ nominal: 1500000, kodeCabang: '001' }, hint), false)
    assert.equal(
      jualKreditComplete({ persediaanId: 1, nominal: 1000, kodeCabang: '001' }, hint),
      false,
    )
    assert.equal(
      jualKreditComplete({ persediaanId: 1, nominal: 1500000, kodeCabang: '002' }, hint),
      false,
    )
  })

  it('payload Kredit mengunci nominal dan cabang, serta membawa persediaanId', () => {
    const line = applyJualKreditLine(
      {
        side: 'C' as const,
        coaId: 15,
        nominal: 1,
        keterangan: 'Jual',
        kodeCabang: '999',
      },
      2,
      hint,
    )
    assert.equal(line.persediaanId, 2)
    assert.equal(line.nominal, 2500000)
    assert.equal(line.kodeCabang, '002')
    assert.equal('rincianAbaId' in line, false)
  })

  it('unit yang sama pada dua baris Kredit ditolak, unit berbeda boleh', () => {
    assert.equal(duplicateJualIds([{ persediaanId: 1 }, { persediaanId: 2 }]).size, 0)
    const dup = duplicateJualIds([{ persediaanId: 1 }, { persediaanId: 1 }])
    assert.equal(dup.has(1), true)
    assert.match(PESAN_DUPLIKAT_JUAL, /Unit yang sama/)
  })

  it('penanda baris menyebut id unit', () => {
    assert.equal(jualUnitMarker(7), 'Jual unit #7')
    assert.equal(jualUnitMarker(null), null)
    assert.equal(jualUnitMarker(undefined), null)
  })
})
