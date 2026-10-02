import { App as AntApp, ConfigProvider } from 'antd'
import idID from 'antd/locale/id_ID'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'
import { installInterfaceMutationAudit } from './audit/interfaceAudit'
import './styles/global.css'
import { motokreditTheme } from './theme/motokreditTheme'

installInterfaceMutationAudit()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider locale={idID} theme={motokreditTheme}>
      {/* Ant App holder: message/Modal/notification tetap tampil setelah ganti mode list/form */}
      <AntApp>
        <App />
      </AntApp>
    </ConfigProvider>
  </StrictMode>,
)
