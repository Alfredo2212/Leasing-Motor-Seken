package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "libur_fix")
public class LiburFix {

  @Id
  @Column(name = "day_of_week")
  private Short dayOfWeek;

  public LiburFix() {
  }

  public LiburFix(Short dayOfWeek) {
    this.dayOfWeek = dayOfWeek;
  }

  public Short getDayOfWeek() {
    return dayOfWeek;
  }

  public void setDayOfWeek(Short dayOfWeek) {
    this.dayOfWeek = dayOfWeek;
  }
}
