package com.xentrix.hq.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Aturan dropdown seat BRANCH (HQ §3): seat berikutnya otomatis setelah seat sebelumnya pernah
 * di-generate; merah = belum pernah; hijau = sudah ≥1. Override loncat seat = tidak.
 */
public final class HqBranchSeatRules {

  private HqBranchSeatRules() {}

  public record SeatOption(int seat, String kodeCabang, boolean issued) {}

  public static List<SeatOption> buildOptions(List<Integer> issuedSeats) {
    Set<Integer> issued = new HashSet<>();
    if (issuedSeats != null) {
      for (Integer s : issuedSeats) {
        if (s != null && s >= 2) {
          issued.add(s);
        }
      }
    }
    int maxIssued = issued.stream().mapToInt(Integer::intValue).max().orElse(1);
    int next = maxIssued + 1;
    List<SeatOption> options = new ArrayList<>();
    for (int seat = 2; seat <= next; seat++) {
      options.add(new SeatOption(seat, formatSeat(seat), issued.contains(seat)));
    }
    return options;
  }

  public static void assertSeatAllowed(int seat, List<Integer> issuedSeats) {
    if (seat < 2) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seat BRANCH minimal 2.");
    }
    boolean allowed = buildOptions(issuedSeats).stream().anyMatch(o -> o.seat() == seat);
    if (!allowed) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Seat "
              + formatSeat(seat)
              + " belum boleh di-generate. Generate seat sebelumnya terlebih dahulu.");
    }
  }

  public static String formatSeat(int seat) {
    return String.format("%03d", seat);
  }
}
