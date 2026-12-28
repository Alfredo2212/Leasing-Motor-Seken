package com.motokredit.scoring.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.scoring.domain.ScoringParameter;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.repo.ScoringParameterRepository;
import com.motokredit.scoring.web.dto.ScoringDtos.ParameterResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScoringParameterService {

  static final String JUDUL_TIDAK_VALID = "Parameter Scoring tidak dapat disimpan";

  private final ScoringParameterRepository repository;
  private final UserAccountRepository userRepository;
  private final ScoringValidator validator;
  private final MenuAccessService menuAccessService;

  public ScoringParameterService(
      ScoringParameterRepository repository,
      UserAccountRepository userRepository,
      ScoringValidator validator,
      MenuAccessService menuAccessService) {
    this.repository = repository;
    this.userRepository = userRepository;
    this.validator = validator;
    this.menuAccessService = menuAccessService;
  }

  /** Wizard Scoring juga butuh label indikator dan daftar jenis agunan. */
  @Transactional(readOnly = true)
  public ParameterResponse get(UserAccount actor) {
    menuAccessService.requireAnyMenu(
        actor, MenuCodes.PENGAJUAN_SCORING, MenuCodes.MASTER_SCORING);
    return repository
        .findById(ScoringParameter.SINGLETON_ID)
        .map(this::toResponse)
        .orElseGet(() -> new ParameterResponse(ScoringParameterDefaults.create(), null, null, null));
  }

  @Transactional
  public ParameterResponse update(UserAccount actor, ScoringParameterData data) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_SCORING);
    List<ScoringPesan> blocking =
        validator.validasiParameter(data).stream().filter(ScoringPesan::isBlocking).toList();
    if (!blocking.isEmpty()) {
      throw new ScoringValidasiException(JUDUL_TIDAK_VALID, blocking);
    }
    ScoringParameter row =
        repository.findById(ScoringParameter.SINGLETON_ID).orElseGet(ScoringParameter::new);
    row.setData(data);
    row.setUpdatedBy(actor.getId());
    row.touchUpdatedAt();
    return toResponse(repository.save(row));
  }

  /** Parameter global saat ini; disalin ke scoring baru. Tanpa cek menu (dipakai service lain). */
  @Transactional(readOnly = true)
  public ScoringParameterData current() {
    return repository
        .findById(ScoringParameter.SINGLETON_ID)
        .map(ScoringParameter::getData)
        .orElseGet(ScoringParameterDefaults::create);
  }

  private ParameterResponse toResponse(ScoringParameter row) {
    String nama =
        row.getUpdatedBy() == null
            ? null
            : userRepository
                .findById(row.getUpdatedBy())
                .map(UserAccount::getFullName)
                .orElse("User " + row.getUpdatedBy());
    return new ParameterResponse(row.getData(), row.getUpdatedBy(), nama, row.getUpdatedAt());
  }
}
