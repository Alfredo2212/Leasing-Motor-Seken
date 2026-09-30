import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { RequireAuth } from './auth/RequireAuth'
import { RequireMenu } from './auth/RequireMenu'
import { AppShell } from './layout/AppShell'
import { CoaPage } from './pages/CoaPage'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { MasterKreditPage } from './pages/MasterKreditPage'
import { MasterTellerPage } from './pages/MasterTellerPage'
import { KreditPage } from './pages/KreditPage'
import { AgunanPage } from './pages/AgunanPage'
import { NasabahPage } from './pages/NasabahPage'
import { DroppingPage } from './pages/DroppingPage'
import { OtorisasiPendingPage } from './pages/OtorisasiPendingPage'
import { OtorisasiPendingDetailPage } from './pages/OtorisasiPendingDetailPage'
import { OtorisasiHistoryPage } from './pages/OtorisasiHistoryPage'
import { JadwalAngsuranPage } from './pages/JadwalAngsuranPage'
import { PembukuanCoaRedirect } from './pages/PembukuanCoaRedirect'
import { PenomoranPage } from './pages/PenomoranPage'
import { ProdukPage } from './pages/ProdukPage'
import { MasterHubPage } from './pages/master/MasterHubPage'
import { AutoDebetPage } from './pages/master/AutoDebetPage'
import { JadwalKreditPage } from './pages/master/JadwalKreditPage'
import { HariLiburPage } from './pages/master/HariLiburPage'
import { KolektibilitasPage } from './pages/master/KolektibilitasPage'
import { PelunasanPage } from './pages/master/PelunasanPage'
import {
  MasterKreditLayout,
  MasterOperasionalLayout,
  MasterPembukuanLayout,
  MasterTellerLayout,
} from './pages/master/MasterGroupPages'
import { SettingHubPage } from './pages/setting/SettingHubPage'
import { UserHakPage } from './pages/setting/UserHakPage'
import { UserLimitPage } from './pages/setting/UserLimitPage'
import { UserMenuPage } from './pages/setting/UserMenuPage'
import { PenggunaAksesPage } from './pages/setting/PenggunaAksesPage'
import { UsersListPage } from './pages/setting/UsersListPage'
import { StubPage } from './pages/StubPage'
import { TellerSetoranPage } from './pages/TellerSetoranPage'
import { TellerPenarikanPage } from './pages/TellerPenarikanPage'
import { TellerPemindahbukuanPage } from './pages/TellerPemindahbukuanPage'
import { TellerPendapatanPage } from './pages/TellerPendapatanPage'
import { TellerBiayaPage } from './pages/TellerBiayaPage'
import { TellerKasKasanahPage } from './pages/TellerKasKasanahPage'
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
                    <PenggunaAksesPage />
                  </RequireMenu>
                }
              />
              <Route path="/setting/users/baru" element={<Navigate to="/setting/users" replace />} />
              <Route path="/setting/users/:id" element={<Navigate to="/setting/users" replace />} />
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
                path="/master"
                element={
                  <RequireMenu>
                    <MasterHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/operasional"
                element={
                  <RequireMenu>
                    <MasterOperasionalLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="hari-libur" replace />} />
                <Route path="hari-libur" element={<HariLiburPage />} />
              </Route>
              <Route
                path="/master/pembukuan"
                element={
                  <RequireMenu>
                    <MasterPembukuanLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="coa" replace />} />
                <Route path="coa" element={<CoaPage />} />
              </Route>
              <Route
                path="/master/teller"
                element={
                  <RequireMenu>
                    <MasterTellerLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="titipan-nasabah" replace />} />
                <Route path="titipan-nasabah" element={<MasterTellerPage />} />
                <Route path="kas" element={<MasterTellerPage />} />
                <Route path="setoran" element={<MasterTellerPage />} />
                <Route path="penarikan" element={<MasterTellerPage />} />
                <Route path="pendapatan" element={<MasterTellerPage />} />
                <Route path="biaya" element={<MasterTellerPage />} />
                <Route path="pemindahbukuan" element={<Navigate to="/master/teller/titipan-nasabah" replace />} />
                <Route path="biaya-tunai" element={<Navigate to="/master/teller/pendapatan" replace />} />
                <Route path="biaya-non-tunai" element={<Navigate to="/master/teller/biaya" replace />} />
                <Route path="coa" element={<Navigate to="/master/teller/titipan-nasabah" replace />} />
              </Route>
              <Route
                path="/master/kredit"
                element={
                  <RequireMenu>
                    <MasterKreditLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="produk" replace />} />
                <Route path="produk" element={<ProdukPage />} />
                <Route path="auto-debet" element={<AutoDebetPage />} />
                <Route path="jadwal-kredit" element={<JadwalKreditPage />} />
                <Route path="kolektibilitas" element={<KolektibilitasPage />} />
                <Route path="pelunasan" element={<PelunasanPage />} />
                <Route path="biaya" element={<MasterKreditPage />} />
              </Route>
              <Route path="/master/hari-libur" element={<Navigate to="/master/operasional/hari-libur" replace />} />
              <Route path="/master/coa" element={<Navigate to="/master/pembukuan/coa" replace />} />
              <Route path="/master/auto-debet" element={<Navigate to="/master/kredit/auto-debet" replace />} />
              <Route path="/master/jadwal-kredit" element={<Navigate to="/master/kredit/jadwal-kredit" replace />} />
              <Route path="/master/kolektibilitas" element={<Navigate to="/master/kredit/kolektibilitas" replace />} />
              <Route path="/master/pelunasan" element={<Navigate to="/master/kredit/pelunasan" replace />} />
              <Route path="/master/produk" element={<Navigate to="/master/kredit/produk" replace />} />
              <Route path="/master/parameter" element={<Navigate to="/master" replace />} />
              <Route path="/master/pusat" element={<Navigate to="/master" replace />} />
              <Route path="/master/bank-kas" element={<Navigate to="/master" replace />} />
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
                path="/otorisasi/pending"
                element={
                  <RequireMenu>
                    <OtorisasiPendingPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/otorisasi/pending/:id"
                element={
                  <RequireMenu>
                    <OtorisasiPendingDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/otorisasi/inbox"
                element={
                  <RequireMenu>
                    <OtorisasiHistoryPage mode="inbox" />
                  </RequireMenu>
                }
              />
              <Route
                path="/otorisasi/outbox"
                element={
                  <RequireMenu>
                    <OtorisasiHistoryPage mode="outbox" />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/otorisasi"
                element={<Navigate to="/otorisasi/pending" replace />}
              />
              <Route path="/stub/otorisasi" element={<Navigate to="/otorisasi/pending" replace />} />
              <Route
                path="/proses/agunan"
                element={
                  <RequireMenu>
                    <AgunanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/proses/jadwal"
                element={
                  <RequireMenu>
                    <JadwalAngsuranPage />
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
                path="/teller/penarikan"
                element={
                  <RequireMenu>
                    <TellerPenarikanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/pemindahbukuan"
                element={
                  <RequireMenu>
                    <TellerPemindahbukuanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/pendapatan"
                element={
                  <RequireMenu>
                    <TellerPendapatanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/biaya"
                element={
                  <RequireMenu>
                    <TellerBiayaPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/teller/kas-kasanah"
                element={
                  <RequireMenu>
                    <TellerKasKasanahPage />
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
              <Route path="/stub/agunan" element={<Navigate to="/proses/agunan" replace />} />
              <Route path="/stub/jadwal" element={<Navigate to="/proses/jadwal" replace />} />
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
