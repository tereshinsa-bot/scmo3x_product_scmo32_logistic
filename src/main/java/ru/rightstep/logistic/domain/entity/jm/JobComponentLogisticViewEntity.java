package ru.rightstep.logistic.domain.entity.jm;

import org.hibernate.annotations.Subselect;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;

import javax.persistence.*;

@Entity
@Subselect("select * from logistic_jobcomponent_view")
public class JobComponentLogisticViewEntity {

  @Id
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  private JobComponentEntity jobcomponent;

  @ManyToOne(fetch = FetchType.LAZY)
  private PrimaryDemandEntity primarydemand;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ext_item_id")
  private ItemLogisticEntity itemLogistic;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "jc_ext_id")
  private JobComponentLogisticEntity jobComponentLogistic;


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

  public PrimaryDemandEntity getPrimarydemand() {
    return primarydemand;
  }

  public void setPrimarydemand(PrimaryDemandEntity primarydemand) {
    this.primarydemand = primarydemand;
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
}
