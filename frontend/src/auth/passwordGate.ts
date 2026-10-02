import type { UserMe } from '../api/auth'

/** True when BE requires a password change before using the app. */
export function requiresPasswordChange(user: UserMe | null | undefined): boolean {
  if (!user) return false
  return Boolean(user.mustChangePassword || user.passwordExpired)
}
