import { readJsonOrThrow } from './http'

export type ModelFolder = {
  id: number
  label: string
  ikutCetak: boolean
  jumlahGambar: number
}

export type ModelAiPage = {
  modelVersion: number
  trainStatus: string
  trainError: string | null
  cekIntervalMenit: number
  cekHariKerja: number
  trainDiizinkan: boolean
  folders: ModelFolder[]
}

async function api<T>(url: string, init?: RequestInit, fallback = 'Permintaan Model AI gagal'): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: init?.body instanceof FormData ? undefined : { 'Content-Type': 'application/json' },
    ...init,
  })
  if (response.status === 204) {
    return undefined as T
  }
  return readJsonOrThrow<T>(response, fallback)
}

export function getModelAi(): Promise<ModelAiPage> {
  return api('/api/setting/model-ai-foto')
}

export function addModelFolder(label: string): Promise<ModelFolder> {
  return api('/api/setting/model-ai-foto/folders', {
    method: 'POST',
    body: JSON.stringify({ label }),
  })
}

export function setFolderCetak(id: number, ikutCetak: boolean): Promise<ModelFolder> {
  return api(`/api/setting/model-ai-foto/folders/${id}`, {
    method: 'PATCH',
    body: JSON.stringify({ ikutCetak }),
  })
}

export function deleteModelFolder(id: number): Promise<void> {
  return api(`/api/setting/model-ai-foto/folders/${id}`, { method: 'DELETE' })
}

export async function uploadTrainImage(folderId: number, file: File): Promise<void> {
  const body = new FormData()
  body.append('file', file)
  await api(`/api/setting/model-ai-foto/folders/${folderId}/files`, { method: 'POST', body })
}

export function getCekUlang(): Promise<{ intervalMenit: number; hariKerja: number }> {
  return api('/api/setting/model-ai-foto/jadwal')
}

export function saveCekUlang(
  intervalMenit: number,
  hariKerja: number,
): Promise<{ intervalMenit: number; hariKerja: number }> {
  return api('/api/setting/model-ai-foto/jadwal', {
    method: 'PUT',
    body: JSON.stringify({ intervalMenit, hariKerja }),
  })
}

export function trainModel(source: string, lookbackHariKerja?: number): Promise<void> {
  return api('/api/setting/model-ai-foto/train', {
    method: 'POST',
    body: JSON.stringify({ source, lookbackHariKerja: lookbackHariKerja ?? null }),
  })
}
