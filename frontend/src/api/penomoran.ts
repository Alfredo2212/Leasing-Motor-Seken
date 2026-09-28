export type PenomoranSettings = {
  kodeTengahKontrak: string
  prefixRekening: string
  kontrakPernahTerbit: boolean
  rekeningPernahTerbit: boolean
  kodeTengahLocked: boolean
  prefixLocked: boolean
  previewKontrak: string
  previewRekening: string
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

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Permintaan gagal')
  }
  return body as T
}

export async function getPenomoran(): Promise<PenomoranSettings> {
  return api<PenomoranSettings>('/api/penomoran')
}

export async function updatePenomoran(payload: {
  kodeTengahKontrak: string
  prefixRekening: string
}): Promise<{ message: string; penomoran: PenomoranSettings }> {
  return api('/api/penomoran', { method: 'PUT', body: JSON.stringify(payload) })
}
