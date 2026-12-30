package com.motokredit.license.repo;

import java.sql.Timestamp;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcLicenseModuleRedeemRepository implements LicenseModuleRedeemRepository {

  private final JdbcTemplate jdbc;

  public JdbcLicenseModuleRedeemRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean existsByNonce(String nonce) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM license_module_redeems WHERE nonce = ?)",
            Boolean.class,
            nonce));
  }

  @Override
  public void save(Redeem r) {
    jdbc.update(
        """
        INSERT INTO license_module_redeems (paket, machine_code, nonce, token, redeemed_at)
        VALUES (?, ?, ?, ?, ?)
        """,
        r.paket(),
        r.machineCode(),
        r.nonce(),
        r.token(),
        Timestamp.from(r.redeemedAt()));
  }

  @Override
  public List<Redeem> latestPerPaket(String machineCode) {
    return jdbc.query(
        """
        SELECT DISTINCT ON (paket) paket, machine_code, nonce, token, redeemed_at
          FROM license_module_redeems
         WHERE machine_code = ?
         ORDER BY paket, id DESC
        """,
        (rs, i) ->
            new Redeem(
                rs.getString(1),
                rs.getString(2),
                rs.getString(3),
                rs.getString(4),
                rs.getTimestamp(5).toInstant()),
        machineCode);
  }
}
