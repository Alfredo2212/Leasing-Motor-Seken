package com.motokredit.addon;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.license.LicenseRequestCode;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseBranchRedeemRepository;
import com.motokredit.license.repo.LicenseModuleRedeemRepository;
import com.motokredit.license.repo.LicenseStateRepository;
import com.motokredit.license.service.FactoryWipeService;
import com.motokredit.license.service.LicenseService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** LicenseService sungguhan dengan penyimpanan di memori. */
public final class LicenseFixture {

  public static final LicenseRequestCode MESIN = new LicenseRequestCode("mesin-uji");
  public static final String MID = MESIN.canonical();
  public static final String MID_LAIN = new LicenseRequestCode("mesin-lain").canonical();

  public final LicenseState state = new LicenseState();
  public final List<LicenseModuleRedeemRepository.Redeem> redeems = new ArrayList<>();
  public final FactoryWipeService wipe = mock(FactoryWipeService.class);
  public final LicenseService service;

  private final LicenseStateRepository states = mock(LicenseStateRepository.class);

  public LicenseFixture() {
    when(states.findById(any())).thenReturn(Optional.of(state));
    when(states.save(any())).thenAnswer(i -> i.getArgument(0));
    state.setFirstLoginAt(AddonTestKeys.NOW);
    state.setFirstLoginBusinessDate(LocalDate.of(2026, 12, 30));
    service = serviceAt(AddonTestKeys.NOW);
  }

  public LicenseService serviceAt(Instant now) {
    return new LicenseService(
        states,
        mock(LicenseBranchRedeemRepository.class),
        mock(MasterCabangService.class),
        null,
        null,
        null,
        AddonTestKeys.verifier(now),
        MESIN,
        wipe,
        Clock.fixed(now, LicenseService.ZONE),
        new MemoryRedeems());
  }

  public LicenseFixture coreAktif() {
    state.setUnlockedAt(AddonTestKeys.NOW);
    state.setBoundMachineCode(MID);
    return this;
  }

  private final class MemoryRedeems implements LicenseModuleRedeemRepository {
    @Override
    public boolean existsByNonce(String nonce) {
      return redeems.stream().anyMatch(r -> r.nonce().equals(nonce));
    }

    @Override
    public void save(Redeem redeem) {
      redeems.add(redeem);
    }

    @Override
    public List<Redeem> latestPerPaket(String machineCode) {
      Map<String, Redeem> latest = new TreeMap<>();
      redeems.stream()
          .filter(r -> r.machineCode().equals(machineCode))
          .forEach(r -> latest.put(r.paket(), r));
      return List.copyOf(latest.values());
    }
  }
}
