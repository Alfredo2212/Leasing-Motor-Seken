export type LoanBiayaStub = {
  jenisBiayaId?: number | null
  nama?: string
  nominal: number
}

export type KreditListItem = {
  id: number
  noReferensiInternal: string
  debtorId: number
  debtorCif: string | null
  debtorNama: string | null
  productId: number | null
  productKode: string | null
  status: string
  plafon: number | null
  tenorBulan: number | null
  nomorKontrak: string | null
  nomorRekeningKredit: string | null
  /** Dimensi filter cabang (home pembuat / cabang kontrak). */
  listCabang: string | null
  createdAt: string
}

export type LoanAgunanRingkas = {
  id: number
  jenisKendaraan: string | null
  merk: string | null
  tipe: string | null
  nomorPolisi: string | null
  nilaiTaksasi: number | null
  jumlahFoto: number
}

export type Kredit = {
  id: number
  noReferensiInternal: string
  debtorId: number
  debtorCif: string | null
  debtorNik: string | null
  debtorNama: string | null
  productId: number | null
  productKode: string | null
  productNama: string | null
  status: string
  metodeBunga: string
  tujuanPenggunaan: string | null
  hargaKendaraan: number | null
  uangMuka: number | null
  plafon: number | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  tanggalPengajuan: string | null
  targetPencairan: string | null
  tanggalMulai: string | null
  keterangan: string | null
  lastOtorKeterangan: string | null
  nomorKontrak: string | null
  nomorRekeningKredit: string | null
  kolSaatIni: number | null
  kolCif: number | null
  saldoPpkaTercatat: number | null
  biaya: LoanBiayaStub[]
  agunan: LoanAgunanRingkas[]
  ltvPercent: number | null
  ltvOver90: boolean | null
  createdAt: string
  updatedAt: string
}

export type KreditPayload = {
  debtorId: number
  productId?: number | null
  tujuanPenggunaan?: string | null
  hargaKendaraan?: number | null
  uangMuka?: number | null
  plafon?: number | null
  tenorBulan?: number | null
  sukuBungaFlat?: number | null
  tanggalPengajuan?: string | null
  targetPencairan?: string | null
  tanggalMulai?: string | null
  keterangan?: string | null
  biaya?: LoanBiayaStub[]
}

type MessageBody = {
  message?: string
}

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function listKredit(cabang?: string | null): Promise<KreditListItem[]> {
  const qs = new URLSearchParams()
  if (cabang != null && cabang.trim() !== '') qs.set('cabang', cabang.trim())
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/kredit${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat daftar kredit')
  }
  return (await response.json()) as KreditListItem[]
}

/** Lookup kredit untuk form Agunan — semua status. */
export async function lookupKredit(
  q?: string,
  opts?: { activeOnly?: boolean },
): Promise<KreditListItem[]> {
  const qs = new URLSearchParams()
  if (q != null && q.trim() !== '') qs.set('q', q.trim())
  if (opts?.activeOnly) qs.set('activeOnly', 'true')
  const url = `/api/kredit/lookup?${qs}`
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal mencari kredit')
  }
  return (await response.json()) as KreditListItem[]
}

/** Lookup kredit ACTIVE saja (teller transaksi picker). */
export async function lookupKreditActive(q: string): Promise<KreditListItem[]> {
  return lookupKredit(q, { activeOnly: true })
}

export type PeringatanKolGrup = {
  perluPeringatan: boolean
  kol: number | null
  cif: string | null
  nama: string | null
}

/** Baca saja. Sakelar mati, tanpa kredit aktif, atau KOL 1: perluPeringatan false. */
export async function cekPeringatanKolGrup(loanId: number): Promise<PeringatanKolGrup> {
  const response = await fetch(`/api/kredit/${loanId}/peringatan-kol`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal memeriksa peringatan KOL grup')
  }
  return body as PeringatanKolGrup
}

export async function getKredit(id: number): Promise<Kredit> {
  const response = await fetch(`/api/kredit/${id}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat detail kredit')
  }
  return (await response.json()) as Kredit
}

export async function createKredit(
  payload: KreditPayload,
): Promise<{ message: string; data: Kredit }> {
  const response = await fetch('/api/kredit', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal menyimpan draft kredit')
  }
  return body as { message: string; data: Kredit }
}

export async function updateKredit(
  id: number,
  payload: KreditPayload,
): Promise<{ message: string; data: Kredit }> {
  const response = await fetch(`/api/kredit/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal mengubah draft kredit')
  }
  return body as { message: string; data: Kredit }
}

export async function deleteKredit(id: number): Promise<{ message: string }> {
  const response = await fetch(`/api/kredit/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal menghapus draft kredit')
  }
  return body as { message: string }
}

export type JadwalPreviewAngsuranRow = {
  noAngsuran: number
  tglJatuhTempo: string
  pokok: number
  bunga: number
  total: number
  sisaPokokSetelah: number
  statusLabel: string
}

export type JadwalPreview = {
  loanId: number
  noReferensiInternal: string
  nomorKontrakNote: string
  debtorCif: string | null
  debtorNama: string | null
  productKode: string | null
  productNama: string | null
  loanStatus: string
  metodeBunga: string
  tujuanPenggunaan: string | null
  hargaKendaraan: number | null
  uangMuka: number | null
  plafon: number | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  tanggalPengajuan: string | null
  targetPencairan: string | null
  tanggalMulai: string | null
  tanggalSistem: string
  biaya: LoanBiayaStub[]
  agunan: LoanAgunanRingkas[]
  totalAngsuran: number
  angsuranPokokBulan: number
  angsuranBungaBulan: number
  totalAngsuranBulan: number
  jadwal: JadwalPreviewAngsuranRow[]
  catatan: string
}

/** Estimasi jadwal read-only — tidak menulis DB. */
export async function getJadwalPreview(loanId: number): Promise<JadwalPreview> {
  const response = await fetch(`/api/kredit/${loanId}/jadwal/preview`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal memuat preview jadwal angsuran')
  }
  return body as unknown as JadwalPreview
}

/** Baris jadwal resmi (persist) setelah otor Setuju → ACTIVE. */
export type InstallmentScheduleItem = {
  id: number
  noAngsuran: number
  tglJatuhTempo: string
  pokok: number
  bunga: number
  total: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  hariTunggak: number
  hariTunggakLibur: number
  status: string
}

/** Jadwal angsuran resmi dari DB. */
export async function getJadwal(loanId: number): Promise<InstallmentScheduleItem[]> {
  const response = await fetch(`/api/kredit/${loanId}/jadwal`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat jadwal angsuran')
  }
  return (await response.json()) as InstallmentScheduleItem[]
}
