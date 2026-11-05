import { notifyMustChangePassword, notifySessionExpired } from '../auth/sessionExpiry'
import { licenseLockNotice } from '../license/licenseDisplay'

type MessageBody = {
  message?: string
  mustChangePassword?: boolean
}

export async function parseJsonSafe(
  response: Response,
): Promise<MessageBody & Record<string, unknown>> {
  try {
    return (await response.json()) as MessageBody & Record<string, unknown>
  } catch {
    return {}
  }
}

/**
 * Shared 401 / must-change 403 handling for credentials:include fetches.
 * Parses JSON once; throws Error with Indonesian message when not ok.
 */
export async function readJsonOrThrow<T>(
  response: Response,
  fallbackMessage: string,
): Promise<T> {
  const body = await parseJsonSafe(response)
  if (response.ok) {
    return body as T
  }

  const locked = licenseLockNotice(response.status, body)
  const message =
    locked ??
    (typeof body.message === 'string' && body.message.trim()
      ? body.message
      : fallbackMessage)

  if (locked) {
    notifySessionExpired(locked)
  } else if (response.status === 401) {
    notifySessionExpired(message)
  } else if (response.status === 403 && body.mustChangePassword) {
    notifyMustChangePassword(message)
  }

  throw new Error(message)
}
