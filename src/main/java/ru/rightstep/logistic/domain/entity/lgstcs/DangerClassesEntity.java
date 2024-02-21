package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Классы опасности */
@Entity
@Table(name="lgstcs_danger_classes", uniqueConstraints={
  @UniqueConstraint(name="bk_lgstcs_danger_classes_code_idx", columnNames="str_code"),
  @UniqueConstraint(name="bk_lgstcs_danger_classes_str_unNumber_idx", columnNames="unNumber")
})
public class DangerClassesEntity extends DictEntityBase {

  private String hazardClass;
  private String unNumber;
  private String description;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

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
