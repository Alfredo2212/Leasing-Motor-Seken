package com.motokredit.denah.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/** Kompresi foto lokasi untuk push Edge. Target keras 25 KB. */
public final class FotoLokasiCompressor {

  public static final int EDGE_MAX_BYTES = 25 * 1024;

  private FotoLokasiCompressor() {}

  public static byte[] jpegMax(byte[] source, int maxBytes) {
    if (source == null || source.length == 0) {
      return null;
    }
    if (source.length <= maxBytes && looksLikeJpeg(source)) {
      return source;
    }
    BufferedImage image = read(source);
    if (image == null) {
      return source.length <= maxBytes ? source : null;
    }
    BufferedImage current = image;
    for (int pass = 0; pass < 6; pass++) {
      for (float quality = 0.7f; quality >= 0.15f; quality -= 0.15f) {
        byte[] jpeg = writeJpeg(current, quality);
        if (jpeg != null && jpeg.length <= maxBytes) {
          return jpeg;
        }
      }
      int nextW = Math.max(32, current.getWidth() / 2);
      int nextH = Math.max(32, current.getHeight() / 2);
      if (nextW == current.getWidth() && nextH == current.getHeight()) {
        break;
      }
      current = scale(current, nextW, nextH);
    }
    byte[] last = writeJpeg(current, 0.1f);
    return last != null && last.length <= maxBytes ? last : null;
  }

  private static boolean looksLikeJpeg(byte[] source) {
    return source.length > 3 && (source[0] & 0xFF) == 0xFF && (source[1] & 0xFF) == 0xD8;
  }

  private static BufferedImage read(byte[] source) {
    try {
      BufferedImage raw = ImageIO.read(new ByteArrayInputStream(source));
      if (raw == null) {
        return null;
      }
      BufferedImage rgb = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = rgb.createGraphics();
      g.setColor(Color.WHITE);
      g.fillRect(0, 0, raw.getWidth(), raw.getHeight());
      g.drawImage(raw, 0, 0, null);
      g.dispose();
      return rgb;
    } catch (Exception ex) {
      return null;
    }
  }

  private static BufferedImage scale(BufferedImage source, int width, int height) {
    Image scaled = source.getScaledInstance(width, height, Image.SCALE_SMOOTH);
    BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = out.createGraphics();
    g.drawImage(scaled, 0, 0, null);
    g.dispose();
    return out;
  }

  private static byte[] writeJpeg(BufferedImage image, float quality) {
    Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
    if (!writers.hasNext()) {
      return null;
    }
    ImageWriter writer = writers.next();
    try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageOutputStream ios = ImageIO.createImageOutputStream(bytes)) {
      writer.setOutput(ios);
      ImageWriteParam param = writer.getDefaultWriteParam();
      if (param.canWriteCompressed()) {
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
      }
      writer.write(null, new IIOImage(image, null, null), param);
      return bytes.toByteArray();
    } catch (Exception ex) {
      return null;
    } finally {
      writer.dispose();
    }
  }
}
