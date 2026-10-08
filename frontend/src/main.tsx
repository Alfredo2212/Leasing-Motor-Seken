import { App as AntApp, ConfigProvider } from 'antd'
import idID from 'antd/locale/id_ID'
import { StrictMode, useMemo } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import { installInterfaceMutationAudit } from './audit/interfaceAudit'
import { BrandingProvider, useBranding } from './branding/BrandingContext'
import './styles/global.css'
import { buildMotokreditTheme } from './theme/motokreditTheme'

installInterfaceMutationAudit()

function ThemedApp() {
  const { colorPrimary, colorSidebar } = useBranding()
  const theme = useMemo(
    () => buildMotokreditTheme(colorPrimary, colorSidebar),
    [colorPrimary, colorSidebar],
  )

  return (
    <ConfigProvider locale={idID} theme={theme}>
      {/* Ant App holder: message/Modal/notification tetap tampil setelah ganti mode list/form */}
      <AntApp>
        <App />
      </AntApp>
    </ConfigProvider>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrandingProvider>
      <ThemedApp />
    </BrandingProvider>
  </StrictMode>,
)
