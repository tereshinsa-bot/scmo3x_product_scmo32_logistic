package ru.rightstep.logistic.domain.entity.jm;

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
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Immutable
@Subselect("select * from transportation_log_view")
public class TransportationLogViewEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "primarydemand_id")
  private LogisticsOrderEntity logisticsorder; //Логистическая заявка

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "itemlogistic_id")
  private ItemLogisticEntity itemLogistic;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "jobcomponentlogistic_id")
  private JobComponentLogisticEntity jobComponentLogistic;

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="parent_jobcomponent_id")
  private JobComponentEntity parentJobComponent;  //Входит в компонент

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "first_jobstep_id")
  private JobStepEntity firstJobstep; //Первый заход плеча

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "next_jobcomponentlogistic_id")
  private JobComponentLogisticEntity nextJobComponentLogistic; //следующее плечо

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "prev_jobcomponentlogistic_id")
  private JobComponentLogisticEntity prevJobComponentLogistic; //предыдущее плечо

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "next_status_id")
  private StatusEntity nextStatus; //Статус следующего плеча

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "prev_status_id")
  private StatusEntity prevStatus; //"Худший" статус предыдущего плеча

  @Column(name = "prev_status_rank")
  private Integer prevStatusRank; //Ранг "худшего" статуса предыдущего плеча (чем больше, тем хуже)

  @Column(name = "qty_packages")
  private Integer qtyPackages; //Суммарное кол-во по всем тарным местам заявки

  @Column(name = "gross_weight", length = 22, precision = 20, scale = 8)
  private BigDecimal grossWeight; //Суммарный вес БРУТТО (кг) по заявке

  @Column(name = "paid_weight", length = 22, precision = 20, scale = 8)
  private BigDecimal paidWeight; //Суммарный платный вес по заявке

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal volume; //Суммарный объем тарных мест по заявке

  @Column(name="volume_m3", length = 22, precision = 20, scale = 8)
  private BigDecimal volumeM3; //Суммарный объем тарных мест по заявке (м3)

  @Column(name = "show_in_transportation_log")
  private Boolean showInTransportationLog; //Показывать в Журнале транспортировок

  @Column(name="date_start")
  private LocalDateTime dateStart;  //ПД начала плеча

  @Column(name="date_calc_start")
  private LocalDateTime dateCalcStart;  //РД начала плеча

  @Column(name="date_due")
  private LocalDateTime dateDue; //ПД завершения плеча

  @Column(name="date_calc_end")
  private LocalDateTime dateCalcEnd; //РД завершения плеча

  @Column(name="bom_level")
  private Integer bomLevel; //Уровень вложенности

  @Column(name = "is_first_leverage")
  private Boolean isFirstLeverage; //Первое плечо в заявке

  @Column(name = "is_final_leverage")
  private Boolean isFinalLeverage; //Финальное плечо - последнее, не остановленное дроблением, плечо в заявке

  @Transient
  public LeverageDocumentEntity getDocument() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getLastDocument();
  }

  @Transient
  public Set<LeverageDocumentLineEntity> getDocumentLines() {
    if (this.getJobComponentLogistic() == null || this.getJobComponentLogistic().getDocumentLines() == null) {
      return new HashSet<>();
    }
    return this.getJobComponentLogistic().getDocumentLines();
  }

  @Transient
  public Set<LeverageDocumentEntity> getDocuments() {
    return this.getDocumentLines().parallelStream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .collect(Collectors.toSet());
  }

  /** Первый по дате создания документ исполнения */
  @Transient
  public LeverageDocumentEntity getFirstDocument() {
    if (this.getJobComponentLogistic() == null ) {
      return null;
    }
    return this.getJobComponentLogistic().getFirstDocument();
  }

  /** Последний по дате создания документ исполнения */
  @Transient
  public LeverageDocumentEntity getLastDocument() {
    if (this.getJobComponentLogistic() == null ) {
      return null;
    }
    return this.getJobComponentLogistic().getLastDocument();
  }

  /** Документ исполнения поступления на СВХ (первый) */
  @Transient
  public LeverageDocumentEntity getStoringDocument() {
    if (this.getJobComponentLogistic() == null ) {
      return null;
    }
    return this.getJobComponentLogistic().getStoringDocument();
  }

  /** Документ исполнения отгрузки с СВХ (последний) */
  @Transient
  public LeverageDocumentEntity getShipmentDocument() {
    if (this.getJobComponentLogistic() == null ) {
      return null;
    }
    return this.getJobComponentLogistic().getShipmentDocument();
  }


  public LogisticsOrderEntity getLogisticsorder() {
    return logisticsorder;
  }

  public void setLogisticsorder(LogisticsOrderEntity logisticsorder) {
    this.logisticsorder = logisticsorder;
  }

  public ItemLogisticEntity getItemLogistic() {
    return itemLogistic;
  }

  public void setItemLogistic(ItemLogisticEntity itemLogistic) {
    this.itemLogistic = itemLogistic;
  }

  public JobComponentLogisticEntity getJobComponentLogistic() {
    return jobComponentLogistic;
  }

  public void setJobComponentLogistic(JobComponentLogisticEntity jobComponentLogistic) {
    this.jobComponentLogistic = jobComponentLogistic;
  }

  public JobComponentEntity getParentJobComponent() {
    return parentJobComponent;
  }

  public void setParentJobComponent(JobComponentEntity parentJobComponent) {
    this.parentJobComponent = parentJobComponent;
  }

  public JobStepEntity getFirstJobstep() {
    return firstJobstep;
  }

  public void setFirstJobstep(JobStepEntity firstJobstep) {
    this.firstJobstep = firstJobstep;
  }

  public JobComponentLogisticEntity getNextJobComponentLogistic() {
    return nextJobComponentLogistic;
  }

  public void setNextJobComponentLogistic(JobComponentLogisticEntity nextJobComponentLogistic) {
    this.nextJobComponentLogistic = nextJobComponentLogistic;
  }

  public JobComponentLogisticEntity getPrevJobComponentLogistic() {
    return prevJobComponentLogistic;
  }

  public void setPrevJobComponentLogistic(JobComponentLogisticEntity prevJobComponentLogistic) {
    this.prevJobComponentLogistic = prevJobComponentLogistic;
  }

  public StatusEntity getNextStatus() {
    return nextStatus;
  }

  public void setNextStatus(StatusEntity nextStatus) {
    this.nextStatus = nextStatus;
  }

  public StatusEntity getPrevStatus() {
    return prevStatus;
  }

  public void setPrevStatus(StatusEntity prevStatus) {
    this.prevStatus = prevStatus;
  }

  public Integer getPrevStatusRank() {
    return prevStatusRank;
  }

  public void setPrevStatusRank(Integer prevStatusRank) {
    this.prevStatusRank = prevStatusRank;
  }

  public Integer getQtyPackages() {
    return qtyPackages;
  }

  public void setQtyPackages(Integer qtyPackages) {
    this.qtyPackages = qtyPackages;
  }

  public BigDecimal getGrossWeight() {
    return grossWeight;
  }

  public void setGrossWeight(BigDecimal grossWeight) {
    this.grossWeight = grossWeight;
  }

  public BigDecimal getPaidWeight() {
    return paidWeight;
  }

  public void setPaidWeight(BigDecimal paidWeight) {
    this.paidWeight = paidWeight;
  }

  public BigDecimal getVolume() {
    return volume;
  }

  public void setVolume(BigDecimal volume) {
    this.volume = volume;
  }

  public BigDecimal getVolumeM3() {
    return volumeM3;
  }

  public void setVolumeM3(BigDecimal volumeM3) {
    this.volumeM3 = volumeM3;
  }

  public Boolean getShowInTransportationLog() {
    return showInTransportationLog;
  }

  public void setShowInTransportationLog(Boolean showInTransportationLog) {
    this.showInTransportationLog = showInTransportationLog;
  }

  public LocalDateTime getDateStart() {
    return dateStart;
  }

  public void setDateStart(LocalDateTime dateStart) {
    this.dateStart = dateStart;
  }

  public LocalDateTime getDateCalcStart() {
    return dateCalcStart;
  }

  public void setDateCalcStart(LocalDateTime dateCalcStart) {
    this.dateCalcStart = dateCalcStart;
  }

  public LocalDateTime getDateDue() {
    return dateDue;
  }

  public void setDateDue(LocalDateTime dateDue) {
    this.dateDue = dateDue;
  }

  public LocalDateTime getDateCalcEnd() {
    return dateCalcEnd;
  }

  public void setDateCalcEnd(LocalDateTime dateCalcEnd) {
    this.dateCalcEnd = dateCalcEnd;
  }

  public Integer getBomLevel() {
    return bomLevel;
  }

  public void setBomLevel(Integer bomLevel) {
    this.bomLevel = bomLevel;
  }

  public Boolean getIsFirstLeverage() {
    return isFirstLeverage;
  }

  public void setIsFirstLeverage(Boolean isFirstLeverage) {
    this.isFirstLeverage = isFirstLeverage;
  }

  public Boolean getIsFinalLeverage() {
    return isFinalLeverage;
  }

  public void setIsFinalLeverage(Boolean isFinalLeverage) {
    this.isFinalLeverage = isFinalLeverage;
  }

}
