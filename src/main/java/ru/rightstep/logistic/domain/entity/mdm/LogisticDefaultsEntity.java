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
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;

import javax.persistence.*;

@Entity
@Table(name = "mdm_logistic_defaults")
public class LogisticDefaultsEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  private SiteEntity site; //Площадка

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemTypeEntity itemtype; //Вид ТМЦ для эталонных маршрутов

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "itemtype_leverage_id")
  private ItemTypeEntity itemtypeLeverage; //Вид ТМЦ для плеч

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemPlanningGroupEntity itemplanninggroup;  //Группа планирования ТМЦ

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemInventoryGroupEntity iteminventorygroup; //Группа складского учета ТМЦ

  @ManyToOne(fetch = FetchType.LAZY)
  private UnitMeasureEntity unitmeasure; //Единица измерения

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemModelEntity model;  //Модель изделия

  @ManyToOne(fetch = FetchType.LAZY)
  private ItemEntity item; //ТМЦ заявки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "unitmeasure_service_id")
  private UnitMeasureEntity unitmeasureService; //Единица измерения для расчета услуг


  public SiteEntity getSite() {
    return site;
  }

  public void setSite(SiteEntity site) {
    this.site = site;
  }

  public ItemTypeEntity getItemtype() {
    return itemtype;
  }

  public void setItemtype(ItemTypeEntity itemtype) {
    this.itemtype = itemtype;
  }

  public ItemTypeEntity getItemtypeLeverage() {
    return itemtypeLeverage;
  }

  public void setItemtypeLeverage(ItemTypeEntity itemtypeLeverage) {
    this.itemtypeLeverage = itemtypeLeverage;
  }

  public ItemPlanningGroupEntity getItemplanninggroup() {
    return itemplanninggroup;
  }

  public void setItemplanninggroup(ItemPlanningGroupEntity itemplanninggroup) {
    this.itemplanninggroup = itemplanninggroup;
  }

  public ItemInventoryGroupEntity getIteminventorygroup() {
    return iteminventorygroup;
  }

  public void setIteminventorygroup(ItemInventoryGroupEntity iteminventorygroup) {
    this.iteminventorygroup = iteminventorygroup;
  }

  public UnitMeasureEntity getUnitmeasure() {
    return unitmeasure;
  }

  public void setUnitmeasure(UnitMeasureEntity unitmeasure) {
    this.unitmeasure = unitmeasure;
  }

  public ItemModelEntity getModel() {
    return model;
  }

  public void setModel(ItemModelEntity model) {
    this.model = model;
  }

  public ItemEntity getItem() {
    return item;
  }

  public void setItem(ItemEntity item) {
    this.item = item;
  }

  public UnitMeasureEntity getUnitmeasureService() {
    return unitmeasureService;
  }

  public void setUnitmeasureService(UnitMeasureEntity unitmeasureService) {
    this.unitmeasureService = unitmeasureService;
  }

}
