export type CoaNode = {
  id: number
  kode: string
  nama: string
  keterangan: string | null
  level: number
  parentId: number | null
  rootLocked: boolean
  amortisasi: boolean
  usedFlag: boolean
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

async function apiList<T>(url: string): Promise<T[]> {
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat data')
  }
  return (await response.json()) as T[]
}

export async function listCoaRoots(): Promise<CoaNode[]> {
  return apiList('/api/master/coa')
}

export async function getMasterTellerStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/teller', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Teller')
  }
  return body as { message: string; status: string }
}

export async function getMasterKreditStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/kredit-mapping', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Kredit')
  }
  return body as { message: string; status: string }
}
