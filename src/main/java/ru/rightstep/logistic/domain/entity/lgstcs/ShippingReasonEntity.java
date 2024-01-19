package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Назначение груза */
@Entity
@Table(name="lgstcs_shipping_reason", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_shipping_reason_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_shipping_reason_code_idx", columnNames={"str_code"})
})
public class ShippingReasonEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая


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

}
