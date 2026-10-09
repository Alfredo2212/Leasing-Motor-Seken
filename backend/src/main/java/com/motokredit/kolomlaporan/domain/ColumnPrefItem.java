package com.motokredit.kolomlaporan.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Preferensi satu kolom yang disimpan di DB (bukan katalog).
 * Katalog label/locked/exportable ada di frontend.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ColumnPrefItem {

  private String key;
  private boolean visible = true;
  private int order;

  public ColumnPrefItem() {}

  public ColumnPrefItem(String key, boolean visible, int order) {
    this.key = key;
    this.visible = visible;
    this.order = order;
  }

  public String getKey() {
    return key;
  }

  public void setKey(String key) {
    this.key = key;
  }

  public boolean isVisible() {
    return visible;
  }

  public void setVisible(boolean visible) {
    this.visible = visible;
  }

  public int getOrder() {
    return order;
  }

  public void setOrder(int order) {
    this.order = order;
  }
}
