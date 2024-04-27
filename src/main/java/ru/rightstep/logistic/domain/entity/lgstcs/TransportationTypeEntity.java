package ru.rightstep.logistic.domain.entity.lgstcs;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Вид транспорта */
@Entity
@Table(name = "lgstcs_transportation_type", uniqueConstraints = {
  @UniqueConstraint(name = "bk_lgstcs_transportation_type_name_idx", columnNames = {"name"}),
  @UniqueConstraint(name = "bk_lgstcs_transportation_type_str_code_idx", columnNames = {"str_code"})
})
public class TransportationTypeEntity extends DictEntityBase {

  @Column(name = "required_auto_data")
  @ColumnDefault("false")
  private Boolean requiredAutoData = false;  //Заполнять реквизиты авто

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая


  public Boolean getRequiredAutoData() {
    return requiredAutoData;
  }

  public void setRequiredAutoData(Boolean requiredAutoData) {
    this.requiredAutoData = requiredAutoData;
  }

  public boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
