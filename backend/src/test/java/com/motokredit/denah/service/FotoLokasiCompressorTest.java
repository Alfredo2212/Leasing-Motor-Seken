package com.motokredit.denah.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class FotoLokasiCompressorTest {

  @Test
  void jpegDiBawah25Kb() throws Exception {
    BufferedImage image = new BufferedImage(900, 700, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = image.createGraphics();
    g.setColor(Color.WHITE);
    g.fillRect(0, 0, 900, 700);
    g.setColor(Color.BLUE);
    g.fillRect(40, 40, 200, 120);
    g.dispose();
    ByteArrayOutputStream raw = new ByteArrayOutputStream();
    ImageIO.write(image, "png", raw);
    byte[] jpeg = FotoLokasiCompressor.jpegMax(raw.toByteArray(), FotoLokasiCompressor.EDGE_MAX_BYTES);
    assertTrue(jpeg != null && jpeg.length <= FotoLokasiCompressor.EDGE_MAX_BYTES);
  }
}
