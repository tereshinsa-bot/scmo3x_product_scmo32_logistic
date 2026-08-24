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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceItem;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "jm_jobcomponentlogistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "jobcomponent_id"))
public class JobComponentLogisticEntity extends EntityBase {

  /**
   * Тип записи расширения JobComponent<br>
   * <b>ВНИМАНИЕ:</b> если добавляется новый тип, то надо внести изменения в JobComponentLogisticEntity::doPrePersist !!!
   */
  public enum EXTENSION_TYPE {
    LEVERAGE,
    /** Услуга плеча логистической заявки */
    SERVICE
  }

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

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_shipper_phone",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> shipperPhones;

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_shipper_email",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> shipperEmails;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receivercontact_id")
  private ContractorContactEntity receiverContact;

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_receiver_phone",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> receiverPhones;

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_receiver_email",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> receiverEmails;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "contractorcontact_id")
  private ContractorContactEntity contractorContact;

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_contractor_phone",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> contractorPhones;

  @ManyToMany()
  @JoinTable(name = "jm_jobcomponentlogistic_contractor_email",
    joinColumns = @JoinColumn(name = "jobcomponentlogistic_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> contractorEmails;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transportation_type_id")
  private TransportationTypeEntity transportationType;

  @Column(name = "calculation_rule")
  @Enumerated(EnumType.STRING)
  private ServiceItem.CALCULATION_RULE calculationRule; //Правило расчета

  @ManyToOne(fetch = FetchType.LAZY)
  private CurrencyEntity currency;  //Валюта

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal amount; //Тариф

  @ManyToOne(fetch = FetchType.LAZY)
  private TaxEntity tax; //Налог

  @Column(name="extension_type")
  @Enumerated(EnumType.STRING)
  private EXTENSION_TYPE extensionType; //Тип расширения

  @Column(name="date_approval_start")
  private LocalDateTime dateApprovalStart;  //Дата начала согласования

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="stock_node_id")
  private StockNodeEntity stockNode; //Склад

  @Column(name="document_receipt")
  private String documentReceipt;  //Акт приема, №

  @Column(name="date_document_receipt")
  private LocalDateTime dateDocumentReceipt;  //Дата Акта приема

  @Column(name="document_issue")
  private String documentIssue;  //Акт выдачи, №

  @Column(name="date_document_issue")
  private LocalDateTime dateDocumentIssue;  //Дата Акта выдачи

  @Column(name = "receipt_documents")
  @ColumnDefault("false")
  private Boolean receiptDocuments = false; //Документы на хранение

  @Column(name = "issue_documents")
  @ColumnDefault("false")
  private Boolean issueDocuments = false;  //Документы на выдачу

  @Column(length = 4000)
  private String description; // Описание

  @ManyToOne(fetch=FetchType.LAZY)
  @JoinColumn(name="id", insertable=false, updatable=false)
  private JobComponentLogisticViewEntity jcLogView;

  @OneToMany(mappedBy= "jobComponentLogistic")
  private Set<LeverageDocumentLineEntity> documentLines; //список строк ДИ, в которые входи плечо


  @Transient
  public Set<LeverageDocumentEntity> getDocuments() {
    if (this.getDocumentLines() == null || this.getDocumentLines().isEmpty()) {
      return new HashSet<>();
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .collect(Collectors.toSet());
  }

  /** Первый по дате создания документ исполнения */
  @Transient
  public LeverageDocumentEntity getFirstDocument() {
    if (this.getDocumentLines() == null || this.getDocumentLines().isEmpty()) {
      return null;
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .min(Comparator.comparingLong(EntityBase::getId)).orElse(null);
  }

  /** Последний по дате создания документ исполнения */
  @Transient
  public LeverageDocumentEntity getLastDocument() {
    if (this.getDocumentLines() == null || this.getDocumentLines().isEmpty()) {
      return null;
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .max(Comparator.comparingLong(EntityBase::getId)).orElse(null);
  }

  /** Документ исполнения поступления на СВХ (первый) */
  @Transient
  public LeverageDocumentEntity getStoringDocument() {
    if (this.getDocumentLines() == null || this.getDocumentLines().isEmpty()) {
      return null;
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .filter(doc -> LeverageDocument.DOCUMENT_TYPE.ST.equals(doc.getDocumentType()))
      .min(Comparator.comparingLong(EntityBase::getId)).orElse(null);
  }

  /** Документ исполнения отгрузки с СВХ (последний) */
  @Transient
  public LeverageDocumentEntity getShipmentDocument() {
    if (this.getDocumentLines() == null || this.getDocumentLines().isEmpty()) {
      return null;
    }
    return this.getDocumentLines().stream()
      .map(LeverageDocumentLineEntity::getDocument).filter(Objects::nonNull)
      .filter(doc -> LeverageDocument.DOCUMENT_TYPE.SH.equals(doc.getDocumentType()))
      .max(Comparator.comparingLong(EntityBase::getId)).orElse(null);
  }

  @Transient
  public LogisticsOrderEntity getLogisticsOrder() {
    if (this.getJcLogView() == null) {
      return null;
    }
    return this.getJcLogView().getLogisticsorder();
  }

  @Transient
  public Integer getBomLevel() {
    if (this.getJobcomponent() == null) {
      return null;
    }
    return this.getJobcomponent().getBomLevel();
  }

  @Transient
  public JobStepEntity getFirstJobstep() {
    if (this.getJcLogView() == null) {
      return null;
    }
    return this.getJcLogView().getFirstJobstep();
  }

  @Transient
  public StatusEntity getStatus() {
    if (this.getJcLogView() == null) {
      return null;
    }
    return this.getJcLogView().getStatus();
  }

  @Transient
  public ItemLogisticEntity getItemLogistic() {
    if (this.getJobcomponent() == null) {
      return null;
    }
    return this.getJcLogView().getItemLogistic();
  }

  @Transient
  public JobComponentLogisticEntity getNextJobComponentLogistic() {
    if (this.getJcLogView() == null) {
      return null;
    }
    return this.getJcLogView().getNextJobComponentLogistic();
  }

  @Transient
  public JobComponentLogisticEntity getPrevJobComponentLogistic() {
    if (this.getJcLogView() == null) {
      return null;
    }
    return this.getJcLogView().getPrevJobComponentLogistic();
  }

  @Transient
  public ServiceType.LEVERAGE_TYPE getLeverageType() {
    if (this.getItemLogistic() == null || this.getItemLogistic().getServiceType() == null) {
        return null;
    }
    return this.getItemLogistic().getServiceType().getLeverageType();
  }

  @Transient
  public ContractorEntity getShipper() {
    if (this.getItemLogistic() == null) {
        return null;
    }
    return this.getItemLogistic().getShipper();
  }

  @Transient
  public ContractorAddressEntity getShipperAddress() {
    if (this.getItemLogistic() == null) {
        return null;
    }
    return this.getItemLogistic().getShipperAddress();
  }

  @Transient
  public ContractorEntity getReceiver() {
    if (this.getItemLogistic() == null) {
        return null;
    }
    return this.getItemLogistic().getReceiver();
  }

  @Transient
  public ContractorAddressEntity getReceiverAddress() {
    if (this.getItemLogistic() == null) {
        return null;
    }
    return this.getItemLogistic().getReceiverAddress();
  }


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    if (getExtensionType() == null) {
      EXTENSION_TYPE extType = getCalculationRule() != null ? EXTENSION_TYPE.SERVICE : EXTENSION_TYPE.LEVERAGE;
      setExtensionType(extType);
    }
  }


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

  public Set<ContractorContactPhoneEntity> getShipperPhones() {
    return shipperPhones;
  }

  public void setShipperPhones(Set<ContractorContactPhoneEntity> shipperPhones) {
    this.shipperPhones = shipperPhones;
  }

  public Set<ContractorContactEmailEntity> getShipperEmails() {
    return shipperEmails;
  }

  public void setShipperEmails(Set<ContractorContactEmailEntity> shipperEmails) {
    this.shipperEmails = shipperEmails;
  }

  public ContractorContactEntity getReceiverContact() {
    return receiverContact;
  }

  public void setReceiverContact(ContractorContactEntity receiverContact) {
    this.receiverContact = receiverContact;
  }

  public Set<ContractorContactPhoneEntity> getReceiverPhones() {
    return receiverPhones;
  }

  public void setReceiverPhones(Set<ContractorContactPhoneEntity> receiverPhones) {
    this.receiverPhones = receiverPhones;
  }

  public Set<ContractorContactEmailEntity> getReceiverEmails() {
    return receiverEmails;
  }

  public void setReceiverEmails(Set<ContractorContactEmailEntity> receiverEmails) {
    this.receiverEmails = receiverEmails;
  }

  public ContractorContactEntity getContractorContact() {
    return contractorContact;
  }

  public void setContractorContact(ContractorContactEntity contractorContact) {
    this.contractorContact = contractorContact;
  }

  public Set<ContractorContactPhoneEntity> getContractorPhones() {
    return contractorPhones;
  }

  public void setContractorPhones(Set<ContractorContactPhoneEntity> contractorPhones) {
    this.contractorPhones = contractorPhones;
  }

  public Set<ContractorContactEmailEntity> getContractorEmails() {
    return contractorEmails;
  }

  public void setContractorEmails(Set<ContractorContactEmailEntity> contractorEmails) {
    this.contractorEmails = contractorEmails;
  }

  public TransportationTypeEntity getTransportationType() {
    return transportationType;
  }

  public void setTransportationType(TransportationTypeEntity transportationType) {
    this.transportationType = transportationType;
  }

  public ServiceItem.CALCULATION_RULE getCalculationRule() {
    return calculationRule;
  }

  public void setCalculationRule(ServiceItem.CALCULATION_RULE calculationRule) {
    this.calculationRule = calculationRule;
  }

  public CurrencyEntity getCurrency() {
    return currency;
  }

  public void setCurrency(CurrencyEntity currency) {
    this.currency = currency;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public TaxEntity getTax() {
    return tax;
  }

  public void setTax(TaxEntity tax) {
    this.tax = tax;
  }

  public EXTENSION_TYPE getExtensionType() {
    return extensionType;
  }

  public void setExtensionType(EXTENSION_TYPE extensionType) {
    this.extensionType = extensionType;
  }

  public LocalDateTime getDateApprovalStart() {
    return dateApprovalStart;
  }

  public void setDateApprovalStart(LocalDateTime dateApprovalStart) {
    this.dateApprovalStart = dateApprovalStart;
  }

  public StockNodeEntity getStockNode() {
    return stockNode;
  }

  public void setStockNode(StockNodeEntity stockNode) {
    this.stockNode = stockNode;
  }

  public String getDocumentReceipt() {
    return documentReceipt;
  }

  public void setDocumentReceipt(String documentReceipt) {
    this.documentReceipt = documentReceipt;
  }

  public LocalDateTime getDateDocumentReceipt() {
    return dateDocumentReceipt;
  }

  public void setDateDocumentReceipt(LocalDateTime dateDocumentReceipt) {
    this.dateDocumentReceipt = dateDocumentReceipt;
  }

  public String getDocumentIssue() {
    return documentIssue;
  }

  public void setDocumentIssue(String documentIssue) {
    this.documentIssue = documentIssue;
  }

  public LocalDateTime getDateDocumentIssue() {
    return dateDocumentIssue;
  }

  public void setDateDocumentIssue(LocalDateTime dateDocumentIssue) {
    this.dateDocumentIssue = dateDocumentIssue;
  }

  public Boolean getReceiptDocuments() {
    return receiptDocuments;
  }

  public void setReceiptDocuments(Boolean receiptDocuments) {
    this.receiptDocuments = receiptDocuments;
  }

  public Boolean getIssueDocuments() {
    return issueDocuments;
  }

  public void setIssueDocuments(Boolean issueDocuments) {
    this.issueDocuments = issueDocuments;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public JobComponentLogisticViewEntity getJcLogView() {
    return jcLogView;
  }

  public void setJcLogView(JobComponentLogisticViewEntity jcLogView) {
    this.jcLogView = jcLogView;
  }

  public Set<LeverageDocumentLineEntity> getDocumentLines() {
    return documentLines;
  }

  public void setDocumentLines(Set<LeverageDocumentLineEntity> documentLines) {
    this.documentLines = documentLines;
  }

}
