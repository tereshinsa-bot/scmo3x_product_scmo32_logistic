package ru.rightstep.logistic.domain.entity.jm;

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
import ru.rightstep.core.annotations.SetNullOnTargetDelete;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationTypeEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorContactEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import javax.persistence.*;

@Entity
@Table(name = "jm_jobcomponentlogistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "jobcomponent_id"))
public class JobComponentLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private JobComponentEntity jobcomponent;  //Компонент

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity contract;

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity foreman;

  @Column(name = "contractor_notification")
  @ColumnDefault("false")
  private Boolean contractorNotification = false;

  @Column(name = "documents_received")
  @ColumnDefault("false")
  private Boolean documentsReceived = false;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shippercontact_id")
  private ContractorContactEntity shipperContact;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receivercontact_id")
  private ContractorContactEntity receiverContact;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "contractorcontact_id")
  private ContractorContactEntity contractorContact;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transportation_type_id")
  private TransportationTypeEntity transportationType;

  @ManyToOne(fetch = FetchType.LAZY)
  @SetNullOnTargetDelete
  private TransportationDocumentEntity document;


  public JobComponentEntity getJobcomponent() {
    return jobcomponent;
  }

  public void setJobcomponent(JobComponentEntity jobcomponent) {
    this.jobcomponent = jobcomponent;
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

  public Boolean getContractorNotification() {
    return contractorNotification;
  }

  public void setContractorNotification(Boolean contractorNotification) {
    this.contractorNotification = contractorNotification;
  }

  public Boolean getDocumentsReceived() {
    return documentsReceived;
  }

  public void setDocumentsReceived(Boolean documentsReceived) {
    this.documentsReceived = documentsReceived;
  }

  public ContractorContactEntity getShipperContact() {
    return shipperContact;
  }

  public void setShipperContact(ContractorContactEntity shipperContact) {
    this.shipperContact = shipperContact;
  }

  public ContractorContactEntity getReceiverContact() {
    return receiverContact;
  }

  public void setReceiverContact(ContractorContactEntity receiverContact) {
    this.receiverContact = receiverContact;
  }

  public ContractorContactEntity getContractorContact() {
    return contractorContact;
  }

  public void setContractorContact(ContractorContactEntity contractorContact) {
    this.contractorContact = contractorContact;
  }

  public TransportationTypeEntity getTransportationType() {
    return transportationType;
  }

  public void setTransportationType(TransportationTypeEntity transportationType) {
    this.transportationType = transportationType;
  }

  public TransportationDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(TransportationDocumentEntity document) {
    this.document = document;
  }

}
