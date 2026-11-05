/** Fallback display values when company branding fields are empty. */
export const DEFAULT_SYSTEM_NAME = 'MotoKredit'
export const DEFAULT_TAGLINE = 'Solusi Pembiayaan Motor Bekas'
/** Vendor legal name. Shown under product copyright; not the customer letterhead. */
export const VENDOR_LEGAL_NAME = 'PT Xentrix Teknologi Ind'

const HEX_PATTERN = /^#[0-9A-Fa-f]{6}$/

export function isValidHexColor(value: string | null | undefined): boolean {
  return Boolean(value && HEX_PATTERN.test(value))
}

export function resolveSystemName(value: string | null | undefined): string {
  const trimmed = value?.trim() ?? ''
  return trimmed || DEFAULT_SYSTEM_NAME
}

/** Custom tagline when set; otherwise the built-in default for UI display. */
export function resolveTagline(value: string | null | undefined): string {
  const trimmed = value?.trim() ?? ''
  return trimmed || DEFAULT_TAGLINE
}
