package com.xentrix.hq.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xentrix.hq.config.HqProperties;
import com.xentrix.hq.domain.HqCompany;
import com.xentrix.hq.domain.HqLicenseIssue;
import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqCompanyRepository;
import com.xentrix.hq.repo.HqLicenseIssueRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.springframework.test.util.ReflectionTestUtils;

/** Lingkungan HQ di memori dengan kunci sementara. */
final class HqAddonFixture {

  static final String MID = "ABCDEFGHJKLMNPQRSTUVWXY23";
  static final KeyPair KEYS = generate();

  final HqProperties props = new HqProperties();
  final HqCompany company = new HqCompany();
  final HqCompanyRepository companies = mock(HqCompanyRepository.class);
  final HqLicenseIssueRepository issues = mock(HqLicenseIssueRepository.class);
  final HqAuthService auth = mock(HqAuthService.class);
  final List<HqLicenseIssue> issued = new ArrayList<>();
  final HqLicenseSigner signer;
  final HqLicenseIssueService licenses;

  HqAddonFixture(Path root) throws Exception {
    Path key = root.resolve("uji.pem");
    Files.writeString(
        key,
        "-----BEGIN PRIVATE KEY-----\n"
            + Base64.getMimeEncoder().encodeToString(KEYS.getPrivate().getEncoded())
            + "\n-----END PRIVATE KEY-----\n");
    props.setLicensePrivateKey(key.toString());
    props.setPackageArchiveDir(root.toString());
    ReflectionTestUtils.setField(company, "id", 7L);
    company.setNama("PT Uji");
    company.setAktif(true);
    HqUser user = new HqUser();
    user.setUsername("admin");
    when(auth.requireUser(any())).thenReturn(user);
    when(companies.findById(7L)).thenReturn(Optional.of(company));
    when(issues.save(any()))
        .thenAnswer(
            i -> {
              issued.add(i.getArgument(0));
              return i.getArgument(0);
            });
    signer = new HqLicenseSigner(props);
    licenses = new HqLicenseIssueService(issues, companies, auth, signer);
  }

  private static KeyPair generate() {
    try {
      KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
      g.initialize(2048);
      return g.generateKeyPair();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }
}
