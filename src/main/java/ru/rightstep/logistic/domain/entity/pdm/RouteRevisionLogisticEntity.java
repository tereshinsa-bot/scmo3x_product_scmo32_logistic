package ru.rightstep.logistic.domain.entity.pdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;

import javax.persistence.*;

@Entity
@Table(name="pdm_routerevisionlogistic",
        uniqueConstraints = @UniqueConstraint(columnNames = "revision_id"))
public class RouteRevisionLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private RouteRevisionEntity revision;

  private String str_code;
  @ManyToOne(fetch= FetchType.LAZY)
  private ContractorEntity shipper;

  @ManyToOne(fetch=FetchType.LAZY)
  private ContractorEntity receiver;

  @ManyToOne(fetch=FetchType.LAZY)
  private LogisticsOrderTypeEntity logisticOrderType;

  @ManyToOne(fetch=FetchType.LAZY)
  private ClassifierEntity logisticClassification;

  public String getStr_code() {
    return str_code;
  }

  public void setStr_code(String str_code) {
    this.str_code = str_code;
  }

  public ContractorEntity getShipper() {
    return shipper;
  }

  public void setShipper(ContractorEntity shipper) {
    this.shipper = shipper;
  }

  public ContractorEntity getReceiver() {
    return receiver;
  }

  public void setReceiver(ContractorEntity receiver) {
    this.receiver = receiver;
  }

  public LogisticsOrderTypeEntity getLogisticOrderType() {
    return logisticOrderType;
  }

  public void setLogisticOrderType(LogisticsOrderTypeEntity logisticOrderType) {
    this.logisticOrderType = logisticOrderType;
  }

  public RouteRevisionEntity getRevision() {
    return revision;
  }

  public void setRevision(RouteRevisionEntity revision) {
    this.revision = revision;
  }

  public ClassifierEntity getLogisticClassification() {
    return logisticClassification;
  }

  public void setLogisticClassification(ClassifierEntity logisticClassification) {
    this.logisticClassification = logisticClassification;
  }
}
