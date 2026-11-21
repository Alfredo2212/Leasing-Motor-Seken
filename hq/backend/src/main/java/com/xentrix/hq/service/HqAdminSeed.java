package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqUserRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seed akun HQ default (dev/lab). Username {@code admin}, password {@code Admin@123}. Ganti di
 * produksi.
 */
@Component
public class HqAdminSeed implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(HqAdminSeed.class);

  public static final String DEFAULT_USERNAME = "admin";
  public static final String DEFAULT_PASSWORD = "Admin@123";

  private final HqUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public HqAdminSeed(HqUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (userRepository.existsByUsernameIgnoreCase(DEFAULT_USERNAME)) {
      return;
    }
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    HqUser admin = new HqUser();
    admin.setUsername(DEFAULT_USERNAME);
    admin.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
    admin.setFullName("Administrator HQ");
    admin.setAktif(true);
    admin.setCreatedAt(now);
    admin.setUpdatedAt(now);
    userRepository.save(admin);
    log.info("Seed user HQ default '{}'. Ganti password di produksi.", DEFAULT_USERNAME);
  }
}
