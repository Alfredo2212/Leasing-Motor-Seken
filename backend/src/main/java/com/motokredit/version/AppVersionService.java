package com.motokredit.version;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class AppVersionService {

  public static final String PRODUCT_NAME = "Xentrix";

  private final String version;

  public AppVersionService(@Value("${MOTOKREDIT_APP_VERSION:}") String fromEnv) {
    this.version = resolve(fromEnv);
  }

  public String product() {
    return PRODUCT_NAME;
  }

  public String version() {
    return version;
  }

  private static String resolve(String fromEnv) {
    if (fromEnv != null && !fromEnv.isBlank()) {
      return fromEnv.trim();
    }
    String fromClasspath = readClasspathVersion();
    if (fromClasspath != null && !fromClasspath.isBlank()) {
      return fromClasspath;
    }
    return "dev";
  }

  private static String readClasspathVersion() {
    ClassPathResource resource = new ClassPathResource("app.version");
    if (!resource.exists()) {
      return null;
    }
    try (InputStream in = resource.getInputStream()) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
    } catch (IOException ex) {
      return null;
    }
  }
}
