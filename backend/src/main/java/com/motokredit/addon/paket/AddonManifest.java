package com.motokredit.addon.paket;

import java.util.List;
import java.util.Map;

/**
 * Isi manifest.json paket add-on.
 *
 * @param berkas path berkas di zip → SHA-256 heksadesimal huruf kecil
 */
public record AddonManifest(
    String paket, String versi, String minXentrix, List<String> fitur, Map<String, String> berkas) {}
