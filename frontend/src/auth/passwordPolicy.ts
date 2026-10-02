/**
 * Shared FE password policy — keep in sync with BE PasswordPolicy.
 * min 8, ≥1 uppercase, ≥1 lowercase, ≥1 digit, ≥1 symbol.
 */
export const PASSWORD_MIN_LENGTH = 8

export const PASSWORD_POLICY_MESSAGE =
  'Password minimal 8 karakter, mengandung huruf besar, huruf kecil, angka, dan simbol'

export const PASSWORD_SAME_AS_CURRENT_MESSAGE =
  'Password baru tidak boleh sama dengan password saat ini'

export function isPasswordValid(password: string | null | undefined): boolean {
  if (!password || password.length < PASSWORD_MIN_LENGTH) return false
  let hasUpper = false
  let hasLower = false
  let hasDigit = false
  let hasSymbol = false
  for (const ch of password) {
    const lower = ch.toLowerCase()
    const upper = ch.toUpperCase()
    if (lower !== upper) {
      // Letter (Unicode-aware, mirrors Character.isUpperCase / isLowerCase)
      if (ch === upper) hasUpper = true
      else hasLower = true
    } else if (ch >= '0' && ch <= '9') {
      hasDigit = true
    } else {
      hasSymbol = true
    }
  }
  return hasUpper && hasLower && hasDigit && hasSymbol
}

type Rule = {
  required?: boolean
  validator?: (_: unknown, value: string) => Promise<void>
  message?: string
}

/** Ant Design rules for a new/desired password field (policy). */
export function passwordPolicyRules(required = true, requiredMessage = 'Password wajib diisi') {
  const rules: Rule[] = []
  if (required) {
    rules.push({ required: true, message: requiredMessage })
  }
  rules.push({
    validator: async (_, value) => {
      if (!value) {
        if (required) throw new Error(requiredMessage)
        return
      }
      if (!isPasswordValid(value)) {
        throw new Error(PASSWORD_POLICY_MESSAGE)
      }
    },
  })
  return rules
}

/** Ensure new password ≠ current (client-side; BE also enforces). */
export function newPasswordDiffersFromOldRules(oldPasswordField = 'oldPassword') {
  return [
    ({ getFieldValue }: { getFieldValue: (name: string) => unknown }) => ({
      validator(_: unknown, value: string) {
        if (!value) return Promise.resolve()
        if (value === getFieldValue(oldPasswordField)) {
          return Promise.reject(new Error(PASSWORD_SAME_AS_CURRENT_MESSAGE))
        }
        return Promise.resolve()
      },
    }),
  ]
}
