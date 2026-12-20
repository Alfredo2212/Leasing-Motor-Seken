package com.xentrix.hq.web.dto;

/**
 * {@code kind}: {@code UPDATE} (From→To, resolve Delta/Full), {@code FULL} (init/repair), atau
 * legacy {@code DELTA}/{@code FULL} dengan {@code versionLabel} saja.
 */
public record HqPackageRequestDto(
    Long companyId, String kind, String versionLabel, String fromVersion, String notes) {}
