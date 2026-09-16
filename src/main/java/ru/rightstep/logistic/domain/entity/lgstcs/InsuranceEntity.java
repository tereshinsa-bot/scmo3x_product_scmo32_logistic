package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.*;

import org.hibernate.annotations.ColumnDefault;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Страхование */
@Entity
@Table(name="lgstcs_insurance", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_insurance_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_insurance_code_idx", columnNames={"str_code"})
})
public class InsuranceEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Column(name = "default_value", nullable = false)
  @ColumnDefault("false")
  private boolean defaultValue = false; //По умолчанию


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    if (this.isObsoleted()) {
      this.setDefaultValue(false);
    }
  }

  @Override
  protected void doPreUpdate() {
    super.doPreUpdate();
    if (this.isObsoleted()) {
      this.setDefaultValue(false);
    }
  }


  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public boolean getDefaultValue() {
    return defaultValue;
  }

  public void setDefaultValue(boolean defaultValue) {
    this.defaultValue = defaultValue;
  }

}
