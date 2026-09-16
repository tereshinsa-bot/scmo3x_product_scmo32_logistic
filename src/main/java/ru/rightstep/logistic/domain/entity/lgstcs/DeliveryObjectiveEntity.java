package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.*;

import org.hibernate.annotations.ColumnDefault;

import ru.rightstep.core.domain.entity.DictEntityBase;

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

  @Column(length = DESCRIPTION_LENGTH)
  private String description;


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

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

}
