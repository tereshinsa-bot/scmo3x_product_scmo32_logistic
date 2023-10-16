package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Коды ОАУ */
@Entity
@Table(name = "lgstcs_analytical_object",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_analytical_object_str_code_idx", columnNames = "str_code"),
    @UniqueConstraint(name = "bk_lgstcs_analytical_object_name_idx", columnNames = "name")
  }
)
public class AnalyticalObjectEntity extends DictEntityBase {

  @ColumnDefault("false")
  private Boolean obsoleted = false; //Устаревшая


  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
