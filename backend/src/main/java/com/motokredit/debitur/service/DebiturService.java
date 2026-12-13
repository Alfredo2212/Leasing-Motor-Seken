package com.motokredit.debitur.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.domain.DebiturKontakDarurat;
import com.motokredit.debitur.domain.Wilayah;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.web.dto.CheckNikResponse;
import com.motokredit.debitur.web.dto.CreateDebiturRequest;
import com.motokredit.debitur.web.dto.DebiturListItemResponse;
import com.motokredit.debitur.web.dto.DebiturMutationResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.debitur.web.dto.KontakDaruratDto;
import com.motokredit.debitur.web.dto.UpdateDebiturRequest;
import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.service.DenahLokasiService;
import com.motokredit.otorisasi.service.OtorisasiPengkinianService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DebiturService {

  private final DebiturRepository debiturRepository;
  private final WilayahRepository wilayahRepository;
  private final FileStorageService fileStorageService;
  private final OtorisasiPengkinianService pengkinianService;
  private final DenahLokasiService denahLokasiService;

  @PersistenceContext
  private EntityManager entityManager;

  public DebiturService(
      DebiturRepository debiturRepository,
      WilayahRepository wilayahRepository,
      FileStorageService fileStorageService,
      OtorisasiPengkinianService pengkinianService,
      DenahLokasiService denahLokasiService) {
    this.debiturRepository = debiturRepository;
    this.wilayahRepository = wilayahRepository;
    this.fileStorageService = fileStorageService;
    this.pengkinianService = pengkinianService;
    this.denahLokasiService = denahLokasiService;
  }

  @Transactional(readOnly = true)
  public List<DebiturListItemResponse> list() {
    return debiturRepository.findAllByOrderByCreatedAtDesc().stream()
        .map(this::toListItem)
        .toList();
  }

  /**
   * Handoff Module 3 — cari nasabah untuk form kredit.
   * Default {@code aktifOnly=true}: nonaktif tidak ikut pilihan draft baru.
   */
  @Transactional(readOnly = true)
  public List<DebiturListItemResponse> lookup(String q, boolean aktifOnly) {
    String trimmed = q == null ? "" : q.trim();
    boolean qBlank = trimmed.isEmpty();
    return debiturRepository.lookup(trimmed, qBlank, aktifOnly).stream()
        .map(this::toListItem)
        .toList();
  }

  @Transactional(readOnly = true)
  public DebiturResponse get(Long id) {
    Debitur d = debiturRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Debitur tidak ditemukan."));
    return toResponse(d);
  }

  /** Relative storage path for a debitur photo slot ({@code nasabah|ktp|npwp}). */
  @Transactional(readOnly = true)
  public String resolveFotoPath(Long id, String jenis) {
    Debitur d =
        debiturRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Debitur tidak ditemukan."));
    String key = jenis == null ? "" : jenis.trim().toLowerCase(Locale.ROOT);
    String path =
        switch (key) {
          case "nasabah" -> d.getFotoNasabahPath();
          case "ktp" -> d.getFotoKtpPath();
          case "npwp" -> d.getFotoNpwpPath();
          case "lokasi-ktp" -> d.getFotoLokasiKtpPath();
          case "lokasi-dom" -> d.getFotoLokasiDomPath();
          case "lokasi-kantor" -> d.getFotoLokasiKantorPath();
          default ->
              throw new ApiException(
                  HttpStatus.BAD_REQUEST,
                  "Jenis foto tidak valid. Gunakan nasabah, ktp, npwp, atau lokasi.");
        };
    if (path == null || path.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
    return path;
  }

  @Transactional(readOnly = true)
  public Resource loadFotoResource(Long id, String jenis) {
    return fileStorageService.loadFoto(resolveFotoPath(id, jenis));
  }

  /**
   * Cek NIK unik real-time. {@code excludeId} untuk mode edit (abaikan diri sendiri).
   */
  @Transactional(readOnly = true)
  public CheckNikResponse checkNik(String nikRaw, Long excludeId) {
    String nik = blankToNull(nikRaw);
    if (nik == null) {
      return new CheckNikResponse(false, "NIK wajib diisi.", null, null);
    }
    if (!nik.matches("\\d{16}")) {
      return new CheckNikResponse(false, "NIK harus 16 digit angka.", null, null);
    }
    var conflict =
        excludeId == null
            ? debiturRepository.findByNik(nik)
            : debiturRepository.findByNikAndIdNot(nik, excludeId);
    if (conflict.isPresent()) {
      Debitur existing = conflict.get();
      return new CheckNikResponse(
          false,
          "NIK sudah terdaftar dengan nomor CIF " + existing.getCif(),
          existing.getId(),
          existing.getCif());
    }
    return new CheckNikResponse(true, "NIK tersedia, belum terdaftar.", null, null);
  }

  private DebiturListItemResponse toListItem(Debitur d) {
    return new DebiturListItemResponse(
        d.getId(),
        d.getCif(),
        d.getKodeCabang(),
        d.getNik(),
        d.getNamaLengkap(),
        d.getNomorHandphone(),
        d.isAktif(),
        d.getStatus(),
        d.getCreatedAt());
  }

  @Transactional
  public DebiturResponse create(
      CreateDebiturRequest request,
      MultipartFile fotoNasabah,
      MultipartFile fotoKtp,
      MultipartFile fotoNpwp,
      MultipartFile fotoLokasiKtp,
      MultipartFile fotoLokasiDom,
      MultipartFile fotoLokasiKantor,
      boolean asDraft,
      UserAccount actor) {
    String nik = blankToNull(request.nik());
    String nama = blankToNull(request.namaLengkap());
    if (nik == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK wajib diisi.");
    }
    if (!nik.matches("\\d{16}")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK harus 16 digit angka.");
    }
    if (nama == null) {
      if (asDraft) {
        nama = "Draft — " + nik;
      } else {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nama lengkap wajib diisi.");
      }
    }

    debiturRepository.findByNik(nik).ifPresent(existing -> {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "NIK sudah terdaftar dengan nomor CIF " + existing.getCif());
    });

    String cif = nextCif();
    Debitur d = new Debitur();
    d.setCif(cif);
    d.setKodeCabang(kodeCabangPembuat(actor));
    d.setNik(nik);
    d.setNamaLengkap(nama);
    d.setStatus(asDraft ? "DRAFT" : "COMPLETE");
    applyCreateFields(d, request);

    applyKontak(d, request.kontakDarurat());

    d.setFotoNasabahPath(fileStorageService.storeDebiturFoto(cif, "nasabah", fotoNasabah));
    d.setFotoKtpPath(fileStorageService.storeDebiturFoto(cif, "ktp", fotoKtp));
    d.setFotoNpwpPath(fileStorageService.storeDebiturFoto(cif, "npwp", fotoNpwp));
    d.setFotoLokasiKtpPath(fileStorageService.storeLokasiFoto(cif, "lokasi-ktp", fotoLokasiKtp));
    if (d.isDomisiliBerbedaKtp()) {
      d.setFotoLokasiDomPath(fileStorageService.storeLokasiFoto(cif, "lokasi-dom", fotoLokasiDom));
    }
    d.setFotoLokasiKantorPath(
        fileStorageService.storeLokasiFoto(cif, "lokasi-kantor", fotoLokasiKantor));
    if (!d.isDomisiliBerbedaKtp()) {
      copyKtpToDomisili(d);
    }

    Debitur saved = debiturRepository.save(d);
    return toResponse(saved);
  }

  @Transactional
  public DebiturMutationResponse update(
      Long id,
      UpdateDebiturRequest request,
      MultipartFile fotoNasabah,
      MultipartFile fotoKtp,
      MultipartFile fotoNpwp,
      MultipartFile fotoLokasiKtp,
      MultipartFile fotoLokasiDom,
      MultipartFile fotoLokasiKantor,
      boolean asDraft,
      UserAccount actor) {
    Debitur d = debiturRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Debitur tidak ditemukan."));

    if ("COMPLETE".equals(d.getStatus())) {
      if (asDraft) {
        throw new ApiException(
            HttpStatus.CONFLICT, "Data COMPLETE tidak dapat disimpan sebagai draft.");
      }
      OtorisasiPengkinianService.AjukanResult pengkinian =
          pengkinianService.ajukan(
              d,
              request,
              fotoNasabah,
              fotoKtp,
              fotoNpwp,
              fotoLokasiKtp,
              fotoLokasiDom,
              fotoLokasiKantor,
              actor);
      return new DebiturMutationResponse(
          pengkinian.message(), toResponse(d), pengkinian.otorisasiRequestId());
    }

    String nik = blankToNull(request.nik());
    String nama = blankToNull(request.namaLengkap());
    if (nik == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK wajib diisi.");
    }
    if (!nik.matches("\\d{16}")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK harus 16 digit angka.");
    }
    if (nama == null) {
      if (asDraft) {
        nama = "Draft — " + nik;
      } else {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nama lengkap wajib diisi.");
      }
    }

    debiturRepository.findByNikAndIdNot(nik, id).ifPresent(existing -> {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "NIK sudah terdaftar dengan nomor CIF " + existing.getCif());
    });

    d.setNik(nik);
    d.setNamaLengkap(nama);
    d.setStatus(asDraft ? "DRAFT" : "COMPLETE");
    applyUpdateFields(d, request);

    applyKontak(d, request.kontakDarurat());

    if (request.aktif() != null) {
      d.setAktif(request.aktif());
    }

    String pathNasabah = fileStorageService.storeDebiturFoto(d.getCif(), "nasabah", fotoNasabah);
    if (pathNasabah != null) {
      d.setFotoNasabahPath(pathNasabah);
    }
    String pathKtp = fileStorageService.storeDebiturFoto(d.getCif(), "ktp", fotoKtp);
    if (pathKtp != null) {
      d.setFotoKtpPath(pathKtp);
    }
    String pathNpwp = fileStorageService.storeDebiturFoto(d.getCif(), "npwp", fotoNpwp);
    if (pathNpwp != null) {
      d.setFotoNpwpPath(pathNpwp);
    }
    String pathLokasiKtp = fileStorageService.storeLokasiFoto(d.getCif(), "lokasi-ktp", fotoLokasiKtp);
    if (pathLokasiKtp != null) {
      d.setFotoLokasiKtpPath(pathLokasiKtp);
    }
    if (d.isDomisiliBerbedaKtp()) {
      String pathLokasiDom = fileStorageService.storeLokasiFoto(d.getCif(), "lokasi-dom", fotoLokasiDom);
      if (pathLokasiDom != null) {
        d.setFotoLokasiDomPath(pathLokasiDom);
      }
    }
    String pathLokasiKantor =
        fileStorageService.storeLokasiFoto(d.getCif(), "lokasi-kantor", fotoLokasiKantor);
    if (pathLokasiKantor != null) {
      d.setFotoLokasiKantorPath(pathLokasiKantor);
    }
    if (!d.isDomisiliBerbedaKtp()) {
      copyKtpToDomisili(d);
    }

    d.touchUpdatedAt();
    Debitur saved = debiturRepository.save(d);
    String msg = asDraft ? "Draft nasabah diperbarui." : "Debitur berhasil diubah.";
    return new DebiturMutationResponse(msg, toResponse(saved));
  }

  @Transactional
  public DebiturResponse setAktif(Long id, boolean aktif) {
    Debitur d = debiturRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Debitur tidak ditemukan."));
    d.setAktif(aktif);
    d.touchUpdatedAt();
    return toResponse(debiturRepository.save(d));
  }

  /** Home cabang user saat CIF dibuat. Tidak diubah oleh edit / pengkinian. */
  private static String kodeCabangPembuat(UserAccount actor) {
    if (actor == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    String kode = actor.getHomeBranch() == null ? "" : actor.getHomeBranch().trim();
    if (!kode.matches("\\d{3}")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Home cabang pengguna tidak valid.");
    }
    return kode;
  }

  private String nextCif() {
    Number next = (Number) entityManager
        .createNativeQuery(
            "UPDATE debitur_cif_seq SET next_value = next_value + 1 WHERE id = 1 RETURNING next_value - 1")
        .getSingleResult();
    long value = next.longValue();
    if (value < 1 || value > 99999) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Sequence CIF habis / tidak valid.");
    }
    return String.format("%05d", value);
  }

  private void applyCreateFields(Debitur d, CreateDebiturRequest r) {
    d.setNomorKk(blankToNull(r.nomorKk()));
    d.setNamaPanggilan(blankToNull(r.namaPanggilan()));
    d.setTempatLahir(blankToNull(r.tempatLahir()));
    d.setTanggalLahir(r.tanggalLahir());
    d.setJenisKelamin(blankToNull(r.jenisKelamin()));
    d.setStatusPerkawinan(blankToNull(r.statusPerkawinan()));
    d.setKewarganegaraan(blankToNull(r.kewarganegaraan()));
    d.setNamaGadisIbuKandung(blankToNull(r.namaGadisIbuKandung()));
    d.setAgama(blankToNull(r.agama()));
    d.setPendidikanTerakhir(blankToNull(r.pendidikanTerakhir()));
    d.setNpwpPribadi(blankToNull(r.npwpPribadi()));
    d.setEmail(blankToNull(r.email()));
    d.setNomorHandphone(blankToNull(r.nomorHandphone()));

    d.setKtpProvinsi(resolveWilayah(r.ktpProvinsiId()));
    d.setKtpKabkota(resolveWilayah(r.ktpKabkotaId()));
    d.setKtpKecamatan(resolveWilayah(r.ktpKecamatanId()));
    d.setKtpKelurahan(resolveWilayah(r.ktpKelurahanId()));
    d.setKtpKodePos(blankToNull(r.ktpKodePos()));
    d.setKtpRt(blankToNull(r.ktpRt()));
    d.setKtpRw(blankToNull(r.ktpRw()));
    d.setKtpAlamatLengkap(blankToNull(r.ktpAlamatLengkap()));

    d.setDomisiliBerbedaKtp(Boolean.TRUE.equals(r.domisiliBerbedaKtp()));
    d.setDomProvinsi(resolveWilayah(r.domProvinsiId()));
    d.setDomKabkota(resolveWilayah(r.domKabkotaId()));
    d.setDomKecamatan(resolveWilayah(r.domKecamatanId()));
    d.setDomKelurahan(resolveWilayah(r.domKelurahanId()));
    d.setDomKodePos(blankToNull(r.domKodePos()));
    d.setDomRt(blankToNull(r.domRt()));
    d.setDomRw(blankToNull(r.domRw()));
    d.setDomAlamatLengkap(blankToNull(r.domAlamatLengkap()));

    d.setStatusKepemilikanRumah(blankToNull(r.statusKepemilikanRumah()));
    d.setLamaTinggalTahun(r.lamaTinggalTahun());
    d.setLamaTinggalBulan(r.lamaTinggalBulan());
    d.setTeleponRumah(blankToNull(r.teleponRumah()));

    d.setStatusPekerjaan(blankToNull(r.statusPekerjaan()));
    d.setNamaPerusahaan(blankToNull(r.namaPerusahaan()));
    d.setBidangUsaha(blankToNull(r.bidangUsaha()));
    d.setJabatan(blankToNull(r.jabatan()));
    d.setTanggalMasukKerja(r.tanggalMasukKerja());
    d.setStatusKepegawaian(blankToNull(r.statusKepegawaian()));
    d.setTeleponKantor(blankToNull(r.teleponKantor()));
    d.setNpwpPerusahaan(blankToNull(r.npwpPerusahaan()));
    d.setAlamatKantor(blankToNull(r.alamatKantor()));

    d.setPenghasilanPokok(r.penghasilanPokok());
    d.setTunjanganTetap(r.tunjanganTetap());
    d.setTunjanganTidakTetap(r.tunjanganTidakTetap());
    d.setPenghasilanLainnya(r.penghasilanLainnya());
    d.setBiayaRumahTangga(r.biayaRumahTangga());
    d.setCicilanKreditLain(r.cicilanKreditLain());
    d.setBiayaPendidikan(r.biayaPendidikan());
    d.setBiayaLainnya(r.biayaLainnya());
    applyKoordinat(d, r.ktpLat(), r.ktpLng(), r.domLat(), r.domLng(), r.kantorLat(), r.kantorLng(), Boolean.TRUE.equals(r.domisiliBerbedaKtp()));
  }

  private void applyUpdateFields(Debitur d, UpdateDebiturRequest r) {
    d.setNomorKk(blankToNull(r.nomorKk()));
    d.setNamaPanggilan(blankToNull(r.namaPanggilan()));
    d.setTempatLahir(blankToNull(r.tempatLahir()));
    d.setTanggalLahir(r.tanggalLahir());
    d.setJenisKelamin(blankToNull(r.jenisKelamin()));
    d.setStatusPerkawinan(blankToNull(r.statusPerkawinan()));
    d.setKewarganegaraan(blankToNull(r.kewarganegaraan()));
    d.setNamaGadisIbuKandung(blankToNull(r.namaGadisIbuKandung()));
    d.setAgama(blankToNull(r.agama()));
    d.setPendidikanTerakhir(blankToNull(r.pendidikanTerakhir()));
    d.setNpwpPribadi(blankToNull(r.npwpPribadi()));
    d.setEmail(blankToNull(r.email()));
    d.setNomorHandphone(blankToNull(r.nomorHandphone()));

    d.setKtpProvinsi(resolveWilayah(r.ktpProvinsiId()));
    d.setKtpKabkota(resolveWilayah(r.ktpKabkotaId()));
    d.setKtpKecamatan(resolveWilayah(r.ktpKecamatanId()));
    d.setKtpKelurahan(resolveWilayah(r.ktpKelurahanId()));
    d.setKtpKodePos(blankToNull(r.ktpKodePos()));
    d.setKtpRt(blankToNull(r.ktpRt()));
    d.setKtpRw(blankToNull(r.ktpRw()));
    d.setKtpAlamatLengkap(blankToNull(r.ktpAlamatLengkap()));

    d.setDomisiliBerbedaKtp(Boolean.TRUE.equals(r.domisiliBerbedaKtp()));
    d.setDomProvinsi(resolveWilayah(r.domProvinsiId()));
    d.setDomKabkota(resolveWilayah(r.domKabkotaId()));
    d.setDomKecamatan(resolveWilayah(r.domKecamatanId()));
    d.setDomKelurahan(resolveWilayah(r.domKelurahanId()));
    d.setDomKodePos(blankToNull(r.domKodePos()));
    d.setDomRt(blankToNull(r.domRt()));
    d.setDomRw(blankToNull(r.domRw()));
    d.setDomAlamatLengkap(blankToNull(r.domAlamatLengkap()));

    d.setStatusKepemilikanRumah(blankToNull(r.statusKepemilikanRumah()));
    d.setLamaTinggalTahun(r.lamaTinggalTahun());
    d.setLamaTinggalBulan(r.lamaTinggalBulan());
    d.setTeleponRumah(blankToNull(r.teleponRumah()));

    d.setStatusPekerjaan(blankToNull(r.statusPekerjaan()));
    d.setNamaPerusahaan(blankToNull(r.namaPerusahaan()));
    d.setBidangUsaha(blankToNull(r.bidangUsaha()));
    d.setJabatan(blankToNull(r.jabatan()));
    d.setTanggalMasukKerja(r.tanggalMasukKerja());
    d.setStatusKepegawaian(blankToNull(r.statusKepegawaian()));
    d.setTeleponKantor(blankToNull(r.teleponKantor()));
    d.setNpwpPerusahaan(blankToNull(r.npwpPerusahaan()));
    d.setAlamatKantor(blankToNull(r.alamatKantor()));

    d.setPenghasilanPokok(r.penghasilanPokok());
    d.setTunjanganTetap(r.tunjanganTetap());
    d.setTunjanganTidakTetap(r.tunjanganTidakTetap());
    d.setPenghasilanLainnya(r.penghasilanLainnya());
    d.setBiayaRumahTangga(r.biayaRumahTangga());
    d.setCicilanKreditLain(r.cicilanKreditLain());
    d.setBiayaPendidikan(r.biayaPendidikan());
    d.setBiayaLainnya(r.biayaLainnya());
    applyKoordinat(
        d,
        r.ktpLat(),
        r.ktpLng(),
        r.domLat(),
        r.domLng(),
        r.kantorLat(),
        r.kantorLng(),
        Boolean.TRUE.equals(r.domisiliBerbedaKtp()));
  }

  private void applyKoordinat(
      Debitur d,
      Double ktpLat,
      Double ktpLng,
      Double domLat,
      Double domLng,
      Double kantorLat,
      Double kantorLng,
      boolean beda) {
    Koordinat.Pair ktp = Koordinat.normalize(ktpLat, ktpLng);
    Koordinat.Pair kantor = Koordinat.normalize(kantorLat, kantorLng);
    setKoordinat(d, DenahJenis.TEMPAT_TINGGAL, ktp);
    setKoordinat(d, DenahJenis.TEMPAT_KERJA, kantor);
    if (beda) {
      setKoordinat(d, DenahJenis.DOMISILI, Koordinat.normalize(domLat, domLng));
    }
  }

  private void setKoordinat(Debitur d, DenahJenis jenis, Koordinat.Pair pair) {
    Double lamaLat =
        switch (jenis) {
          case TEMPAT_TINGGAL -> d.getKtpLat();
          case DOMISILI -> d.getDomLat();
          case TEMPAT_KERJA -> d.getKantorLat();
          case TAMBAHAN -> null;
        };
    Double lamaLng =
        switch (jenis) {
          case TEMPAT_TINGGAL -> d.getKtpLng();
          case DOMISILI -> d.getDomLng();
          case TEMPAT_KERJA -> d.getKantorLng();
          case TAMBAHAN -> null;
        };
    if (d.getId() != null && Koordinat.changed(lamaLat, lamaLng, pair.lat(), pair.lng())) {
      denahLokasiService.clearSlotMap(d.getId(), jenis);
    }
    switch (jenis) {
      case TEMPAT_TINGGAL -> {
        d.setKtpLat(pair.lat());
        d.setKtpLng(pair.lng());
      }
      case DOMISILI -> {
        d.setDomLat(pair.lat());
        d.setDomLng(pair.lng());
      }
      case TEMPAT_KERJA -> {
        d.setKantorLat(pair.lat());
        d.setKantorLng(pair.lng());
      }
      case TAMBAHAN -> {}
    }
  }

  private void copyKtpToDomisili(Debitur d) {
    d.setDomProvinsi(d.getKtpProvinsi());
    d.setDomKabkota(d.getKtpKabkota());
    d.setDomKecamatan(d.getKtpKecamatan());
    d.setDomKelurahan(d.getKtpKelurahan());
    d.setDomKodePos(d.getKtpKodePos());
    d.setDomRt(d.getKtpRt());
    d.setDomRw(d.getKtpRw());
    d.setDomAlamatLengkap(d.getKtpAlamatLengkap());
    setKoordinat(d, DenahJenis.DOMISILI, new Koordinat.Pair(d.getKtpLat(), d.getKtpLng()));
    d.setFotoLokasiDomPath(d.getFotoLokasiKtpPath());
  }

  private void applyKontak(Debitur d, List<KontakDaruratDto> rows) {
    d.getKontakDarurat().clear();
    if (rows == null || rows.isEmpty()) {
      return;
    }
    short urutan = 1;
    for (KontakDaruratDto row : rows) {
      if (row == null) {
        continue;
      }
      String nama = blankToNull(row.nama());
      if (nama == null) {
        continue;
      }
      if (urutan > 2) {
        break;
      }
      DebiturKontakDarurat k = new DebiturKontakDarurat();
      k.setDebitur(d);
      k.setNama(nama);
      k.setHubungan(blankToNull(row.hubungan()));
      k.setNomorHp(blankToNull(row.nomorHp()));
      k.setUrutan(urutan++);
      d.getKontakDarurat().add(k);
    }
  }

  private Wilayah resolveWilayah(Long id) {
    if (id == null) {
      return null;
    }
    return wilayahRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Wilayah id=" + id + " tidak ditemukan."));
  }

  private DebiturResponse toResponse(Debitur d) {
    BigDecimal totalPenghasilan = sum(
        d.getPenghasilanPokok(),
        d.getTunjanganTetap(),
        d.getTunjanganTidakTetap(),
        d.getPenghasilanLainnya());
    BigDecimal totalPengeluaran = sum(
        d.getBiayaRumahTangga(),
        d.getCicilanKreditLain(),
        d.getBiayaPendidikan(),
        d.getBiayaLainnya());
    BigDecimal sisa = totalPenghasilan.subtract(totalPengeluaran);

    List<KontakDaruratDto> kontak = new ArrayList<>();
    for (DebiturKontakDarurat k : d.getKontakDarurat()) {
      kontak.add(new KontakDaruratDto(k.getNama(), k.getHubungan(), k.getNomorHp()));
    }

    return new DebiturResponse(
        d.getId(),
        d.getCif(),
        d.getJenisNasabah(),
        d.getNik(),
        d.getNomorKk(),
        d.getNamaLengkap(),
        d.getNamaPanggilan(),
        d.getTempatLahir(),
        d.getTanggalLahir(),
        d.getJenisKelamin(),
        d.getStatusPerkawinan(),
        d.getKewarganegaraan(),
        d.getNamaGadisIbuKandung(),
        d.getAgama(),
        d.getPendidikanTerakhir(),
        d.getNpwpPribadi(),
        d.getEmail(),
        d.getNomorHandphone(),
        idOf(d.getKtpProvinsi()),
        idOf(d.getKtpKabkota()),
        idOf(d.getKtpKecamatan()),
        idOf(d.getKtpKelurahan()),
        d.getKtpKodePos(),
        d.getKtpRt(),
        d.getKtpRw(),
        d.getKtpAlamatLengkap(),
        d.isDomisiliBerbedaKtp(),
        idOf(d.getDomProvinsi()),
        idOf(d.getDomKabkota()),
        idOf(d.getDomKecamatan()),
        idOf(d.getDomKelurahan()),
        d.getDomKodePos(),
        d.getDomRt(),
        d.getDomRw(),
        d.getDomAlamatLengkap(),
        d.getStatusKepemilikanRumah(),
        d.getLamaTinggalTahun(),
        d.getLamaTinggalBulan(),
        d.getTeleponRumah(),
        d.getStatusPekerjaan(),
        d.getNamaPerusahaan(),
        d.getBidangUsaha(),
        d.getJabatan(),
        d.getTanggalMasukKerja(),
        d.getStatusKepegawaian(),
        d.getTeleponKantor(),
        d.getNpwpPerusahaan(),
        d.getAlamatKantor(),
        d.getPenghasilanPokok(),
        d.getTunjanganTetap(),
        d.getTunjanganTidakTetap(),
        d.getPenghasilanLainnya(),
        d.getBiayaRumahTangga(),
        d.getCicilanKreditLain(),
        d.getBiayaPendidikan(),
        d.getBiayaLainnya(),
        totalPenghasilan,
        totalPengeluaran,
        sisa,
        d.getFotoNasabahPath(),
        d.getFotoKtpPath(),
        d.getFotoNpwpPath(),
        d.getKtpLat(),
        d.getKtpLng(),
        d.getDomLat(),
        d.getDomLng(),
        d.getKantorLat(),
        d.getKantorLng(),
        d.getFotoLokasiKtpPath(),
        d.getFotoLokasiDomPath(),
        d.getFotoLokasiKantorPath(),
        d.isAktif(),
        d.getStatus(),
        d.getCreatedAt(),
        kontak,
        pengkinianService.isMenungguNasabah(d.getId()));
  }

  private static Long idOf(Wilayah w) {
    return w == null ? null : w.getId();
  }

  private static BigDecimal sum(BigDecimal... values) {
    BigDecimal total = BigDecimal.ZERO;
    for (BigDecimal v : values) {
      if (v != null) {
        total = total.add(v);
      }
    }
    return total;
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
