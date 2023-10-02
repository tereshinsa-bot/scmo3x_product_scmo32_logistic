package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Коды имущества */
@Entity
@Table(name="lgstcs_property_codes", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_property_codes_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_property_codes_str_code_idx", columnNames={"str_code"})
})
public class PropertyCodesEntity extends DictEntityBase {

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }
}
