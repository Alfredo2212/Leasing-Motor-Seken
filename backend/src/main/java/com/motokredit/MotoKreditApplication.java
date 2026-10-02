package com.motokredit;

import com.motokredit.debitur.config.FileStorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(FileStorageProperties.class)
@EnableScheduling
public class MotoKreditApplication {

  public static void main(String[] args) {
    SpringApplication.run(MotoKreditApplication.class, args);
  }
}
