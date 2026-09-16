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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceItem;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.UnitMeasureEntity;

import jakarta.persistence.*;

/** Услуга */
@Entity
@Table(
  name = "lgstcs_serviceitem",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_serviceitem_servicetype_id_item_id_idx", columnNames = {"servicetype_id", "item_id"}
  )
)
public class ServiceItemEntity extends EntityBase implements IParent {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "servicetype_id")
  private ServiceTypeEntity serviceType; //Тип услуги

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemEntity item; //Услуга

  @ManyToOne(fetch=FetchType.LAZY)
  private UnitMeasureEntity unitmeasure; //ЕИ

  @Column(name = "calculation_rule")
  @Enumerated(EnumType.STRING)
  private ServiceItem.CALCULATION_RULE calculationRule; //Правило расчета


  @Override
  public EntityBase getParent() {
    return serviceType;
  }


  public ServiceTypeEntity getServiceType() {
    return serviceType;
  }

  public void setServiceType(ServiceTypeEntity serviceType) {
    this.serviceType = serviceType;
  }

  public ItemEntity getItem() {
    return item;
  }

  public void setItem(ItemEntity item) {
    this.item = item;
  }

  public UnitMeasureEntity getUnitmeasure() {
    return unitmeasure;
  }

  public void setUnitmeasure(UnitMeasureEntity unitmeasure) {
    this.unitmeasure = unitmeasure;
  }

  public ServiceItem.CALCULATION_RULE getCalculationRule() {
    return calculationRule;
  }

  public void setCalculationRule(ServiceItem.CALCULATION_RULE calculationRule) {
    this.calculationRule = calculationRule;
  }

}
