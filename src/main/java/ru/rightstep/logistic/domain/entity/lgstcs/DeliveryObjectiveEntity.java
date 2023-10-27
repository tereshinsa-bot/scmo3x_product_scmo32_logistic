package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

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

  @ColumnDefault("false")
  private Boolean obsoleted = false; //Устаревшая


  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
