import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { RequireAuth } from './auth/RequireAuth'
import { RequireMenu } from './auth/RequireMenu'
import { AppShell } from './layout/AppShell'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { PenomoranPage } from './pages/PenomoranPage'
import { SettingAliasRedirect } from './pages/SettingAliasRedirect'
import { StubPage } from './pages/StubPage'
import { UsersPage } from './pages/UsersPage'

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<RequireAuth />}>
            <Route element={<AppShell />}>
              <Route path="/" element={<DashboardPage />} />
              <Route
                path="/setting/users"
                element={
                  <RequireMenu>
                    <UsersPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/menu"
                element={
                  <RequireMenu>
                    <SettingAliasRedirect tab="menu" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/limit"
                element={
                  <RequireMenu>
                    <SettingAliasRedirect tab="limit" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/penomoran"
                element={
                  <RequireMenu>
                    <PenomoranPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/stub/:name"
                element={
                  <RequireMenu>
                    <StubPage />
                  </RequireMenu>
                }
              />
            </Route>
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}

export default App
