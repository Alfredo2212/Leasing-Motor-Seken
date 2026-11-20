package com.motokredit.bap.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapCetakGrup;
import com.motokredit.bap.domain.BapCetakGrupAnggota;
import com.motokredit.bap.repo.BapCetakGrupAnggotaRepository;
import com.motokredit.bap.repo.BapCetakGrupRepository;
import com.motokredit.bap.web.dto.BapDtos.GrupRequest;
import com.motokredit.bap.web.dto.BapDtos.GrupResponse;
import com.motokredit.bap.web.dto.BapDtos.UserOption;
import com.motokredit.common.web.ApiException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BapCetakGrupService {

  static final String MSG_MECE = "Satu user hanya boleh masuk satu grup cetak.";

  private final BapCetakGrupRepository grupRepository;
  private final BapCetakGrupAnggotaRepository anggotaRepository;
  private final UserAccountRepository userRepository;
  private final MenuAccessService menuAccessService;

  public BapCetakGrupService(
      BapCetakGrupRepository grupRepository,
      BapCetakGrupAnggotaRepository anggotaRepository,
      UserAccountRepository userRepository,
      MenuAccessService menuAccessService) {
    this.grupRepository = grupRepository;
    this.anggotaRepository = anggotaRepository;
    this.userRepository = userRepository;
    this.menuAccessService = menuAccessService;
  }

  @Transactional(readOnly = true)
  public List<UserOption> users(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_PENGAJUAN_KR);
    return userRepository.findByActiveTrueOrderByFullNameAsc().stream()
        .map(
            user ->
                new UserOption(
                    user.getId(),
                    user.getFullName(),
                    user.getUsername(),
                    user.getJabatan(),
                    user.getRoleLabel()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<GrupResponse> list(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_PENGAJUAN_KR);
    return grupRepository.findAllByOrderByNamaAsc().stream().map(this::toResponse).toList();
  }

  @Transactional
  public GrupResponse create(UserAccount actor, GrupRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_PENGAJUAN_KR);
    Validated validated = validate(request, null);
    BapCetakGrup saved =
        grupRepository.save(
            new BapCetakGrup(
                validated.nama(), validated.kota(), validated.kiri(), validated.kanan()));
    saveAnggota(saved.getId(), validated.anggota());
    return toResponse(saved);
  }

  @Transactional
  public GrupResponse update(UserAccount actor, long id, GrupRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_PENGAJUAN_KR);
    BapCetakGrup row =
        grupRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Grup cetak tidak ditemukan."));
    Validated validated = validate(request, id);
    row.setNama(validated.nama());
    row.setKota(validated.kota());
    row.setDisetujuiKiriUserId(validated.kiri());
    row.setDisetujuiKananUserId(validated.kanan());
    grupRepository.save(row);
    anggotaRepository.deleteByGrupId(id);
    anggotaRepository.flush();
    saveAnggota(id, validated.anggota());
    return toResponse(row);
  }

  @Transactional
  public void delete(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_PENGAJUAN_KR);
    if (!grupRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Grup cetak tidak ditemukan.");
    }
    anggotaRepository.deleteByGrupId(id);
    grupRepository.deleteById(id);
  }

  private void saveAnggota(Long grupId, List<Long> anggota) {
    for (Long userId : anggota) {
      anggotaRepository.save(new BapCetakGrupAnggota(grupId, userId));
    }
  }

  private Validated validate(GrupRequest request, Long currentGrupId) {
    if (request == null || request.nama() == null || request.nama().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama grup wajib diisi.");
    }
    if (request.kota() == null || request.kota().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kota wajib diisi.");
    }
    if (request.disetujuiKiriUserId() == null || request.disetujuiKananUserId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Disetujui kiri dan kanan wajib dipilih.");
    }
    requireUser(request.disetujuiKiriUserId());
    requireUser(request.disetujuiKananUserId());
    Set<Long> unique = new LinkedHashSet<>();
    if (request.anggotaUserIds() != null) {
      unique.addAll(request.anggotaUserIds());
    }
    for (Long userId : unique) {
      requireUser(userId);
      anggotaRepository
          .findByUserId(userId)
          .filter(row -> currentGrupId == null || !currentGrupId.equals(row.getGrupId()))
          .ifPresent(
              row -> {
                throw new ApiException(HttpStatus.CONFLICT, MSG_MECE);
              });
    }
    return new Validated(
        request.nama().trim(),
        request.kota().trim(),
        new ArrayList<>(unique),
        request.disetujuiKiriUserId(),
        request.disetujuiKananUserId());
  }

  private void requireUser(Long id) {
    UserAccount user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User tidak ditemukan."));
    if (!user.isActive()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "User tidak aktif.");
    }
  }

  private GrupResponse toResponse(BapCetakGrup row) {
    List<Long> anggota =
        anggotaRepository.findByGrupId(row.getId()).stream().map(BapCetakGrupAnggota::getUserId).toList();
    return new GrupResponse(
        row.getId(),
        row.getNama(),
        row.getKota(),
        anggota,
        row.getDisetujuiKiriUserId(),
        row.getDisetujuiKananUserId());
  }

  private record Validated(String nama, String kota, List<Long> anggota, Long kiri, Long kanan) {}
}
