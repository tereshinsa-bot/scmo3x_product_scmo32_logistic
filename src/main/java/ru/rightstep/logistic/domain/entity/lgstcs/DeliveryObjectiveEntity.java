package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Типы потребности */
@Entity
@Table(name = "lgstcs_delivery_objective",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_delivery_objective_str_code_idx", columnNames = "str_code"),
    @UniqueConstraint(name = "bk_lgstcs_delivery_objective_name_idx", columnNames = "name")
  }
)
public class DeliveryObjectiveEntity extends DictEntityBase {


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


  public boolean getDefaultValue() {
    return defaultValue;
  }

  public void setDefaultValue(boolean defaultValue) {
    this.defaultValue = defaultValue;
  }

}
