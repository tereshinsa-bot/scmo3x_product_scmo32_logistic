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

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;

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

  @Column(name = "max_cost", length = 22, precision = 20, scale = 8)
  @ColumnDefault("0")
  private BigDecimal maxCost = BigDecimal.ZERO; //Макс. стоимость груза

  @Column(name = "max_length", length = 22, precision = 20, scale = 8)
  @ColumnDefault("0")
  private BigDecimal maxLength = BigDecimal.ZERO; //Макс. длина груза

  @Column(name = "max_width", length = 22, precision = 20, scale = 8)
  @ColumnDefault("0")
  private BigDecimal maxWidth = BigDecimal.ZERO; //Макс. ширина груза

  @Column(name = "max_height", length = 22, precision = 20, scale = 8)
  @ColumnDefault("0")
  private BigDecimal maxHeight = BigDecimal.ZERO; //Макс. высота груза

  @Column(name = "max_weight", length = 22, precision = 20, scale = 8)
  @ColumnDefault("0")
  private BigDecimal maxWeight = BigDecimal.ZERO; //Макс. вес груза

  @Column(name = "note_default", length = DESCRIPTION_LENGTH)
  private String noteDefault;

  @Column(name = "service_name", length = DESCRIPTION_LENGTH)
  private String serviceName;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logistics_service_id")
  private ServiceEntity logisticsService; //Услуга для Акта


  public String getServiceName() {
    return serviceName;
  }

  public void setServiceName(String serviceName) {
    this.serviceName = serviceName;
  }

  public String getNoteDefault() {
    return noteDefault;
  }

  public void setNoteDefault(String noteDefault) {
    this.noteDefault = noteDefault;
  }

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

  public BigDecimal getMaxCost() {
    return maxCost;
  }

  public void setMaxCost(BigDecimal maxCost) {
    this.maxCost = maxCost;
  }

  public BigDecimal getMaxLength() {
    return maxLength;
  }

  public void setMaxLength(BigDecimal maxLength) {
    this.maxLength = maxLength;
  }

  public BigDecimal getMaxWidth() {
    return maxWidth;
  }

  public void setMaxWidth(BigDecimal maxWidth) {
    this.maxWidth = maxWidth;
  }

  public BigDecimal getMaxHeight() {
    return maxHeight;
  }

  public void setMaxHeight(BigDecimal maxHeight) {
    this.maxHeight = maxHeight;
  }

  public BigDecimal getMaxWeight() {
    return maxWeight;
  }

  public void setMaxWeight(BigDecimal maxWeight) {
    this.maxWeight = maxWeight;
  }

  public ServiceEntity getLogisticsService() {
    return logisticsService;
  }

  public void setLogisticsService(ServiceEntity logisticsService) {
    this.logisticsService = logisticsService;
  }

}
