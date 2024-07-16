package ru.rightstep.logistic.domain.entity.pdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationTypeEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;

import javax.persistence.*;

@Entity
@Table(name="pdm_routerevisionlogistic",
        uniqueConstraints = @UniqueConstraint(columnNames = "revision_id"))
public class RouteRevisionLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private RouteRevisionEntity revision;

  @Column(name = "str_code")
  private String code;

  @ManyToOne(fetch = FetchType.LAZY)
  private LogisticsOrderTypeEntity logisticOrderType;

  @ManyToOne(fetch = FetchType.LAZY)
  private ClassifierEntity logisticClassification;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity contract;

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity foreman;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transportation_type_id")
  private TransportationTypeEntity transportationType;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "stock_node_id")
  private StockNodeEntity stockNode; //Склад

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id", insertable = false, updatable = false)
  private RouteRevisionLeverageViewEntity viewLeverage;


  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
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

  public ContractorEntity getContractor() {
    return contractor;
  }

  public void setContractor(ContractorEntity contractor) {
    this.contractor = contractor;
  }

  public ContractEntity getContract() {
    return contract;
  }

  public void setContract(ContractEntity contract) {
    this.contract = contract;
  }

  public EmployeeEntity getForeman() {
    return foreman;
  }

  public void setForeman(EmployeeEntity foreman) {
    this.foreman = foreman;
  }

  public TransportationTypeEntity getTransportationType() {
    return transportationType;
  }

  public void setTransportationType(TransportationTypeEntity transportationType) {
    this.transportationType = transportationType;
  }

  public StockNodeEntity getStockNode() {
    return stockNode;
  }

  public void setStockNode(StockNodeEntity stockNode) {
    this.stockNode = stockNode;
  }

  public RouteRevisionLeverageViewEntity getViewLeverage() {
    return viewLeverage;
  }

  public void setViewLeverage(RouteRevisionLeverageViewEntity viewLeverage) {
    this.viewLeverage = viewLeverage;
  }

}
