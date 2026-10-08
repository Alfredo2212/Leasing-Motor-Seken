package com.motokredit.common.web;

import java.util.Locale;
import org.springframework.http.MediaType;

/** Resolve MIME type for stored JPG/PNG uploads (avoids octet-stream + nosniff blocking &lt;img&gt;). */
public final class ImageMediaTypes {

  private ImageMediaTypes() {}

  private static final MediaType IMAGE_WEBP = MediaType.parseMediaType("image/webp");

  public static MediaType fromPathOrFilename(String pathOrFilename) {
    if (pathOrFilename == null || pathOrFilename.isBlank()) {
      return MediaType.IMAGE_JPEG;
    }
    String lower = pathOrFilename.toLowerCase(Locale.ROOT);
    if (lower.endsWith(".png")) {
      return MediaType.IMAGE_PNG;
    }
    if (lower.endsWith(".webp")) {
      return IMAGE_WEBP;
    }
    return MediaType.IMAGE_JPEG;
  }
}
