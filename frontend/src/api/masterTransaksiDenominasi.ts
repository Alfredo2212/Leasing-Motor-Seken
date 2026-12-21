import { readJsonOrThrow } from './http'

export type MasterDenominasiCabangOption = {
  kodeCabang: string
  nama: string | null
}

export type KasKasanahDenominasiQty = {
  denominasiId: number
  nilai: number
  qty: number
}

export type MasterKasKasanahDenominasiState = {
  kodeCabang: string
  saldoKasKasanah: number
  pendingOtorKasKasanah: boolean
  pecahan: KasKasanahDenominasiQty[]
}

export function listMasterDenominasiCabang(): Promise<MasterDenominasiCabangOption[]> {
  return fetch('/api/master/transaksi/denominasi/cabang', { credentials: 'include' }).then((response) =>
    readJsonOrThrow<MasterDenominasiCabangOption[]>(response, 'Gagal memuat daftar cabang'),
  )
}

export function getMasterKasKasanahDenominasi(
  kodeCabang: string,
): Promise<MasterKasKasanahDenominasiState> {
  const q = new URLSearchParams({ kodeCabang })
  return fetch(`/api/master/transaksi/denominasi?${q.toString()}`, { credentials: 'include' }).then(
    (response) => readJsonOrThrow<MasterKasKasanahDenominasiState>(response, 'Gagal memuat denominasi'),
  )
}

export async function tambahMasterKasKasanahDenominasi(
  nilai: number,
): Promise<{ message: string; pecahan: KasKasanahDenominasiQty }> {
  const response = await fetch('/api/master/transaksi/denominasi/pecahan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ nilai }),
  })
  return readJsonOrThrow(response, 'Gagal menambah pecahan')
}

export async function hapusMasterKasKasanahDenominasi(id: number): Promise<{ message: string }> {
  const response = await fetch(`/api/master/transaksi/denominasi/pecahan/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal menghapus pecahan')
}

export async function setMasterKasKasanahDenominasi(payload: {
  kodeCabang: string
  items: { denominasiId: number; qty: number }[]
}): Promise<{ message: string; state: MasterKasKasanahDenominasiState }> {
  const response = await fetch('/api/master/transaksi/denominasi', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan denominasi')
}
