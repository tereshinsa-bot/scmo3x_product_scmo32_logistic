package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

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

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

}
