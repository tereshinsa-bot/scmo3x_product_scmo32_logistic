package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Назначение груза */
@Entity
@Table(name="lgstcs_shipping_reason", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_shipping_reason_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_shipping_reason_code_idx", columnNames={"str_code"})
})
public class ShippingReasonEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

}
