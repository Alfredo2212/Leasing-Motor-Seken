package com.motokredit.edge;

/** Baca status entitlement EDGE (hindari ketergantungan berat di filter menu). */
public interface EdgeLicenseCheck {

  boolean isEdgeLicensed();
}
