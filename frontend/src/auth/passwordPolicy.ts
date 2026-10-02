/**
 * Shared FE password policy — keep in sync with BE PasswordPolicy.
 * min 8, ≥1 uppercase, ≥1 lowercase, ≥1 digit, ≥1 symbol.
 */
export const PASSWORD_MIN_LENGTH = 8

export const PASSWORD_POLICY_MESSAGE =
  'Password minimal 8 karakter, mengandung huruf besar, huruf kecil, angka, dan simbol'

export function isPasswordValid(password: string | null | undefined): boolean {
  if (!password || password.length < PASSWORD_MIN_LENGTH) return false
  let hasUpper = false
  let hasLower = false
  let hasDigit = false
  let hasSymbol = false
  for (const ch of password) {
    if (ch >= 'A' && ch <= 'Z') hasUpper = true
    else if (ch >= 'a' && ch <= 'z') hasLower = true
    else if (ch >= '0' && ch <= '9') hasDigit = true
    else hasSymbol = true
  }
  return hasUpper && hasLower && hasDigit && hasSymbol
}

export function passwordPolicyRules(required = true) {
  const rules: Array<{
    required?: boolean
    validator?: (_: unknown, value: string) => Promise<void>
    message?: string
  }> = []
  if (required) {
    rules.push({ required: true, message: 'Password wajib diisi' })
  }
  rules.push({
    validator: async (_, value) => {
      if (!value) {
        if (required) throw new Error('Password wajib diisi')
        return
      }
      if (!isPasswordValid(value)) {
        throw new Error(PASSWORD_POLICY_MESSAGE)
      }
    },
  })
  return rules
}
