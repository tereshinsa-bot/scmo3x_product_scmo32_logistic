package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Страхование */
@Entity
@Table(name="lgstcs_insurance", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_insurance_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_insurance_code_idx", columnNames={"str_code"})
})
public class InsuranceEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  @Column(name = "default_value", nullable = false)
  @ColumnDefault("false")
  private boolean defaultValue = false; //По умолчанию


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    if (this.obsoleted) {
      this.setDefaultValue(false);
    }
  }

  @Override
  protected void doPreUpdate() {
    super.doPreUpdate();
    if (this.obsoleted) {
      this.setDefaultValue(false);
    }
  }


  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

  public boolean getDefaultValue() {
    return defaultValue;
  }

  public void setDefaultValue(boolean defaultValue) {
    this.defaultValue = defaultValue;
  }

}
