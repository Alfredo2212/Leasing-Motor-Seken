package com.motokredit;

import com.motokredit.backup.config.BackupProperties;
import com.motokredit.debitur.config.FileStorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = MailSenderAutoConfiguration.class)
@EnableConfigurationProperties({FileStorageProperties.class, BackupProperties.class})
@EnableScheduling
public class MotoKreditApplication {

  public static void main(String[] args) {
    SpringApplication.run(MotoKreditApplication.class, args);
  }
}
