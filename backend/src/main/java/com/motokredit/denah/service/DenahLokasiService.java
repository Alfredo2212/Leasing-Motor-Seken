package com.motokredit.denah.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.debitur.service.FileStorageService;
import com.motokredit.debitur.service.Koordinat;
import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.domain.DenahLokasiTitik;
import com.motokredit.denah.repo.DenahLokasiTitikRepository;
import com.motokredit.denah.service.DenahPdfWriter.Halaman;
import com.motokredit.denah.web.dto.DenahDtos.Detail;
import com.motokredit.denah.web.dto.DenahDtos.GenerateResult;
import com.motokredit.denah.web.dto.DenahDtos.ListItem;
import com.motokredit.denah.web.dto.DenahDtos.PushPoint;
import com.motokredit.denah.web.dto.DenahDtos.SlotView;
import com.motokredit.denah.web.dto.DenahDtos.TambahanRequest;
import com.motokredit.denah.web.dto.DenahDtos.TambahanView;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.integration.domain.IntegrationSettings;
import com.motokredit.integration.repo.IntegrationSettingsRepository;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.service.KehadiranPointService;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DenahLokasiService {

  public static final String MSG_ORIGIN =
      "Silakan isi koordinat perusahaan di Master Operasional → Kehadiran terlebih dahulu.";
  public static final String MSG_KEY =
      "API key Google belum diisi. Lengkapi di Pengaturan → SMTP.";
  public static final String MSG_PDF_KOSONG =
      "Tidak ada halaman denah untuk dicetak. Aktifkan titik yang punya foto atau peta.";

  private final DebiturRepository debiturRepository;
  private final DenahLokasiTitikRepository titikRepository;
  private final KehadiranPointService kehadiranPointService;
  private final IntegrationSettingsRepository integrationRepository;
  private final CompanyBrandingRepository brandingRepository;
  private final CompanyBrandingStorageService brandingStorage;
  private final FileStorageService nasabahFiles;
  private final DenahFileStorage denahFiles;
  private final GoogleMapClient googleMapClient;
  private final MenuAccessService menuAccessService;
  private final EdgeFeatureGate edgeFeatureGate;

  public DenahLokasiService(
      DebiturRepository debiturRepository,
      DenahLokasiTitikRepository titikRepository,
      @Lazy KehadiranPointService kehadiranPointService,
      IntegrationSettingsRepository integrationRepository,
      CompanyBrandingRepository brandingRepository,
      CompanyBrandingStorageService brandingStorage,
      FileStorageService nasabahFiles,
      DenahFileStorage denahFiles,
      GoogleMapClient googleMapClient,
      MenuAccessService menuAccessService,
      EdgeFeatureGate edgeFeatureGate) {
    this.debiturRepository = debiturRepository;
    this.titikRepository = titikRepository;
    this.kehadiranPointService = kehadiranPointService;
    this.integrationRepository = integrationRepository;
    this.brandingRepository = brandingRepository;
    this.brandingStorage = brandingStorage;
    this.nasabahFiles = nasabahFiles;
    this.denahFiles = denahFiles;
    this.googleMapClient = googleMapClient;
    this.menuAccessService = menuAccessService;
    this.edgeFeatureGate = edgeFeatureGate;
  }

  public static boolean masukCetakAtauPushAktif(boolean aktif, boolean punyaFoto, boolean punyaMap) {
    return aktif && (punyaFoto || punyaMap);
  }

  @Transactional(readOnly = true)
  public List<ListItem> list(UserAccount actor, String q) {
    gate(actor);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    List<ListItem> out = new ArrayList<>();
    for (Debitur d : debiturRepository.findAllByOrderByCreatedAtDesc()) {
      if (!needle.isEmpty()
          && !d.getCif().toLowerCase(Locale.ROOT).contains(needle)
          && !d.getNamaLengkap().toLowerCase(Locale.ROOT).contains(needle)
          && !(d.getNik() != null && d.getNik().contains(needle))) {
        continue;
      }
      out.add(new ListItem(d.getId(), d.getCif(), d.getNamaLengkap(), d.isAktif()));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public Detail detail(UserAccount actor, long debiturId) {
    gate(actor);
    return toDetail(requireDebitur(debiturId));
  }

  @Transactional
  public Detail setSlotAktif(UserAccount actor, long debiturId, DenahJenis jenis, boolean aktif) {
    gate(actor);
    if (jenis == null || !jenis.slotTetap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot denah tidak valid.");
    }
    Debitur d = requireDebitur(debiturId);
    DenahLokasiTitik row =
        titikRepository
            .findFirstByDebiturIdAndJenis(debiturId, jenis)
            .orElseGet(() -> slotBaru(debiturId, jenis));
    row.setAktif(aktif);
    titikRepository.save(row);
    return toDetail(d);
  }

  @Transactional
  public Detail createTambahan(
      UserAccount actor, long debiturId, TambahanRequest request, MultipartFile foto) {
    gate(actor);
    Debitur d = requireDebitur(debiturId);
    String label = labelWajib(request == null ? null : request.label());
    Koordinat.Pair pair =
        Koordinat.normalize(
            request == null ? null : request.lat(), request == null ? null : request.lng());
    DenahLokasiTitik row = new DenahLokasiTitik();
    row.setDebiturId(debiturId);
    row.setJenis(DenahJenis.TAMBAHAN);
    row.setLabel(label);
    row.setAlamatTeks(blank(request == null ? null : request.alamatTeks()));
    row.setLat(pair.lat());
    row.setLng(pair.lng());
    row.setAktif(request == null || request.aktif() == null || request.aktif());
    DenahLokasiTitik saved = titikRepository.save(row);
    if (foto != null && !foto.isEmpty()) {
      saved.setFotoPath(denahFiles.storeTambahanFoto(saved.getId(), foto));
      titikRepository.save(saved);
    }
    return toDetail(d);
  }

  @Transactional
  public Detail updateTambahan(
      UserAccount actor, long titikId, TambahanRequest request, MultipartFile foto) {
    gate(actor);
    DenahLokasiTitik row = requireTambahan(titikId);
    Debitur d = requireDebitur(row.getDebiturId());
    String label = labelWajib(request == null ? null : request.label());
    Koordinat.Pair pair =
        Koordinat.normalize(
            request == null ? null : request.lat(), request == null ? null : request.lng());
    if (Koordinat.changed(row.getLat(), row.getLng(), pair.lat(), pair.lng())) {
      hapusMap(row);
    }
    row.setLabel(label);
    row.setAlamatTeks(blank(request == null ? null : request.alamatTeks()));
    row.setLat(pair.lat());
    row.setLng(pair.lng());
    if (request != null && request.aktif() != null) {
      row.setAktif(request.aktif());
    }
    if (foto != null && !foto.isEmpty()) {
      denahFiles.delete(row.getFotoPath());
      row.setFotoPath(denahFiles.storeTambahanFoto(row.getId(), foto));
    }
    titikRepository.save(row);
    return toDetail(d);
  }

  @Transactional
  public Detail buangMap(UserAccount actor, long titikId) {
    gate(actor);
    DenahLokasiTitik row = requireTitik(titikId);
    hapusMap(row);
    titikRepository.save(row);
    return toDetail(requireDebitur(row.getDebiturId()));
  }

  @Transactional
  public GenerateResult generate(UserAccount actor, long debiturId) {
    gate(actor);
    Debitur d = requireDebitur(debiturId);
    List<KehadiranPoint> origins = requireOriginCandidates();
    String apiKey = requireGoogleKey();
    int dibuat = 0;
    int dilewati = 0;
    int tanpa = 0;
    for (Titik titik : semuaTitik(d)) {
      if (!titik.aktif()) {
        continue;
      }
      if (titik.lat() == null || titik.lng() == null) {
        tanpa++;
        continue;
      }
      if (titik.row() != null && titik.row().punyaMap()) {
        dilewati++;
        continue;
      }
      KehadiranPoint origin = nearestOrigin(origins, titik.lat(), titik.lng());
      DenahLokasiTitik row = titik.row() == null ? slotBaru(d.getId(), titik.jenis()) : titik.row();
      if (row.getId() == null) {
        row = titikRepository.save(row);
      }
      String poly =
          googleMapClient.encodedPolyline(
              apiKey, origin.getLat(), origin.getLng(), titik.lat(), titik.lng());
      if (poly == null || poly.isBlank()) {
        poly =
            PolylineEncoder.encode(origin.getLat(), origin.getLng(), titik.lat(), titik.lng());
      }
      byte[] png =
          googleMapClient.staticMapPng(
              apiKey, origin.getLat(), origin.getLng(), titik.lat(), titik.lng(), poly);
      denahFiles.delete(row.getMapPath());
      row.setMapPath(denahFiles.storeMap(row.getId(), png));
      row.setMapGeneratedAt(Instant.now());
      titikRepository.save(row);
      dibuat++;
    }
    String message =
        "Generate Map selesai. Dibuat "
            + dibuat
            + ", dilewati "
            + dilewati
            + ", tanpa koordinat "
            + tanpa
            + ".";
    return new GenerateResult(message, dibuat, dilewati, tanpa);
  }

  @Transactional(readOnly = true)
  public byte[] pdf(UserAccount actor, long debiturId) {
    gate(actor);
    Debitur d = requireDebitur(debiturId);
    List<Halaman> halaman = new ArrayList<>();
    for (Titik titik : semuaTitik(d)) {
      boolean punyaFoto = titik.fotoPath() != null && !titik.fotoPath().isBlank();
      boolean punyaMap = titik.row() != null && titik.row().punyaMap();
      if (!masukCetakAtauPushAktif(titik.aktif(), punyaFoto, punyaMap)) {
        continue;
      }
      halaman.add(
          new Halaman(titik.label(), titik.alamat(), bacaFoto(titik), bacaMap(titik.row())));
    }
    if (halaman.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PDF_KOSONG);
    }
    CompanyBranding branding =
        brandingRepository.findById(CompanyBranding.SINGLETON_ID).orElse(null);
    return DenahPdfWriter.write(d.getNamaLengkap(), branding, logo(branding), halaman);
  }

  @Transactional(readOnly = true)
  public byte[] fotoSlot(UserAccount actor, long debiturId, DenahJenis jenis) {
    gate(actor);
    Debitur d = requireDebitur(debiturId);
    String path = fotoSlotPath(d, jenis);
    if (path == null || path.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto lokasi tidak ditemukan.");
    }
    try {
      return nasabahFiles.loadFoto(path).getContentAsByteArray();
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto lokasi tidak ditemukan.");
    }
  }

  @Transactional(readOnly = true)
  public byte[] fotoTambahan(UserAccount actor, long titikId) {
    gate(actor);
    DenahLokasiTitik row = requireTambahan(titikId);
    if (row.getFotoPath() == null || row.getFotoPath().isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto lokasi tidak ditemukan.");
    }
    return denahFiles.read(row.getFotoPath());
  }

  @Transactional(readOnly = true)
  public byte[] map(UserAccount actor, long titikId) {
    gate(actor);
    DenahLokasiTitik row = requireTitik(titikId);
    if (!row.punyaMap()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Peta belum digenerate.");
    }
    return denahFiles.read(row.getMapPath());
  }

  /** Dipanggil saat lat/lng slot Nasabah berubah. Tidak mengubah teks alamat. */
  @Transactional
  public void clearSlotMap(Long debiturId, DenahJenis jenis) {
    if (debiturId == null || jenis == null || !jenis.slotTetap()) {
      return;
    }
    titikRepository
        .findFirstByDebiturIdAndJenis(debiturId, jenis)
        .ifPresent(
            row -> {
              hapusMap(row);
              titikRepository.save(row);
            });
  }

  @Transactional(readOnly = true)
  public List<PushPoint> collectPush() {
    List<PushPoint> out = new ArrayList<>();
    for (Debitur d : debiturRepository.findAllByOrderByCreatedAtDesc()) {
      for (Titik titik : semuaTitik(d)) {
        if (!titik.aktif() || titik.lat() == null || titik.lng() == null) {
          continue;
        }
        String ref =
            titik.jenis().slotTetap()
                ? "slot:" + d.getId() + ":" + titik.jenis().name()
                : "tambahan:" + titik.row().getId();
        byte[] raw = bacaFoto(titik);
        byte[] kecil = raw == null ? null : FotoLokasiCompressor.jpegMax(raw, FotoLokasiCompressor.EDGE_MAX_BYTES);
        String b64 = kecil == null ? null : Base64.getEncoder().encodeToString(kecil);
        out.add(new PushPoint(ref, d.getId(), d.getCif(), titik.label(), titik.lat(), titik.lng(), b64));
      }
    }
    return out;
  }

  private void gate(UserAccount actor) {
    edgeFeatureGate.requireEdgeLicensed();
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_DENAH);
  }

  /** Kandidat Origin = titik Kehadiran pushable (aktif + koordinat + cabang aktif). */
  private List<KehadiranPoint> requireOriginCandidates() {
    List<KehadiranPoint> points = kehadiranPointService.listPushable();
    if (points.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_ORIGIN);
    }
    return points;
  }

  /**
   * Origin A = titik Kehadiran terdekat ke destination B; tie-break kode cabang lebih kecil (Cabang
   * §8; EDGE §3.5).
   */
  static KehadiranPoint nearestOrigin(
      List<KehadiranPoint> candidates, double destLat, double destLng) {
    KehadiranPoint best = null;
    double bestDistance = Double.MAX_VALUE;
    for (KehadiranPoint p : candidates) {
      if (p == null || !p.hasCoordinates()) {
        continue;
      }
      double distance = haversineMeters(destLat, destLng, p.getLat(), p.getLng());
      if (best == null
          || distance < bestDistance
          || (distance == bestDistance
              && p.getKodeCabang().compareTo(best.getKodeCabang()) < 0)) {
        best = p;
        bestDistance = distance;
      }
    }
    if (best == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_ORIGIN);
    }
    return best;
  }

  /** Haversine distance in meters. */
  static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
    double r = 6371000.0;
    double dLat = Math.toRadians(lat2 - lat1);
    double dLng = Math.toRadians(lng2 - lng1);
    double a =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2)
                * Math.sin(dLng / 2);
    return 2 * r * Math.asin(Math.sqrt(a));
  }

  private String requireGoogleKey() {
    IntegrationSettings row =
        integrationRepository.findById(IntegrationSettings.SINGLETON_ID).orElse(null);
    if (row == null || row.getGoogleApiKey() == null || row.getGoogleApiKey().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KEY);
    }
    return row.getGoogleApiKey().trim();
  }

  private Detail toDetail(Debitur d) {
    List<SlotView> slot = new ArrayList<>();
    List<TambahanView> tambahan = new ArrayList<>();
    for (Titik titik : semuaTitik(d)) {
      if (titik.jenis().slotTetap()) {
        slot.add(
            new SlotView(
                titik.jenis().name(),
                titik.label(),
                titik.alamat(),
                titik.lat(),
                titik.lng(),
                titik.fotoPath() != null && !titik.fotoPath().isBlank(),
                titik.aktif(),
                titik.row() != null && titik.row().punyaMap(),
                titik.row() == null ? null : titik.row().getMapGeneratedAt(),
                titik.row() == null ? null : titik.row().getId()));
      } else {
        tambahan.add(
            new TambahanView(
                titik.row().getId(),
                titik.label(),
                titik.alamat(),
                titik.lat(),
                titik.lng(),
                titik.fotoPath() != null,
                titik.aktif(),
                titik.row().punyaMap(),
                titik.row().getMapGeneratedAt()));
      }
    }
    return new Detail(d.getId(), d.getCif(), d.getNamaLengkap(), slot, tambahan);
  }

  private List<Titik> semuaTitik(Debitur d) {
    Map<DenahJenis, DenahLokasiTitik> slot = new EnumMap<>(DenahJenis.class);
    List<DenahLokasiTitik> tambahan = new ArrayList<>();
    for (DenahLokasiTitik row : titikRepository.findByDebiturIdOrderByIdAsc(d.getId())) {
      if (row.getJenis() == DenahJenis.TAMBAHAN) {
        tambahan.add(row);
      } else if (row.getJenis() != null) {
        slot.putIfAbsent(row.getJenis(), row);
      }
    }
    List<Titik> out = new ArrayList<>();
    out.add(slotDariNasabah(DenahJenis.DOMISILI, d.getDomAlamatLengkap(), d.getDomLat(), d.getDomLng(), d.getFotoLokasiDomPath(), slot));
    out.add(slotDariNasabah(DenahJenis.TEMPAT_TINGGAL, d.getKtpAlamatLengkap(), d.getKtpLat(), d.getKtpLng(), d.getFotoLokasiKtpPath(), slot));
    out.add(slotDariNasabah(DenahJenis.TEMPAT_KERJA, d.getAlamatKantor(), d.getKantorLat(), d.getKantorLng(), d.getFotoLokasiKantorPath(), slot));
    for (DenahLokasiTitik row : tambahan) {
      out.add(
          new Titik(
              DenahJenis.TAMBAHAN,
              row,
              row.getLabel() == null ? "TAMBAHAN" : row.getLabel(),
              row.getAlamatTeks(),
              row.getLat(),
              row.getLng(),
              row.getFotoPath(),
              false,
              row.isAktif()));
    }
    return out;
  }

  private Titik slotDariNasabah(
      DenahJenis jenis,
      String alamat,
      Double lat,
      Double lng,
      String foto,
      Map<DenahJenis, DenahLokasiTitik> slot) {
    DenahLokasiTitik row = slot.get(jenis);
    boolean aktif = row == null || row.isAktif();
    return new Titik(jenis, row, jenis.labelTetap(), alamat, lat, lng, foto, true, aktif);
  }

  private DenahLokasiTitik slotBaru(long debiturId, DenahJenis jenis) {
    DenahLokasiTitik row = new DenahLokasiTitik();
    row.setDebiturId(debiturId);
    row.setJenis(jenis);
    row.setLabel(jenis.labelTetap());
    row.setAktif(true);
    return row;
  }

  private void hapusMap(DenahLokasiTitik row) {
    denahFiles.delete(row.getMapPath());
    row.setMapPath(null);
    row.setMapGeneratedAt(null);
  }

  private byte[] bacaFoto(Titik titik) {
    if (titik.fotoPath() == null || titik.fotoPath().isBlank()) {
      return null;
    }
    try {
      if (titik.fotoDiNasabah()) {
        Resource resource = nasabahFiles.loadFoto(titik.fotoPath());
        return resource.getContentAsByteArray();
      }
      return denahFiles.read(titik.fotoPath());
    } catch (RuntimeException | IOException ex) {
      return null;
    }
  }

  private byte[] bacaMap(DenahLokasiTitik row) {
    if (row == null || !row.punyaMap()) {
      return null;
    }
    try {
      return denahFiles.read(row.getMapPath());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private byte[] logo(CompanyBranding branding) {
    if (branding == null || !branding.isKopSuratAktif() || branding.getLogoPath() == null) {
      return null;
    }
    try {
      return brandingStorage.load(branding.getLogoPath()).getContentAsByteArray();
    } catch (IOException | RuntimeException ex) {
      return null;
    }
  }

  private static String fotoSlotPath(Debitur d, DenahJenis jenis) {
    if (jenis == DenahJenis.DOMISILI) {
      return d.getFotoLokasiDomPath();
    }
    if (jenis == DenahJenis.TEMPAT_TINGGAL) {
      return d.getFotoLokasiKtpPath();
    }
    if (jenis == DenahJenis.TEMPAT_KERJA) {
      return d.getFotoLokasiKantorPath();
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Slot denah tidak valid.");
  }

  private Debitur requireDebitur(long id) {
    return debiturRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nasabah tidak ditemukan."));
  }

  private DenahLokasiTitik requireTitik(long id) {
    return titikRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Titik denah tidak ditemukan."));
  }

  private DenahLokasiTitik requireTambahan(long id) {
    DenahLokasiTitik row = requireTitik(id);
    if (row.getJenis() != DenahJenis.TAMBAHAN) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Titik ini bukan alamat tambahan.");
    }
    return row;
  }

  private static String labelWajib(String raw) {
    String label = blank(raw);
    if (label == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Label alamat tambahan wajib diisi.");
    }
    if (label.length() > 160) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Label alamat tambahan maksimal 160 karakter.");
    }
    return label;
  }

  private static String blank(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private record Titik(
      DenahJenis jenis,
      DenahLokasiTitik row,
      String label,
      String alamat,
      Double lat,
      Double lng,
      String fotoPath,
      boolean fotoDiNasabah,
      boolean aktif) {}
}
