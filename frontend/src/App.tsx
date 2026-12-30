import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { NotificationFeedProvider } from './notifications/NotificationFeedContext'
import { RequireAuth } from './auth/RequireAuth'
import { RequireMenu } from './auth/RequireMenu'
import { RequirePasswordOk } from './auth/RequirePasswordOk'
import { SessionGuards } from './auth/SessionGuards'
import { AppShell } from './layout/AppShell'
import { CoaPage } from './pages/CoaPage'
import { CoaWarnaPage } from './pages/master/CoaWarnaPage'
import { MasterPembukuanInventarisPage } from './pages/master/MasterPembukuanInventarisPage'
import { MasterPembukuanBddPage } from './pages/master/MasterPembukuanBddPage'
import { MasterPembukuanPersediaanPage } from './pages/master/MasterPembukuanPersediaanPage'
import { ChangePasswordPage } from './pages/ChangePasswordPage'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { MasterKreditPage } from './pages/MasterKreditPage'
import { MasterTransaksiPage } from './pages/MasterTransaksiPage'
import { MasterTransaksiDenominasiPage } from './pages/MasterTransaksiDenominasiPage'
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
import { KehadiranPage } from './pages/master/KehadiranPage'
import { MasterCabangPage } from './pages/master/MasterCabangPage'
import { MasterLaporanListPage } from './pages/master/MasterLaporanListPage'
import { MasterLaporanScopePage } from './pages/master/MasterLaporanScopePage'
import { LaporanKehadiranPage } from './pages/pelaporan/LaporanKehadiranPage'
import { LaporanCollectorDetailPage } from './pages/pelaporan/LaporanCollectorDetailPage'
import { LaporanCollectorListPage } from './pages/pelaporan/LaporanCollectorListPage'
import { BapLayout } from './pages/pengajuan/BapLayout'
import { FotoAgunanDetailPage } from './pages/pengajuan/FotoAgunanDetailPage'
import { FotoAgunanListPage } from './pages/pengajuan/FotoAgunanListPage'
import { LaporanBapDetailPage } from './pages/pengajuan/LaporanBapDetailPage'
import { DenahDetailPage } from './pages/pengajuan/DenahDetailPage'
import { DenahListPage } from './pages/pengajuan/DenahListPage'
import { LaporanBapListPage } from './pages/pengajuan/LaporanBapListPage'
import { ScoringListPage } from './pages/pengajuan/scoring/ScoringListPage'
import { ScoringWizardPage } from './pages/pengajuan/scoring/ScoringWizardPage'
import { SuratPkDetailPage } from './pages/pengajuan/suratpk/SuratPkDetailPage'
import { SuratPkListPage } from './pages/pengajuan/suratpk/SuratPkListPage'
import { SuratPkMappingPage } from './pages/pengajuan/suratpk/SuratPkMappingPage'
import { MasterPengajuanBapPage } from './pages/master/MasterPengajuanBapPage'
import { KolektibilitasPage } from './pages/master/KolektibilitasPage'
import { PelunasanPage } from './pages/master/PelunasanPage'
import { PeringatanKreditPage } from './pages/master/PeringatanKreditPage'
import {
  MasterKreditLayout,
  MasterLainnyaLayout,
  MasterOperasionalLayout,
  MasterPengajuanLayout,
  MasterPembukuanLayout,
  MasterTransaksiLayout,
} from './pages/master/MasterGroupPages'
import { MasterLainnyaCollectorPage } from './pages/master/MasterLainnyaCollectorPage'
import { MasterLainnyaOtorisasiEmailPage } from './pages/master/MasterLainnyaOtorisasiEmailPage'
import { MasterScoringParameterPage } from './pages/master/MasterScoringParameterPage'
import { SettingHubPage } from './pages/setting/SettingHubPage'
import { SettingKeamananLayout } from './pages/setting/SettingKeamananLayout'
import { PengaturanSistemPage } from './pages/setting/PengaturanSistemPage'
import { LisensiPage } from './pages/setting/LisensiPage'
import { JadwalOtomatisasiPage } from './pages/setting/JadwalOtomatisasiPage'
import { ModelAiFotoPage } from './pages/setting/ModelAiFotoPage'
import { SmtpSettingsPage } from './pages/setting/SmtpSettingsPage'
import { KolomLaporanPage } from './pages/setting/KolomLaporanPage'
import { SessionIdlePage } from './pages/setting/SessionIdlePage'
import { UserHakPage } from './pages/setting/UserHakPage'
import { UserLimitPage } from './pages/setting/UserLimitPage'
import { UserMenuPage } from './pages/setting/UserMenuPage'
import { PenggunaAksesPage } from './pages/setting/PenggunaAksesPage'
import { UsersListPage } from './pages/setting/UsersListPage'
import { StubPage } from './pages/StubPage'
import { TransaksiHubPage } from './pages/transaksi/TransaksiHubPage'
import { TransaksiSetoranPage } from './pages/TransaksiSetoranPage'
import { TransaksiPenarikanPage } from './pages/TransaksiPenarikanPage'
import { TransaksiPemindahbukuanPage } from './pages/TransaksiPemindahbukuanPage'
import { TransaksiPendapatanPage } from './pages/TransaksiPendapatanPage'
import { TransaksiBiayaPage } from './pages/TransaksiBiayaPage'
import { TransaksiKasKasanahPage } from './pages/TransaksiKasKasanahPage'
import { TransaksiLedgerLokalPage } from './pages/TransaksiLedgerLokalPage'
import { TransaksiReversalPage } from './pages/TransaksiReversalPage'
import { TransaksiPelunasanPage } from './pages/TransaksiPelunasanPage'
import { EodPage } from './pages/EodPage'
import { JurnalPage } from './pages/JurnalPage'
import { GlPage } from './pages/GlPage'
import { ProsesPinjamHubPage } from './pages/proses/ProsesPinjamHubPage'
import { OtorisasiHubPage } from './pages/otorisasi/OtorisasiHubPage'
import { PelaporanHubPage } from './pages/pelaporan/PelaporanHubPage'
import { LaporanAngsuranPage } from './pages/pelaporan/LaporanAngsuranPage'
import { LaporanAgunanDetailPage } from './pages/pelaporan/LaporanAgunanDetailPage'
import { LaporanAgunanPage } from './pages/pelaporan/LaporanAgunanPage'
import { LaporanLabaRugiDetailPage } from './pages/pelaporan/LaporanLabaRugiDetailPage'
import { LaporanLabaRugiPage } from './pages/pelaporan/LaporanLabaRugiPage'
import { LaporanNasabahDetailPage } from './pages/pelaporan/LaporanNasabahDetailPage'
import { LaporanNasabahPage } from './pages/pelaporan/LaporanNasabahPage'
import { LaporanNeracaDetailPage } from './pages/pelaporan/LaporanNeracaDetailPage'
import { LaporanNeracaPage } from './pages/pelaporan/LaporanNeracaPage'
import { LaporanTransaksiDetailPage } from './pages/pelaporan/LaporanTransaksiDetailPage'
import { LaporanTransaksiPage } from './pages/pelaporan/LaporanTransaksiPage'
import { NominatifKreditDetailPage } from './pages/pelaporan/NominatifKreditDetailPage'
import { NominatifKreditPage } from './pages/pelaporan/NominatifKreditPage'
import { LaporanInventarisPage } from './pages/pelaporan/LaporanInventarisPage'
import { LaporanBddPage } from './pages/pelaporan/LaporanBddPage'
import { LaporanPersediaanPage } from './pages/pelaporan/LaporanPersediaanPage'
import { LaporanKasKasanahPage } from './pages/pelaporan/LaporanKasKasanahPage'
import { AuditHubPage } from './pages/audit/AuditHubPage'
import { AuditLogViewerPage } from './pages/audit/AuditLogViewerPage'
import { BackupDatabasePage } from './pages/backup/BackupDatabasePage'
import { BackupHubPage } from './pages/backup/BackupHubPage'
import { BackupUploadsPage } from './pages/backup/BackupUploadsPage'
import { RestoreDatabasePage } from './pages/backup/RestoreDatabasePage'
import { RestoreUploadsPage } from './pages/backup/RestoreUploadsPage'
import { MenuPlaceholderPage } from './pages/hub/MenuPlaceholderPage'
import { PengajuanHubPage } from './pages/pengajuan/PengajuanHubPage'
import { RincianAbaPage } from './pages/pembukuan/RincianAbaPage'
import { TransaksiInventarisPage } from './pages/pembukuan/TransaksiInventarisPage'
import { TransaksiBddPage } from './pages/pembukuan/TransaksiBddPage'
import { TransaksiPersediaanPage } from './pages/pembukuan/TransaksiPersediaanPage'
import { BantuanHubPage } from './pages/bantuan/BantuanHubPage'
import { BantuanGuidePage } from './pages/bantuan/BantuanGuidePage'

/** Redirect lama /teller/* → /transaksi/* (preserve subpath + query). */
function RedirectTellerToTransaksi() {
  const location = useLocation()
  const to = `${location.pathname.replace(/^\/teller/, '/transaksi')}${location.search}${location.hash}`
  return <Navigate to={to} replace />
}

/** Redirect lama /master/teller/* → /master/transaksi/* (preserve subpath + query). */
function RedirectMasterTellerToTransaksi() {
  const location = useLocation()
  const to = `${location.pathname.replace(/^\/master\/teller/, '/master/transaksi')}${location.search}${location.hash}`
  return <Navigate to={to} replace />
}

/** Redirect lama /pelaporan/transaksi-teller → /pelaporan/transaksi (preserve subpath + query). */
function RedirectPelaporanTransaksiTeller() {
  const location = useLocation()
  const to = `${location.pathname.replace(
    /^\/pelaporan\/transaksi-teller/,
    '/pelaporan/transaksi',
  )}${location.search}${location.hash}`
  return <Navigate to={to} replace />
}

function App() {
  return (
    <AuthProvider>
      <NotificationFeedProvider>
      <BrowserRouter>
        <SessionGuards />
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<RequireAuth />}>
            <Route path="/ganti-password" element={<ChangePasswordPage />} />
            <Route element={<RequirePasswordOk />}>
              <Route element={<AppShell />}>
              <Route path="/" element={<DashboardPage />} />
              <Route path="/bantuan" element={<BantuanHubPage />} />
              <Route path="/bantuan/:guideId" element={<BantuanGuidePage />} />
              <Route path="/stub/bantuan" element={<Navigate to="/bantuan" replace />} />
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
                path="/setting/sistem"
                element={
                  <RequireMenu>
                    <PengaturanSistemPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/kolom-laporan"
                element={
                  <RequireMenu>
                    <KolomLaporanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/keamanan"
                element={
                  <RequireMenu>
                    <SettingKeamananLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="sesi" replace />} />
                <Route path="sesi" element={<SessionIdlePage />} />
              </Route>
              <Route
                path="/master"
                element={
                  <RequireMenu>
                    <MasterHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/laporan"
                element={
                  <RequireMenu>
                    <MasterLaporanListPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/laporan/:id"
                element={
                  <RequireMenu>
                    <MasterLaporanScopePage />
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
                <Route path="cabang" element={<MasterCabangPage />} />
                <Route path="kehadiran" element={<KehadiranPage />} />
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
                <Route path="warna-coa" element={<CoaWarnaPage />} />
                <Route path="inventaris" element={<MasterPembukuanInventarisPage />} />
                <Route path="bdd" element={<MasterPembukuanBddPage />} />
                <Route path="persediaan" element={<MasterPembukuanPersediaanPage />} />
              </Route>
              <Route
                path="/master/transaksi"
                element={
                  <RequireMenu>
                    <MasterTransaksiLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="titipan-nasabah" replace />} />
                <Route path="titipan-nasabah" element={<MasterTransaksiPage />} />
                <Route path="kas" element={<MasterTransaksiPage />} />
                <Route path="denominasi" element={<MasterTransaksiDenominasiPage />} />
                <Route path="non-tunai" element={<MasterTransaksiPage />} />
                <Route path="setoran" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="penarikan" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="pendapatan" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="biaya" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="pemindahbukuan" element={<Navigate to="/master/transaksi/titipan-nasabah" replace />} />
                <Route path="biaya-tunai" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="biaya-non-tunai" element={<Navigate to="/master/transaksi/non-tunai" replace />} />
                <Route path="coa" element={<Navigate to="/master/transaksi/titipan-nasabah" replace />} />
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
                <Route path="peringatan-kredit" element={<PeringatanKreditPage />} />
                <Route path="surat-pk" element={<SuratPkMappingPage />} />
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
              <Route path="/master/teller/*" element={<RedirectMasterTellerToTransaksi />} />
              <Route path="/master/teller" element={<Navigate to="/master/transaksi" replace />} />
              <Route
                path="/pengajuan"
                element={
                  <RequireMenu>
                    <PengajuanHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/bap"
                element={
                  <RequireMenu>
                    <BapLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<LaporanBapListPage />} />
                <Route path="foto" element={<FotoAgunanListPage />} />
                <Route path="foto/:id" element={<FotoAgunanDetailPage />} />
                <Route path="baru" element={<LaporanBapDetailPage />} />
                <Route path=":id" element={<LaporanBapDetailPage />} />
              </Route>
              <Route
                path="/pengajuan/denah"
                element={
                  <RequireMenu>
                    <DenahListPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/denah/:debiturId"
                element={
                  <RequireMenu>
                    <DenahDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/checklist"
                element={
                  <RequireMenu>
                    <MenuPlaceholderPage title="Checklist Kredit" message="Dalam Pengembangan" />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/scoring"
                element={
                  <RequireMenu>
                    <ScoringListPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/scoring/baru"
                element={
                  <RequireMenu>
                    <ScoringWizardPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/scoring/:id"
                element={
                  <RequireMenu>
                    <ScoringWizardPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/surat-pk"
                element={
                  <RequireMenu>
                    <SuratPkListPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pengajuan/surat-pk/:id"
                element={
                  <RequireMenu>
                    <SuratPkDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/lisensi"
                element={
                  <RequireMenu>
                    <LisensiPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/jadwal-otomatisasi"
                element={
                  <RequireMenu>
                    <JadwalOtomatisasiPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/model-ai-foto-agunan"
                element={
                  <RequireMenu>
                    <ModelAiFotoPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/setting/smtp"
                element={
                  <RequireMenu>
                    <SmtpSettingsPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/master/pengajuan-kredit"
                element={
                  <RequireMenu>
                    <MasterPengajuanLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="/master/pengajuan-kredit/laporan-bap" replace />} />
                <Route path="laporan-bap" element={<MasterPengajuanBapPage />} />
              </Route>
              <Route
                path="/master/lainnya"
                element={
                  <RequireMenu>
                    <MasterLainnyaLayout />
                  </RequireMenu>
                }
              >
                <Route index element={<Navigate to="collector" replace />} />
                <Route path="collector" element={<MasterLainnyaCollectorPage />} />
                <Route path="otorisasi-email" element={<MasterLainnyaOtorisasiEmailPage />} />
              </Route>
              <Route
                path="/master/scoring"
                element={
                  <RequireMenu>
                    <MasterScoringParameterPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/kehadiran"
                element={
                  <RequireMenu>
                    <LaporanKehadiranPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/collector"
                element={
                  <RequireMenu>
                    <LaporanCollectorListPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/collector/:cif"
                element={
                  <RequireMenu>
                    <LaporanCollectorDetailPage />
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
                path="/pembukuan/rincian-aba"
                element={
                  <RequireMenu>
                    <RincianAbaPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/inventaris"
                element={
                  <RequireMenu>
                    <TransaksiInventarisPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/bdd"
                element={
                  <RequireMenu>
                    <TransaksiBddPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pembukuan/persediaan"
                element={
                  <RequireMenu>
                    <TransaksiPersediaanPage />
                  </RequireMenu>
                }
              />
              <Route path="/pembukuan/eod" element={<Navigate to="/eod" replace />} />
              <Route path="/pembukuan/jurnal" element={<Navigate to="/pelaporan/jurnal" replace />} />
              <Route path="/pembukuan/gl" element={<Navigate to="/pelaporan/buku-besar" replace />} />
              <Route path="/stub/jurnal" element={<Navigate to="/pelaporan/jurnal" replace />} />
              <Route path="/stub/gl" element={<Navigate to="/pelaporan/buku-besar" replace />} />
              <Route path="/collection" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/collection/*" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/collection/jto" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/collection/kolek" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/stub/jto" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/stub/kolek" element={<Navigate to="/pelaporan/angsuran" replace />} />
              <Route path="/stub/laporan" element={<Navigate to="/pelaporan/jurnal" replace />} />
              <Route
                path="/eod"
                element={
                  <RequireMenu>
                    <EodPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan"
                element={
                  <RequireMenu>
                    <PelaporanHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/jurnal"
                element={
                  <RequireMenu>
                    <JurnalPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/buku-besar"
                element={
                  <RequireMenu>
                    <GlPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/angsuran"
                element={
                  <RequireMenu>
                    <LaporanAngsuranPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/nominatif-kredit"
                element={
                  <RequireMenu>
                    <NominatifKreditPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/nominatif-kredit/:loanContractId"
                element={
                  <RequireMenu>
                    <NominatifKreditDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/nasabah"
                element={
                  <RequireMenu>
                    <LaporanNasabahPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/nasabah/:debiturId"
                element={
                  <RequireMenu>
                    <LaporanNasabahDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/agunan"
                element={
                  <RequireMenu>
                    <LaporanAgunanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/agunan/:agunanId"
                element={
                  <RequireMenu>
                    <LaporanAgunanDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/transaksi-teller/*"
                element={<RedirectPelaporanTransaksiTeller />}
              />
              <Route
                path="/pelaporan/transaksi-teller"
                element={<RedirectPelaporanTransaksiTeller />}
              />
              <Route
                path="/pelaporan/transaksi"
                element={
                  <RequireMenu>
                    <LaporanTransaksiPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/transaksi/:kodeTransaksi"
                element={
                  <RequireMenu>
                    <LaporanTransaksiDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/neraca"
                element={
                  <RequireMenu>
                    <LaporanNeracaPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/neraca/:section"
                element={
                  <RequireMenu>
                    <LaporanNeracaDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/laba-rugi"
                element={
                  <RequireMenu>
                    <LaporanLabaRugiPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/laba-rugi/:section"
                element={
                  <RequireMenu>
                    <LaporanLabaRugiDetailPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/inventaris"
                element={
                  <RequireMenu>
                    <LaporanInventarisPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/bdd"
                element={
                  <RequireMenu>
                    <LaporanBddPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/persediaan"
                element={
                  <RequireMenu>
                    <LaporanPersediaanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/pelaporan/kas-kasanah"
                element={
                  <RequireMenu>
                    <LaporanKasKasanahPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/backup"
                element={
                  <RequireMenu>
                    <BackupHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/backup/database"
                element={
                  <RequireMenu>
                    <BackupDatabasePage />
                  </RequireMenu>
                }
              />
              <Route
                path="/backup/restore-database"
                element={
                  <RequireMenu>
                    <RestoreDatabasePage />
                  </RequireMenu>
                }
              />
              <Route
                path="/backup/uploads"
                element={
                  <RequireMenu>
                    <BackupUploadsPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/backup/restore-uploads"
                element={
                  <RequireMenu>
                    <RestoreUploadsPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/audit"
                element={
                  <RequireMenu>
                    <AuditHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/audit/interface"
                element={
                  <RequireMenu>
                    <AuditLogViewerPage kind="interface" />
                  </RequireMenu>
                }
              />
              <Route
                path="/audit/database"
                element={
                  <RequireMenu>
                    <AuditLogViewerPage kind="database" />
                  </RequireMenu>
                }
              />
              <Route
                path="/audit/backend"
                element={
                  <RequireMenu>
                    <AuditLogViewerPage kind="backend" />
                  </RequireMenu>
                }
              />
              <Route path="/stub/log" element={<Navigate to="/audit" replace />} />
              <Route
                path="/proses"
                element={
                  <RequireMenu>
                    <ProsesPinjamHubPage />
                  </RequireMenu>
                }
              />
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
                path="/otorisasi"
                element={
                  <RequireMenu>
                    <OtorisasiHubPage />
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
                path="/proses/pelunasan"
                element={
                  <RequireMenu>
                    <TransaksiPelunasanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi"
                element={
                  <RequireMenu>
                    <TransaksiHubPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/setoran"
                element={
                  <RequireMenu>
                    <TransaksiSetoranPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/penarikan"
                element={
                  <RequireMenu>
                    <TransaksiPenarikanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/pemindahbukuan"
                element={
                  <RequireMenu>
                    <TransaksiPemindahbukuanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/pendapatan"
                element={
                  <RequireMenu>
                    <TransaksiPendapatanPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/biaya"
                element={
                  <RequireMenu>
                    <TransaksiBiayaPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/kas-kasanah"
                element={
                  <RequireMenu>
                    <TransaksiKasKasanahPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/ledger-lokal"
                element={
                  <RequireMenu>
                    <TransaksiLedgerLokalPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/reversal"
                element={
                  <RequireMenu>
                    <TransaksiReversalPage />
                  </RequireMenu>
                }
              />
              <Route
                path="/transaksi/pelunasan"
                element={<Navigate to="/proses/pelunasan" replace />}
              />
              <Route path="/teller/*" element={<RedirectTellerToTransaksi />} />
              <Route path="/teller" element={<Navigate to="/transaksi/setoran" replace />} />
              <Route path="/stub/nasabah" element={<Navigate to="/proses/nasabah" replace />} />
              <Route path="/stub/kredit" element={<Navigate to="/proses/kredit" replace />} />
              <Route path="/stub/dropping" element={<Navigate to="/proses/dropping" replace />} />
              <Route path="/stub/agunan" element={<Navigate to="/proses/agunan" replace />} />
              <Route path="/stub/jadwal" element={<Navigate to="/proses/jadwal" replace />} />
              <Route path="/stub/transaksi-setoran" element={<Navigate to="/transaksi/setoran" replace />} />
              <Route path="/stub/transaksi-reversal" element={<Navigate to="/transaksi/reversal" replace />} />
              <Route path="/stub/transaksi-pelunasan" element={<Navigate to="/proses/pelunasan" replace />} />
              <Route path="/stub/teller-setoran" element={<Navigate to="/transaksi/setoran" replace />} />
              <Route path="/stub/teller-reversal" element={<Navigate to="/transaksi/reversal" replace />} />
              <Route path="/stub/teller-pelunasan" element={<Navigate to="/proses/pelunasan" replace />} />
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
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
      </NotificationFeedProvider>
    </AuthProvider>
  )
}

export default App
