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

/** Условия поставки */
@Entity
@Table(name = "lgstcs_incoterm", uniqueConstraints = {
  @UniqueConstraint(name = "bk_lgstcs_incoterm_name_idx", columnNames = "name"),
  @UniqueConstraint(name = "bk_lgstcs_incoterm_str_code_idx", columnNames = "str_code")
})
public class IncotermEntity extends DictEntityBase {

  public IncotermEntity() {
  }

  public IncotermEntity(String name, String descriptionEn, String description) {
    super();
    setName(name);
    setDescription(description);
    setDescriptionEn(descriptionEn);
    setStormSingleString(name);
    setSystem(true);
  }

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Column(name = "description_en", length = DESCRIPTION_LENGTH)
  private String descriptionEn;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая


  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getDescriptionEn() {
    return descriptionEn;
  }

  public void setDescriptionEn(String descriptionEn) {
    this.descriptionEn = descriptionEn;
  }

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
