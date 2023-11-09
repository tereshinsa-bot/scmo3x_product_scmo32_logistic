package ru.rightstep.logistic.domain.entity.pdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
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
  private ContractorEntity shipper;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_address_id")
  private ContractorAddressEntity shipperAddress;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_address_id")
  private ContractorAddressEntity receiverAddress;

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
  @JoinColumn(name = "servicetype_id")
  private ServiceTypeEntity serviceType; //Тип услуги


  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public ContractorEntity getShipper() {
    return shipper;
  }

  public void setShipper(ContractorEntity shipper) {
    this.shipper = shipper;
  }

  public ContractorAddressEntity getShipperAddress() {
    return shipperAddress;
  }

  public void setShipperAddress(ContractorAddressEntity shipperAddress) {
    this.shipperAddress = shipperAddress;
  }

  public ContractorEntity getReceiver() {
    return receiver;
  }

  public void setReceiver(ContractorEntity receiver) {
    this.receiver = receiver;
  }

  public ContractorAddressEntity getReceiverAddress() {
    return receiverAddress;
  }

  public void setReceiverAddress(ContractorAddressEntity receiverAddress) {
    this.receiverAddress = receiverAddress;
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

  public ServiceTypeEntity getServiceType() {
    return serviceType;
  }

  public void setServiceType(ServiceTypeEntity serviceType) {
    this.serviceType = serviceType;
  }

}
