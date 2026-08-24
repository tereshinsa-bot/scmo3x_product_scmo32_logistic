package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.DictEntityBase;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Классы опасности */
@Entity
@Table(name="lgstcs_danger_classes", uniqueConstraints={
  @UniqueConstraint(name="bk_lgstcs_danger_classes_code_idx", columnNames="str_code"),
  @UniqueConstraint(name="bk_lgstcs_danger_classes_str_unnumber_idx", columnNames="unnumber")
})
public class DangerClassesEntity extends DictEntityBase {

  private String hazardClass;
  private String unNumber;
  private String description;

  public String getHazardClass() {
    return hazardClass;
  }

  public void setHazardClass(String hazardClass) {
    this.hazardClass = hazardClass;
  }

  public String getUnNumber() {
    return unNumber;
  }

  public void setUnNumber(String unNumber) {
    this.unNumber = unNumber;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}
