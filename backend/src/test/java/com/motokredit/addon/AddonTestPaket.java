package com.motokredit.addon;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.addon.paket.AddonArsip;
import com.motokredit.addon.repo.AddonPaketRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Pembuat paket uji dan penyimpanan paket di memori. */
public final class AddonTestPaket {

  private AddonTestPaket() {}

  public static byte[] zip(String paket, String versi, Map<String, byte[]> berkas) {
    return zip(paket, versi, berkas, m -> {}, e -> {});
  }

  public static byte[] zip(
      String paket,
      String versi,
      Map<String, byte[]> berkas,
      Consumer<Map<String, Object>> ubahManifest,
      Consumer<Map<String, byte[]>> ubahEntri) {
    try {
      Map<String, String> hash = new TreeMap<>();
      berkas.forEach((k, v) -> hash.put(k, AddonArsip.sha256(v)));
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("format", 1);
      m.put("paket", paket);
      m.put("versi", versi);
      m.put("minXentrix", "1.0.14");
      m.put("fitur", List.of(AddonModules.SURAT_PK));
      m.put("berkas", hash);
      ubahManifest.accept(m);
      byte[] manifest = new ObjectMapper().writeValueAsBytes(m);
      ByteArrayOutputStream data = new ByteArrayOutputStream();
      data.write(AddonArsip.AWALAN.getBytes(StandardCharsets.US_ASCII));
      data.write(manifest);
      Map<String, byte[]> entri = new LinkedHashMap<>();
      entri.put(AddonArsip.MANIFEST, manifest);
      entri.put(
          AddonArsip.TANDA_TANGAN,
          Base64.getEncoder().encode(AddonTestKeys.sign(data.toByteArray())));
      entri.putAll(berkas);
      ubahEntri.accept(entri);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (ZipOutputStream z = new ZipOutputStream(out)) {
        for (Map.Entry<String, byte[]> e : entri.entrySet()) {
          z.putNextEntry(new ZipEntry(e.getKey()));
          z.write(e.getValue());
          z.closeEntry();
        }
      }
      return out.toByteArray();
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  public static final class Memori implements AddonPaketRepository {
    public final Map<String, Baru> isi = new TreeMap<>();
    public boolean gagal;

    @Override
    public void kunci() {}

    @Override
    public List<Terpasang> semua() {
      if (gagal) {
        throw new IllegalStateException("db");
      }
      List<Terpasang> hasil = new ArrayList<>();
      for (Baru b : isi.values()) {
        Map<String, String> hash = new HashMap<>();
        b.berkasPerFitur()
            .values()
            .forEach(f -> f.forEach((k, v) -> hash.put(k, AddonArsip.sha256(v))));
        hasil.add(
            new Terpasang(
                b.nama(),
                b.versi(),
                b.manifest(),
                b.tandaTangan(),
                b.dipasangPada(),
                b.dipasangOleh(),
                List.copyOf(b.berkasPerFitur().keySet()),
                hash));
      }
      return hasil;
    }

    @Override
    public Map<String, byte[]> berkas(String paket, String fitur) {
      return isi.get(paket).berkasPerFitur().getOrDefault(fitur, Map.of());
    }

    @Override
    public void simpan(Baru baru) {
      isi.put(baru.nama(), baru);
    }
  }
}
