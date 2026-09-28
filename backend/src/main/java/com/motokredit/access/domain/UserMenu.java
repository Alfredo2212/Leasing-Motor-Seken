package com.motokredit.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "user_menus",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_user_menus_user_menu",
        columnNames = {"user_id", "menu_code"}))
public class UserMenu {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "menu_code", nullable = false, length = 64)
  private String menuCode;

  protected UserMenu() {
  }

  public UserMenu(Long userId, String menuCode) {
    this.userId = userId;
    this.menuCode = menuCode;
  }

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public String getMenuCode() {
    return menuCode;
  }
}
