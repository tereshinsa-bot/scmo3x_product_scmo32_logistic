package ru.rightstep.logistic.domain.entity.jm;

import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Subselect;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Subselect("select * from logistic_jobcomponent_view")
public class JobComponentLogisticViewEntity {

  @Id
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  private JobComponentEntity jobcomponent;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "primarydemand_id")
  private LogisticsOrderEntity logisticsorder; //Логистическая заявка

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ext_item_id")
  private ItemLogisticEntity itemLogistic;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "jc_ext_id")
  private JobComponentLogisticEntity jobComponentLogistic;

  @Column(name="bom_level")
  private Integer bomLevel; //Уровень вложенности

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

  @Column(length = 22, precision = 20, scale = 8)
  @Formula("round(volume / 1000000000, 3)")
  private BigDecimal volumeM3; //Суммарный объем тарных мест по заявке (м3)


  @Transient
  public StatusEntity getStatus() {
    if (this.getFirstJobstep() == null) {
      return null;
    }
    return this.getFirstJobstep().getStatus();
  }

  @Transient
  public ServiceType.LEVERAGE_TYPE getLeverageType() {
    if (this.getItemLogistic() == null || this.getItemLogistic().getServiceType() == null) {
      return null;
    }
    return this.getItemLogistic().getServiceType().getLeverageType();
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
    if (this.getDocumentLines().isEmpty()) {
      return new HashSet<>();
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .collect(Collectors.toSet());
  }


  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public JobComponentEntity getJobcomponent() {
    return jobcomponent;
  }

  public void setJobcomponent(JobComponentEntity jobcomponent) {
    this.jobcomponent = jobcomponent;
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

  public Integer getBomLevel() {
    return bomLevel;
  }

  public void setBomLevel(Integer bomLevel) {
    this.bomLevel = bomLevel;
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

}
