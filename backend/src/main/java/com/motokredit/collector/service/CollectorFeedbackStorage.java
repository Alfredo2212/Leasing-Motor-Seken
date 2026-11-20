package com.motokredit.collector.service;

import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CollectorFeedbackStorage {

  private final Path root;

  public CollectorFeedbackStorage(FileStorageProperties properties) {
    this.root = Path.of(properties.getFileStoragePathCollector()).toAbsolutePath().normalize();
  }

  public String store(long edgeFeedbackId, String fotoBase64) throws IOException {
    if (fotoBase64 == null || fotoBase64.isBlank()) {
      return null;
    }
    byte[] data = Base64.getDecoder().decode(fotoBase64.trim());
    Files.createDirectories(root);
    String name = edgeFeedbackId + "-" + UUID.randomUUID() + ".jpg";
    Path target = root.resolve(name).normalize();
    if (!target.startsWith(root)) {
      throw new IOException("Path foto Collector tidak valid.");
    }
    Files.write(target, data);
    return name;
  }

  public byte[] read(String relative) throws IOException {
    if (relative == null || relative.isBlank()) {
      return null;
    }
    Path path = root.resolve(relative).normalize();
    if (!path.startsWith(root) || !Files.isRegularFile(path)) {
      return null;
    }
    return Files.readAllBytes(path);
  }
}
