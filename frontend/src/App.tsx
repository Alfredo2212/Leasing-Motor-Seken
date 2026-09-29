import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { RequireAuth } from './auth/RequireAuth'
import { RequireMenu } from './auth/RequireMenu'
import { AppShell } from './layout/AppShell'
import { BankKasPage } from './pages/BankKasPage'
import { CoaPage } from './pages/CoaPage'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { MasterKreditPage } from './pages/MasterKreditPage'
import { MasterTellerPage } from './pages/MasterTellerPage'
import { KreditPage } from './pages/KreditPage'
import { AgunanPage } from './pages/AgunanPage'
import { NasabahPage } from './pages/NasabahPage'
import { DroppingPage } from './pages/DroppingPage'
import { OtorisasiPage } from './pages/OtorisasiPage'
import { ParameterPage } from './pages/ParameterPage'
import { PembukuanCoaRedirect } from './pages/PembukuanCoaRedirect'
import { PenomoranPage } from './pages/PenomoranPage'
import { ProdukPage } from './pages/ProdukPage'
import { PusatPage } from './pages/PusatPage'
import { SettingHubPage } from './pages/setting/SettingHubPage'
import { UserHakPage } from './pages/setting/UserHakPage'
import { UserLimitPage } from './pages/setting/UserLimitPage'
import { UserMenuPage } from './pages/setting/UserMenuPage'
import { UserProfilPage } from './pages/setting/UserProfilPage'
import { UsersListPage } from './pages/setting/UsersListPage'
import { StubPage } from './pages/StubPage'
import { TellerSetoranPage } from './pages/TellerSetoranPage'
import { TellerReversalPage } from './pages/TellerReversalPage'
import { TellerPelunasanPage } from './pages/TellerPelunasanPage'
import { EodPage } from './pages/EodPage'
import { JurnalPage } from './pages/JurnalPage'
import { GlPage } from './pages/GlPage'
import { CollectionJtoPage } from './pages/CollectionJtoPage'
import { CollectionKolekPage } from './pages/CollectionKolekPage'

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
                path="/setting"
                element={
                  <RequireMenu>
                    <SettingHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/users"
                element={
                  <RequireMenu>
                    <UsersListPage section="profil" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/users/baru"
                element={
                  <RequireMenu>
                    <UserProfilPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/users/:id"
                element={
                  <RequireMenu>
                    <UserProfilPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/menu"
                element={
                  <RequireMenu>
                    <UsersListPage section="menu" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/menu/:id"
                element={
                  <RequireMenu>
                    <UserMenuPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/hak"
                element={
                  <RequireMenu>
                    <UsersListPage section="hak" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/hak/:id"
                element={
                  <RequireMenu>
                    <UserHakPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/limit"
                element={
                  <RequireMenu>
                    <UsersListPage section="limit" />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/limit/:id"
                element={
                  <RequireMenu>
                    <UserLimitPage />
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
                path="/master/pusat"
                element={
                  <RequireMenu>
                    <PusatPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/produk"
                element={
                  <RequireMenu>
                    <ProdukPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/bank-kas"
                element={
                  <RequireMenu>
                    <BankKasPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/parameter"
                element={
                  <RequireMenu>
                    <ParameterPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/coa"
                element={
                  <RequireMenu>
                    <CoaPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/teller"
                element={
                  <RequireMenu>
                    <MasterTellerPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/kredit"
                element={
                  <RequireMenu>
                    <MasterKreditPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/coa"
                element={
                  <RequireMenu>
                    <PembukuanCoaRedirect />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/eod"
                element={
                  <RequireMenu>
                    <EodPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/jurnal"
                element={
                  <RequireMenu>
                    <JurnalPage />
                  </RequireMenu>
                }
              />
              <Route path="/stub/jurnal" element={<Navigate to="/pembukuan/jurnal" replace />} />
              <Route
                path="/pembukuan/gl"
                element={
                  <RequireMenu>
                    <GlPage />
                  </RequireMenu>
                }
              />
              <Route path="/stub/gl" element={<Navigate to="/pembukuan/gl" replace />} />
              <Route
                path="/collection/jto"
                element={
                  <RequireMenu>
                    <CollectionJtoPage />
                  </RequireMenu>
                }
              />
              <Route path="/stub/jto" element={<Navigate to="/collection/jto" replace />} />
              <Route
                path="/collection/kolek"
                element={
                  <RequireMenu>
                    <CollectionKolekPage />
                  </RequireMenu>
                }
              />
              <Route path="/stub/kolek" element={<Navigate to="/collection/kolek" replace />} />
              <Route
                path="/proses/nasabah"
                element={
                  <RequireMenu>
                    <NasabahPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/kredit"
                element={
                  <RequireMenu>
                    <KreditPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/dropping"
                element={
                  <RequireMenu>
                    <DroppingPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/otorisasi"
                element={
                  <RequireMenu>
                    <OtorisasiPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/agunan"
                element={
                  <RequireMenu>
                    <AgunanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/setoran"
                element={
                  <RequireMenu>
                    <TellerSetoranPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/reversal"
                element={
                  <RequireMenu>
                    <TellerReversalPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/pelunasan"
                element={
                  <RequireMenu>
                    <TellerPelunasanPage />
                  </RequireMenu>
                }
              />
              <Route path="/stub/nasabah" element={<Navigate to="/proses/nasabah" replace />} />
              <Route path="/stub/kredit" element={<Navigate to="/proses/kredit" replace />} />
              <Route path="/stub/dropping" element={<Navigate to="/proses/dropping" replace />} />
              <Route path="/stub/otorisasi" element={<Navigate to="/proses/otorisasi" replace />} />
              <Route path="/stub/agunan" element={<Navigate to="/proses/agunan" replace />} />
              <Route path="/stub/teller-setoran" element={<Navigate to="/teller/setoran" replace />} />
              <Route path="/stub/teller-reversal" element={<Navigate to="/teller/reversal" replace />} />
              <Route path="/stub/teller-pelunasan" element={<Navigate to="/teller/pelunasan" replace />} />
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
