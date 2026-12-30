package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqCompany;
import com.xentrix.hq.domain.HqLicenseIssue;
import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqCompanyRepository;
import com.xentrix.hq.repo.HqLicenseIssueRepository;
import com.xentrix.hq.service.HqLicenseSigner.SignedToken;
import com.xentrix.hq.web.dto.HqBranchSeatResponse;
import com.xentrix.hq.web.dto.HqLicenseIssueRequest;
import com.xentrix.hq.web.dto.HqLicenseIssueResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HqLicenseIssueService {

  private final HqLicenseIssueRepository issueRepository;
  private final HqCompanyRepository companyRepository;
  private final HqAuthService authService;
  private final HqLicenseSigner signer;

  public HqLicenseIssueService(
      HqLicenseIssueRepository issueRepository,
      HqCompanyRepository companyRepository,
      HqAuthService authService,
      HqLicenseSigner signer) {
    this.issueRepository = issueRepository;
    this.companyRepository = companyRepository;
    this.authService = authService;
    this.signer = signer;
  }

  @Transactional
  public HqLicenseIssueResponse issue(HttpServletRequest request, HqLicenseIssueRequest body) {
    HqUser issuer = authService.requireUser(request);
    if (body == null || body.companyId() == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perusahaan wajib dipilih.");
    }
    HqCompany company =
        companyRepository
            .findById(body.companyId())
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Perusahaan tidak ditemukan."));
    if (!company.isAktif()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Perusahaan nonaktif tidak bisa di-issue lisensi.");
    }

    String kind = body.kind() == null ? "" : body.kind().trim().toUpperCase();
    boolean module = kind.equals("MODULE");
    if (!kind.equals("CORE") && !kind.equals("EDGE") && !kind.equals("BRANCH") && !module) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Jenis lisensi harus CORE, EDGE, BRANCH, atau MODULE.");
    }
    String paket = null;
    List<String> fitur = null;
    if (module) {
      paket = HqAddonCatalog.normalizePaket(body.paket());
      fitur = HqAddonCatalog.normalizeFitur(body.fitur());
    } else if ((body.paket() != null && !body.paket().isBlank())
        || (body.fitur() != null && !body.fitur().isEmpty())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Paket dan fitur hanya untuk jenis MODULE.");
    }
    String mid = HqMidCodes.canonicalize(body.mid());
    Integer seat = null;
    if (kind.equals("BRANCH")) {
      if (body.seat() == null) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seat BRANCH wajib dipilih.");
      }
      List<Integer> issued = issueRepository.findIssuedBranchSeats(company.getId(), mid);
      HqBranchSeatRules.assertSeatAllowed(body.seat(), issued);
      seat = body.seat();
    } else if (body.seat() != null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seat hanya untuk jenis BRANCH.");
    }

    String notes = HqCompanyService.normalizeNotes(body.notes());
    OffsetDateTime nbf = OffsetDateTime.now(HqLicenseSigner.JAKARTA).withNano(0);
    String nonce = signer.newNonce();
    SignedToken signed =
        module
            ? signer.signModule(mid, paket, fitur, nbf, nonce)
            : signer.sign(mid, kind, seat, nbf, nonce);

    HqLicenseIssue row = new HqLicenseIssue();
    row.setCompany(company);
    row.setKind(kind);
    row.setMid(mid);
    row.setSeat(seat);
    row.setNonce(signed.nonce());
    row.setNbf(signed.nbf().withOffsetSameInstant(ZoneOffset.UTC));
    row.setExp(signed.exp().withOffsetSameInstant(ZoneOffset.UTC));
    row.setIssuedAt(OffsetDateTime.now(ZoneOffset.UTC));
    row.setIssuedBy(issuer);
    row.setNotes(notes);
    row.setTokenPrefix(kind);
    if (module) {
      row.setAddonPaket(paket);
      row.setAddonFitur(String.join(",", fitur));
    }
    HqLicenseIssue saved = issueRepository.save(row);
    return HqLicenseIssueResponse.from(saved, signed.token());
  }

  @Transactional(readOnly = true)
  public List<HqLicenseIssueResponse> list(
      HttpServletRequest request,
      Long companyId,
      String kind,
      String mid,
      Integer seat,
      OffsetDateTime fromAt,
      OffsetDateTime toAt) {
    authService.requireUser(request);
    String kindFilter =
        kind == null || kind.isBlank() ? null : kind.trim().toUpperCase();
    String midFilter = null;
    if (mid != null && !mid.isBlank()) {
      midFilter = HqMidCodes.canonicalize(mid);
    }
    return issueRepository.search(companyId, kindFilter, midFilter, seat, fromAt, toAt).stream()
        .map(HqLicenseIssueResponse::history)
        .toList();
  }

  public List<HqAddonCatalog.Fitur> addonFitur(HttpServletRequest request) {
    authService.requireUser(request);
    return HqAddonCatalog.FITUR;
  }

  @Transactional(readOnly = true)
  public HqBranchSeatResponse branchSeats(
      HttpServletRequest request, Long companyId, String midRaw) {
    authService.requireUser(request);
    if (companyId == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perusahaan wajib dipilih.");
    }
    String mid = HqMidCodes.canonicalize(midRaw);
    List<Integer> issued = issueRepository.findIssuedBranchSeats(companyId, mid);
    return new HqBranchSeatResponse(HqBranchSeatRules.buildOptions(issued));
  }

  @Transactional(readOnly = true)
  public byte[] exportCsv(
      HttpServletRequest request,
      Long companyId,
      String kind,
      String mid,
      Integer seat,
      OffsetDateTime fromAt,
      OffsetDateTime toAt) {
    List<HqLicenseIssueResponse> rows = list(request, companyId, kind, mid, seat, fromAt, toAt);
    StringBuilder sb = new StringBuilder();
    sb.append("id,perusahaan,jenis,mid,seat,kode_cabang,nonce,nbf,exp,issued_at,issuer,notes,paket,fitur\n");
    for (HqLicenseIssueResponse r : rows) {
      sb.append(r.id())
          .append(',')
          .append(csv(r.companyNama()))
          .append(',')
          .append(csv(r.kind()))
          .append(',')
          .append(csv(r.mid()))
          .append(',')
          .append(r.seat() == null ? "" : r.seat())
          .append(',')
          .append(csv(r.kodeCabang()))
          .append(',')
          .append(csv(r.nonce()))
          .append(',')
          .append(csv(String.valueOf(r.nbf())))
          .append(',')
          .append(csv(String.valueOf(r.exp())))
          .append(',')
          .append(csv(String.valueOf(r.issuedAt())))
          .append(',')
          .append(csv(r.issuedByUsername()))
          .append(',')
          .append(csv(r.notes()))
          .append(',')
          .append(csv(r.paket()))
          .append(',')
          .append(csv(String.join(" ", r.fitur())))
          .append('\n');
    }
    return sb.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static String csv(String value) {
    if (value == null) {
      return "";
    }
    String escaped = value.replace("\"", "\"\"");
    if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
      return '"' + escaped + '"';
    }
    return escaped;
  }
}
