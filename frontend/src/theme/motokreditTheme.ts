import type { ThemeConfig } from 'antd'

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

export const motokreditTheme: ThemeConfig = {
  token: {
    colorPrimary: brand.colorPrimary,
    colorInfo: brand.colorPrimary,
    colorLink: brand.colorPrimary,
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
      primaryShadow: '0 4px 12px rgba(25, 103, 210, 0.35)',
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
      colorPrimary: brand.colorPrimary,
    },
    Layout: {
      bodyBg: brand.colorBgLayout,
      headerBg: brand.colorBgElevated,
      siderBg: brand.colorNavyDeep,
      triggerBg: brand.colorNavy,
    },
    Menu: {
      darkItemBg: 'transparent',
      darkSubMenuItemBg: 'transparent',
      darkItemSelectedBg: brand.colorPrimary,
      itemBorderRadius: 10,
    },
  },
}
