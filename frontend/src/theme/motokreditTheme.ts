import type { ThemeConfig } from 'antd'
import { isValidHexColor } from '../branding/brandingDefaults'

/** Shared brand tokens — dipakai ConfigProvider & CSS variables */
export const brand = {
  colorPrimary: '#1967D2',
  colorPrimaryHover: '#1557B0',
  colorNavy: '#002D62',
  colorNavyDeep: '#001A3A',
  colorAccent: '#5BA3F0',
  colorText: '#1F2937',
  colorTextSecondary: '#6B7280',
  colorBorder: '#E5E7EB',
  colorBgLayout: '#F3F4F6',
  colorBgElevated: '#FFFFFF',
  fontFamily: "'Plus Jakarta Sans', 'Segoe UI', sans-serif",
  borderRadius: 10,
  borderRadiusLG: 16,
} as const

function parseHex(hex: string): [number, number, number] {
  const h = hex.replace('#', '')
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16)]
}

function toHex(r: number, g: number, b: number): string {
  return (
    '#' +
    [r, g, b]
      .map((x) =>
        Math.max(0, Math.min(255, Math.round(x)))
          .toString(16)
          .padStart(2, '0'),
      )
      .join('')
      .toUpperCase()
  )
}

/** Fallback ke #1967D2 bila kosong/invalid. */
export function resolveColorPrimary(value: string | null | undefined): string {
  if (isValidHexColor(value)) {
    return value!.toUpperCase()
  }
  return brand.colorPrimary
}

/** Fallback ke #001A3A (navy sidebar default) bila kosong/invalid. */
export function resolveColorSidebar(value: string | null | undefined): string {
  if (isValidHexColor(value)) {
    return value!.toUpperCase()
  }
  return brand.colorNavyDeep
}

/** Hover lebih gelap dari primary (mirip #1967D2 → #1557B0). */
export function derivePrimaryHover(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return toHex(r * 0.85, g * 0.85, b * 0.85)
}

/** Accent lebih terang untuk highlight merek (mirip #5BA3F0). */
export function deriveAccent(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return toHex(r + (255 - r) * 0.45, g + (255 - g) * 0.45, b + (255 - b) * 0.45)
}

export function derivePrimaryShadow(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return `0 4px 12px rgba(${r}, ${g}, ${b}, 0.35)`
}

/** Variasi lebih gelap untuk gradient sidebar (mid / deep). */
export function deriveSidebarMid(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return toHex(r * 0.78, g * 0.78, b * 0.82)
}

export function deriveSidebarDeep(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return toHex(r * 0.55, g * 0.55, b * 0.6)
}

function toRgbTriplet(hex: string): string {
  const [r, g, b] = parseHex(hex)
  return `${r}, ${g}, ${b}`
}

/** Terapkan CSS vars --mk-* ke :root (primary + sidebar). */
export function applyBrandCssVars(
  primaryHex: string,
  sidebarHex?: string | null,
): void {
  const primary = resolveColorPrimary(primaryHex)
  const sidebar = resolveColorSidebar(sidebarHex)
  const hover = derivePrimaryHover(primary)
  const accent = deriveAccent(primary)
  const sidebarMid = deriveSidebarMid(sidebar)
  const sidebarDeep = deriveSidebarDeep(sidebar)
  const root = document.documentElement
  root.style.setProperty('--mk-primary', primary)
  root.style.setProperty('--mk-primary-hover', hover)
  root.style.setProperty('--mk-accent', accent)
  root.style.setProperty('--mk-sidebar', sidebar)
  root.style.setProperty('--mk-sidebar-mid', sidebarMid)
  root.style.setProperty('--mk-sidebar-deep', sidebarDeep)
  root.style.setProperty('--mk-sidebar-rgb', toRgbTriplet(sidebar))
}

export function buildMotokreditTheme(
  primaryHex?: string | null,
  sidebarHex?: string | null,
): ThemeConfig {
  const colorPrimary = resolveColorPrimary(primaryHex)
  const colorSidebar = resolveColorSidebar(sidebarHex)
  return {
    token: {
      colorPrimary,
      colorInfo: colorPrimary,
      colorLink: colorPrimary,
      colorText: brand.colorText,
      colorTextSecondary: brand.colorTextSecondary,
      colorBorder: brand.colorBorder,
      colorBgLayout: brand.colorBgLayout,
      colorBgContainer: brand.colorBgElevated,
      fontFamily: brand.fontFamily,
      borderRadius: brand.borderRadius,
      borderRadiusLG: brand.borderRadiusLG,
      controlHeight: 42,
      controlHeightLG: 48,
    },
    components: {
      Button: {
        primaryShadow: derivePrimaryShadow(colorPrimary),
        fontWeight: 600,
      },
      Input: {
        controlHeight: 44,
        borderRadius: 8,
        paddingInline: 12,
      },
      Form: {
        labelColor: brand.colorText,
        labelFontSize: 14,
        verticalLabelPadding: '0 0 6px',
      },
      Checkbox: {
        colorPrimary,
      },
      Layout: {
        bodyBg: brand.colorBgLayout,
        headerBg: brand.colorBgElevated,
        siderBg: colorSidebar,
        triggerBg: brand.colorNavy,
      },
      Menu: {
        darkItemBg: 'transparent',
        darkSubMenuItemBg: 'transparent',
        darkItemSelectedBg: colorPrimary,
        itemBorderRadius: 10,
      },
    },
  }
}

/** Tema statis default — dipakai sebelum branding ter-load. */
export const motokreditTheme: ThemeConfig = buildMotokreditTheme(brand.colorPrimary)
