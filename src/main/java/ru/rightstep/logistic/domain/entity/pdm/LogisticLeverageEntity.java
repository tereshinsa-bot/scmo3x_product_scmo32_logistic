package ru.rightstep.logistic.domain.entity.pdm;

import org.hibernate.annotations.Immutable;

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

import org.hibernate.annotations.Subselect;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;
import ru.rightstep.scmo.domain.entity.pdm.ComponentEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.domain.entity.pdm.StepEntity;

import jakarta.persistence.*;

@Entity
@Immutable
@Subselect("select * from logistic_leverage_view")
public class LogisticLeverageEntity extends EntityBase {

  private Integer number; //№ п/п

  @Column(name="bom_level")
  private Integer bomLevel; //Уровень вложенности

  private Integer sn; //Заводской номер

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="top_item_id")
  private ItemEntity topItem; //ТМЦ верхнего уровня

  @ManyToOne(fetch= FetchType.LAZY)
  @JoinColumn(name="top_itemlogistic_id")
  private ItemLogisticEntity topItemLogistic; //Расширение ТМЦ верхнего уровня

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="top_route_id")
  private RouteEntity topRoute; //Маршрут ТМЦ верхнего уровня

  @OneToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="top_routerevision_id")
  private RouteRevisionEntity topRevision; //Ревизия маршрута ТМЦ верхнего уровня

  @ManyToOne(fetch=FetchType.LAZY)
  private ItemEntity item; //ТМЦ куда входит

  @ManyToOne(fetch= FetchType.LAZY)
  @JoinColumn(name="itemlogistic_id")
  private ItemLogisticEntity itemLogistic; //Расширение ТМЦ куда входит

  @ManyToOne(fetch=FetchType.LAZY)
  private RouteEntity route; //Маршрут родительской ТМЦ

  @OneToOne(fetch=FetchType.LAZY)
  private RouteRevisionEntity routerevision; //Ревизия маршрута родительской ТМЦ

  @ManyToOne(fetch=FetchType.LAZY)
  private StepEntity step; //Заход

  @ManyToOne(fetch=FetchType.LAZY)
  private ComponentEntity component; //Компонент

  @ManyToOne(fetch= FetchType.LAZY)
  @JoinColumn(name="component_item_id")
  private ItemEntity componentItem; //ТМЦ компонента

  @ManyToOne(fetch= FetchType.LAZY)
  @JoinColumn(name="component_itemlogistic_id")
  private ItemLogisticEntity componentItemLogistic; //Расширение ТМЦ компонента

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="component_route_id")
  private RouteEntity componentRoute; //Маршрут компонента

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="component_routerevision_id")
  private RouteRevisionEntity componentRevision; //Ревизия маршрута компонента

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="component_revisionlogistic_id")
  private RouteRevisionLogisticEntity componentRevisionLogistic; //Расширение ревизии маршрута компонента

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="component_step_id")
  private StepEntity componentStep; //Заход компонента


  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  public Integer getBomLevel() {
    return bomLevel;
  }

  public void setBomLevel(Integer bomLevel) {
    this.bomLevel = bomLevel;
  }

  public Integer getSn() {
    return sn;
  }

  public void setSn(Integer sn) {
    this.sn = sn;
  }

  public ItemEntity getTopItem() {
    return topItem;
  }

  public void setTopItem(ItemEntity topItem) {
    this.topItem = topItem;
  }

  public ItemLogisticEntity getTopItemLogistic() {
    return topItemLogistic;
  }

  public void setTopItemLogistic(ItemLogisticEntity topItemLogistic) {
    this.topItemLogistic = topItemLogistic;
  }

  public RouteEntity getTopRoute() {
    return topRoute;
  }

  public void setTopRoute(RouteEntity topRoute) {
    this.topRoute = topRoute;
  }

  public RouteRevisionEntity getTopRevision() {
    return topRevision;
  }

  public void setTopRevision(RouteRevisionEntity topRevision) {
    this.topRevision = topRevision;
  }

  public ItemEntity getItem() {
    return item;
  }

  public void setItem(ItemEntity item) {
    this.item = item;
  }

  public ItemLogisticEntity getItemLogistic() {
    return itemLogistic;
  }

  public void setItemLogistic(ItemLogisticEntity itemLogistic) {
    this.itemLogistic = itemLogistic;
  }

  public RouteEntity getRoute() {
    return route;
  }

  public void setRoute(RouteEntity route) {
    this.route = route;
  }

  public RouteRevisionEntity getRouterevision() {
    return routerevision;
  }

  public void setRouterevision(RouteRevisionEntity routerevision) {
    this.routerevision = routerevision;
  }

  public StepEntity getStep() {
    return step;
  }

  public void setStep(StepEntity step) {
    this.step = step;
  }

  public ComponentEntity getComponent() {
    return component;
  }

  public void setComponent(ComponentEntity component) {
    this.component = component;
  }

  public ItemEntity getComponentItem() {
    return componentItem;
  }

  public void setComponentItem(ItemEntity componentItem) {
    this.componentItem = componentItem;
  }

  public ItemLogisticEntity getComponentItemLogistic() {
    return componentItemLogistic;
  }

  public void setComponentItemLogistic(ItemLogisticEntity componentItemLogistic) {
    this.componentItemLogistic = componentItemLogistic;
  }

  public RouteEntity getComponentRoute() {
    return componentRoute;
  }

  public void setComponentRoute(RouteEntity componentRoute) {
    this.componentRoute = componentRoute;
  }

  public RouteRevisionEntity getComponentRevision() {
    return componentRevision;
  }

  public void setComponentRevision(RouteRevisionEntity componentRevision) {
    this.componentRevision = componentRevision;
  }

  public RouteRevisionLogisticEntity getComponentRevisionLogistic() {
    return componentRevisionLogistic;
  }

  public void setComponentRevisionLogistic(RouteRevisionLogisticEntity componentRevisionLogistic) {
    this.componentRevisionLogistic = componentRevisionLogistic;
  }

  public StepEntity getComponentStep() {
    return componentStep;
  }

  public void setComponentStep(StepEntity componentStep) {
    this.componentStep = componentStep;
  }

}
