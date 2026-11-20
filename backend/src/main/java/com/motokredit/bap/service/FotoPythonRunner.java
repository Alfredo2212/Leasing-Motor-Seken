package com.motokredit.bap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class FotoPythonRunner {

  public static final double MIN_CONFIDENCE = 0.55;

  public record Sample(String path, String label) {}

  public record ImageRef(long id, String path) {}

  public record TrainOutcome(int trainCount, int testCount, double testAccuracy) {}

  public record Prediction(long id, String label, double confidence) {}

  private final ObjectMapper objectMapper;
  private final String python;
  private final Path storageRoot;

  public FotoPythonRunner(ObjectMapper objectMapper, FileStorageProperties properties) {
    this.objectMapper = objectMapper;
    this.python = properties.getFotoModelPython() == null || properties.getFotoModelPython().isBlank()
        ? "python"
        : properties.getFotoModelPython().trim();
    this.storageRoot = Path.of(properties.getFileStoragePathBap()).toAbsolutePath().normalize();
    this.configuredScript =
        properties.getFotoModelScript() == null || properties.getFotoModelScript().isBlank()
            ? null
            : Path.of(properties.getFotoModelScript()).toAbsolutePath().normalize();
  }

  private final Path configuredScript;

  public TrainOutcome train(List<Sample> samples, Path modelOut) {
    ObjectNode job = objectMapper.createObjectNode();
    ArrayNode images = job.putArray("images");
    for (Sample sample : samples) {
      ObjectNode node = images.addObject();
      node.put("path", sample.path());
      node.put("label", sample.label());
    }
    JsonNode result = run("train", job, modelOut, 45);
    return new TrainOutcome(
        result.path("trainCount").asInt(),
        result.path("testCount").asInt(),
        result.path("testAccuracy").asDouble());
  }

  public List<Prediction> predict(Path model, List<ImageRef> images) {
    ObjectNode job = objectMapper.createObjectNode();
    ArrayNode nodes = job.putArray("images");
    for (ImageRef image : images) {
      ObjectNode node = nodes.addObject();
      node.put("id", image.id());
      node.put("path", image.path());
    }
    JsonNode result = run("predict", job, model, 5);
    List<Prediction> predictions = new ArrayList<>();
    for (JsonNode node : result.path("predictions")) {
      String label = node.path("label").isNull() ? null : node.path("label").asText();
      predictions.add(new Prediction(node.path("id").asLong(), label, node.path("confidence").asDouble()));
    }
    return predictions;
  }

  private JsonNode run(String command, ObjectNode job, Path model, int timeoutMinutes) {
    try {
      Path script = script();
      Path jobFile = Files.createTempFile("foto-model-", ".json");
      Path logFile = Files.createTempFile("foto-model-out-", ".json");
      Files.writeString(jobFile, objectMapper.writeValueAsString(job), StandardCharsets.UTF_8);
      Process process =
          new ProcessBuilder(python, script.toString(), command, jobFile.toString(), model.toString())
              .redirectErrorStream(true)
              .redirectOutput(logFile.toFile())
              .start();
      boolean finished = process.waitFor(timeoutMinutes, TimeUnit.MINUTES);
      String output = Files.readString(logFile, StandardCharsets.UTF_8);
      Files.deleteIfExists(jobFile);
      Files.deleteIfExists(logFile);
      if (!finished) {
        process.destroyForcibly();
        throw new IllegalStateException("Skrip PyTorch melewati batas waktu.");
      }
      JsonNode json = output.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(output);
      if (process.exitValue() != 0 || !json.path("ok").asBoolean(false)) {
        String message = json.path("message").asText("Skrip PyTorch gagal.");
        throw new IllegalStateException(message);
      }
      return json;
    } catch (IllegalStateException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menjalankan PyTorch: " + ex.getMessage(), ex);
    }
  }

  private Path script() throws Exception {
    if (configuredScript != null) {
      return configuredScript;
    }
    Path dest = storageRoot.resolve("model-ai/foto_agunan.py");
    Files.createDirectories(dest.getParent());
    ClassPathResource resource = new ClassPathResource("model-ai/foto_agunan.py");
    try (InputStream in = resource.getInputStream()) {
      Files.copy(in, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
    return dest;
  }
}
