package ru.rightstep.logistic.domain.entity.mdm;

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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;

import javax.persistence.*;

@Entity
@Table(name = "mdm_itemlogistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "item_id"))
public class ItemLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private ItemEntity item;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logistic_classification_id")
  private ClassifierEntity logisticClassification;


  @Transient
  public Integer getSn() {
    try {
      return this.getItem() != null ? Integer.parseInt(this.getItem().getCode()) : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }


  public ItemEntity getItem() {
    return item;
  }

  public void setItem(ItemEntity item) {
    this.item = item;
  }

  public ClassifierEntity getLogisticClassification() {
    return logisticClassification;
  }

  public void setLogisticClassification(ClassifierEntity logisticClassification) {
    this.logisticClassification = logisticClassification;
  }

}
