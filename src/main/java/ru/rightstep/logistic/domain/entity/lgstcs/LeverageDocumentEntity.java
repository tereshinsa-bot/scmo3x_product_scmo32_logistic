package ru.rightstep.logistic.domain.entity.lgstcs;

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
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLineLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherLineEntity;
import ru.rightstep.scmo.interfaces.IHasStatus;
import ru.rightstep.scmo.interfaces.IWorkflowEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Документ исполнения */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "document_type")
@Table(name = "lgstcs_leverage_document",
  uniqueConstraints = @UniqueConstraint(name = "bk_lgstcs_leverage_document_code_idx", columnNames = {"str_code"})
)
public abstract class LeverageDocumentEntity extends EntityBase implements IWorkflowEntity, IHasStatus {

  @Column(name = "document_type", insertable = false, updatable = false)
  @Enumerated(EnumType.STRING)
  private LeverageDocument.DOCUMENT_TYPE documentType; //Тип ДИ

  @Column(name = "str_code")
  private String code; // Номер

  @ManyToOne(fetch = FetchType.LAZY)
  private WorkflowStepEntity workflowStep; //шаг рабочего процесса

  @ManyToOne(fetch = FetchType.LAZY)
  private StatusEntity status; //Статус

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper; //Грузоотправитель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_address_id")
  private ContractorAddressEntity shipperAddress; //Адрес места отправки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shippercontact_id")
  private ContractorContactEntity shipperContact; //Контактное лицо юридического лица-отправителя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_shipper_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> shipperPhones;

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_shipper_email",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> shipperEmails;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver; //Грузополучатель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_address_id")
  private ContractorAddressEntity receiverAddress; //Адрес места доставки груза

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receivercontact_id")
  private ContractorContactEntity receiverContact; //Контактное лицо юридического лица-получателя груза

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_receiver_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> receiverPhones;

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_receiver_email",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> receiverEmails;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor;

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity contract;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "contractorcontact_id")
  private ContractorContactEntity contractorContact;

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_contractor_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> contractorPhones;

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_contractor_email",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> contractorEmails;

  @Column(name = "contractor_notification")
  @ColumnDefault("false")
  private Boolean contractorNotification = false;

  @Column(name="contractor_notification_date")
  private LocalDateTime contractorNotificationDate;

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity foreman;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transportation_type_id")
  private TransportationTypeEntity transportationType;

  @Column(name = "documents_received")
  @ColumnDefault("false")
  private Boolean documentsReceived = false;

  @OneToMany(mappedBy = "document")
  private Set<LeverageDocumentLineEntity> lines; //Строки

  @Column(name = "own_transport")
  @ColumnDefault("false")
  private Boolean ownTransport = false; //Собственный транспорт

//  @Column(name="driver_fullname", length = DESCRIPTION_LENGTH)
//  private String driverFullName; //ФИО водителя
  /** ФИО водителя */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "drivercontact_id")
  private ContractorContactEntity driverContact;

  @Column(name="driver_passport_series")
  private String driverPassportSeries; //Серия паспорта водителя

  @Column(name="driver_passport_number")
  private String driverPassportNumber; //Номер паспорта водителя

  @Column(name="driver_passport_data", length = 4000)
  private String driverPassportData; //Данные паспорта водителя

  @Deprecated
  @Column(name="driver_phone")
  private String driverPhone; //Телефон водителя

  @ManyToMany()
  @JoinTable(name = "lgstcs_leverage_document_driver_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> driverPhones; //Телефон водителя

  @Column(name="vehicle_make", length = 4000)
  private String vehicleMake; //Марка а/м

//  @Column(name="vehicle_no")
//  private String vehicleNo; //№ а/м

  /** № а/м */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transportfleet_id")
  private TransportFleetEntity transportfleet;

//  @Column(name="foreman_signatory")
//  private String foremanSignatory; //Подписант (Исполнитель)

  /** Подписант (Исполнитель) */
  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorContactEntity foremansignatory;

//  @Column(name="foreman_mandate")
//  private String foremanMandate; //Доверенность (Исполнитель)

  /** Доверенность (Исполнитель) */
  @ManyToOne(fetch = FetchType.LAZY)
  private PowerOfAttorneyEntity foremanmandate;

//  @Column(name="contractor_signatory")
//  private String contractorSignatory; //Подписант (Транспортировка)

  /** Подписант (Транспортировка) */
  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorContactEntity contractorsignatory;

//  @Column(name="contractor_mandate")
//  private String contractorMandate; //Доверенность (Транспортировка)

  /** Доверенность (Транспортировка) */
  @ManyToOne(fetch = FetchType.LAZY)
  private PowerOfAttorneyEntity contractormandate;

  @Column(name="date_actual_start")
  private LocalDateTime dateActualStart; //ФД отгрузки

  @Column(name="date_actual_end")
  private LocalDateTime dateActualEnd; //ФД доставки

  @Column(name="is_closed")
  @ColumnDefault("false")
  private Boolean isClosed = false; //Закрыто

  /** Номер поручения экспедитора */
  @Column(name="contractor_order_number")
  private String contractorOrderNumber;

  /** Номер ТН */
  @Column
  private String waybill;

  /** Дата ТН */
  @Column(name="date_waybill")
  private LocalDateTime dateWaybill;

  @OneToMany(mappedBy = "document")
  @OrderBy("document, number")
  private List<LeverageDocumentPackageEntity> leverageDocumentPackages;

  /** Услуги документа исполнения */
  @OneToMany(mappedBy = "document")
  private List<LeverageDocumentServiceEntity> leverageDocumentServices;

  /** График авансовых платежей создан */
  @Column(name = "created_prepayment")
  @ColumnDefault("false")
  private Boolean createdPrepayment = false;

  /** График постоплат создан */
  @Column(name = "created_postpayment")
  @ColumnDefault("false")
  private Boolean createdPostpayment = false;

  /** Журнал платежей */
  @OneToMany(mappedBy = "document")
  private List<PaymentScheduleLogisticEntity> listPaymentScheduleLogistic;

  /** Собственное исполнение */
  @Column(name = "in_house_execution")
  @ColumnDefault("false")
  private Boolean inHouseExecution = false;

  /** Отчет о проделанной работе */
  @Column(name="report_work_done", length = 4000)
  private String reportWorkDone;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_document_id")
  private LeverageDocumentEntity parentDocument;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "stock_node_id")
  private StockNodeEntity stockNode; //Склад

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipping_stock_node_id")
  private StockNodeEntity shippingStockNode; //Склад отгрузки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "storing_stock_node_id")
  private StockNodeEntity storingStockNode; //Склад поставки

  @Column(name="document_receipt")
  private String documentReceipt; //Акт приема, №

  @Column(name="date_document_receipt")
  private LocalDateTime dateDocumentReceipt; //Дата Акта приема

  @Column(name="document_issue")
  private String documentIssue; //Акт выдачи, №

  @Column(name="date_document_issue")
  private LocalDateTime dateDocumentIssue; //Дата Акта выдачи

  @Column(name = "receipt_documents")
  @ColumnDefault("false")
  private Boolean receiptDocuments = false; //Документы на хранение

  @Column(name = "issue_documents")
  @ColumnDefault("false")
  private Boolean issueDocuments = false; //Документы на выдачу

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id", insertable = false, updatable = false)
  private LeverageDocumentViewEntity view;

  @OneToMany(mappedBy = "parentDocument")
  private Set<LeverageDocumentEntity> childDocuments;

  @ManyToOne(fetch = FetchType.LAZY)
  private BundleEntity bundle; //Номер пакета

  @Column(name="bundle_sequence")
  private Integer bundleSequence; //Номер ДИ в пакете

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipping_area_id")
  private AreaEntity shippingArea; //Зона отгрузки [inh ContractorAddress.area_id]

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "delivery_area_id")
  private AreaEntity deliveryArea; //Зона доставки [inh ContractorAddress.area_id]

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "departure_area_id")
  private AreaEntity departureArea; //Зона вылета

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "arrival_area_id")
  private AreaEntity arrivalArea; //Зона прилета

  private String seal;

  @ColumnDefault("false")
  private Boolean priceconfirmed = false; //Ставка Согласована

  @OneToMany(mappedBy = "document")
  private Set<VoucherLineLogisticEntity> voucherLineLogisticSet = new HashSet<>(); //Строки Акта


  @Transient
  public LocalDateTime getDateStart() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return null;
    }
    return this.getLeverages().parallelStream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getDateStart).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public LocalDateTime getDateCalcStart() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return null;
    }
    return this.getLeverages().parallelStream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getDateStart).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public LocalDateTime getDateDue() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return null;
    }
    return this.getLeverages().parallelStream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getDateDue).filter(Objects::nonNull)
      .min(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public LocalDateTime getDateCalcEnd() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return null;
    }
    return this.getLeverages().parallelStream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getDateCalcEnd).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null);
  }

  /** ОД/РД доставки / ОД/РД завершения */
  @Transient
  public LocalDateTime getDatePromisedEnd() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return null;
    }
    return this.getLeverages().stream()
      .map(l -> l.getFirstJobstep() != null && l.getFirstJobstep().getDatePromisedEnd() != null
        ? l.getFirstJobstep().getDatePromisedEnd() : l.getJobcomponent().getDateCalcEnd()).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public List<LogisticsOrderEntity> getLogisticsOrders() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getLines().stream()
      .map(LeverageDocumentLineEntity::getLogisticsOrder).filter(Objects::nonNull)
      .distinct().sorted(Comparator.comparing(LogisticsOrderEntity::getId))
      .collect(Collectors.toList());
  }

  @Transient
  public List<DangerClassesEntity> getHazardClass() {
    if (this.getLogisticsOrders().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getLogisticsOrders().stream()
      .map(LogisticsOrderEntity::getHazardClass).filter(Objects::nonNull)
      .distinct().sorted(Comparator.comparing(DangerClassesEntity::getId))
      .collect(Collectors.toList());
  }

  @Transient
  public List<JobComponentLogisticEntity> getLeverages() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getLines().stream()
      .map(LeverageDocumentLineEntity::getJobComponentLogistic).filter(Objects::nonNull)
      .collect(Collectors.toList());
  }

  @Transient
  public List<StockNodeEntity> getShippingStockNodes() {
    if (this.getLines() == null || this.getLines().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getLines().stream()
      .map(LeverageDocumentLineEntity::getPrevJobComponentLogistic).filter(Objects::nonNull)
      .map(JobComponentLogisticEntity::getStockNode).filter(Objects::nonNull)
      .collect(Collectors.toList());
  }

  @Transient
  public String getShipperCity() {
    if (this.getShipperAddress() == null || this.getShipperAddress().getAddress() == null) {
      return null;
    }
    return this.getShipperAddress().getAddress().getCity() != null
      ? this.getShipperAddress().getAddress().getCity()
      : this.getShipperAddress().getAddress().getRegion();
  }

  @Transient
  public String getReceiverCity() {
    if (this.getReceiverAddress() == null || this.getReceiverAddress().getAddress() == null) {
      return null;
    }
    return this.getReceiverAddress().getAddress().getCity() != null
      ? this.getReceiverAddress().getAddress().getCity()
      : this.getReceiverAddress().getAddress().getRegion();
  }

  @Transient
  public CurrencyEntity getServicesCurrency() {
    if (this.getLeverageDocumentServices() == null || this.getLeverageDocumentServices().isEmpty()) {
      return null;
    }
    return this.getLeverageDocumentServices().stream()
      .map(LeverageDocumentServiceEntity::getCurrency).filter(Objects::nonNull)
      .findAny().orElse(null);
  }

  @Transient
  public LogisticsOrderTypeEntity getLogisticsOrderType() {
    if (this.getLogisticsOrders().isEmpty()) {
      return null;
    }
    return this.getLogisticsOrders().stream()
      .map(LogisticsOrderEntity::getLogisticsOrderType)
      .filter(logisticsOrderType -> logisticsOrderType != null && logisticsOrderType.getPriority() != null)
      .min(Comparator.comparingInt(LogisticsOrderTypeEntity::getPriority)).orElse(null);
  }

  /**
   * Эффективное значение Зоны отгрузки с учетом наследования
   */
  @Transient
  public AreaEntity getShippingAreaInh() {
    if (this.getShippingArea() != null) {
      return this.getShippingArea();
    } else if (this.getShipperAddress() != null) {
      return this.getShipperAddress().getArea();
    }
    return null;
  }

  /**
   * Эффективное значение Зоны доставки с учетом наследования
   */
  @Transient
  public AreaEntity getDeliveryAreaInh() {
    if (this.getDeliveryArea() != null) {
      return this.getDeliveryArea();
    } else if (this.getReceiverAddress() != null) {
      return this.getReceiverAddress().getArea();
    }
    return null;
  }

  @Transient
  public List<VoucherLineEntity> getVoucherLines() {
    if (this.getVoucherLineLogisticSet() == null || this.getVoucherLineLogisticSet().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getVoucherLineLogisticSet().stream()
      .map(VoucherLineLogisticEntity::getVoucherLine)
      .collect(Collectors.toList());
  }

  @Transient
  public List<VoucherEntity> getVouchers() {
    if (this.getVoucherLineLogisticSet() == null || this.getVoucherLineLogisticSet().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getVoucherLineLogisticSet().stream()
      .map(VoucherLineLogisticEntity::getVoucherLine)
      .map(VoucherLineEntity::getVoucher).filter(Objects::nonNull)
      .distinct().sorted(Comparator.comparing(EntityBase::getId))
      .collect(Collectors.toList());
  }


  public LeverageDocument.DOCUMENT_TYPE getDocumentType() {
    return documentType;
  }

  public void setDocumentType(LeverageDocument.DOCUMENT_TYPE documentType) {
    this.documentType = documentType;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  @Override
  public WorkflowStepEntity getWorkflowStep() {
    return workflowStep;
  }

  @Override
  public void setWorkflowStep(WorkflowStepEntity workflowStep) {
    this.workflowStep = workflowStep;
  }

  @Override
  public StatusEntity getStatus() {
    return status;
  }

  @Override
  public void setStatus(StatusEntity status) {
    this.status = status;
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

  public Boolean getContractorNotification() {
    return contractorNotification;
  }

  public void setContractorNotification(Boolean contractorNotification) {
    this.contractorNotification = contractorNotification;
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

  public Boolean getDocumentsReceived() {
    return documentsReceived;
  }

  public void setDocumentsReceived(Boolean documentsReceived) {
    this.documentsReceived = documentsReceived;
  }

  public Set<LeverageDocumentLineEntity> getLines() {
    return lines;
  }

  public void setLines(Set<LeverageDocumentLineEntity> lines) {
    this.lines = lines;
  }

  public Boolean getOwnTransport() {
    return ownTransport;
  }

  public void setOwnTransport(Boolean ownTransport) {
    this.ownTransport = ownTransport;
  }

//  public String getDriverFullName() {
//    return driverFullName;
//  }
//
//  public void setDriverFullName(String driverFullName) {
//    this.driverFullName = driverFullName;
//  }

  /** ФИО водителя */
  public ContractorContactEntity getDriverContact() {
    return driverContact;
  }
  /** ФИО водителя */
  public void setDriverContact(ContractorContactEntity driverContact) {
    this.driverContact = driverContact;
  }

  public String getDriverPassportSeries() {
    return driverPassportSeries;
  }

  public void setDriverPassportSeries(String driverPassportSeries) {
    this.driverPassportSeries = driverPassportSeries;
  }

  public String getDriverPassportNumber() {
    return driverPassportNumber;
  }

  public void setDriverPassportNumber(String driverPassportNumber) {
    this.driverPassportNumber = driverPassportNumber;
  }

  public String getDriverPassportData() {
    return driverPassportData;
  }

  public void setDriverPassportData(String driverPassportData) {
    this.driverPassportData = driverPassportData;
  }

  @Deprecated
  public String getDriverPhone() {
    return driverPhone;
  }

  @Deprecated
  public void setDriverPhone(String driverPhone) {
    this.driverPhone = driverPhone;
  }

  public Set<ContractorContactPhoneEntity> getDriverPhones() {
    return driverPhones;
  }

  public void setDriverPhones(Set<ContractorContactPhoneEntity> driverPhones) {
    this.driverPhones = driverPhones;
  }

  public String getVehicleMake() {
    return vehicleMake;
  }

  public void setVehicleMake(String vehicleMake) {
    this.vehicleMake = vehicleMake;
  }

//  public String getVehicleNo() {
//    return vehicleNo;
//  }
//  public void setVehicleNo(String vehicleNo) {
//    this.vehicleNo = vehicleNo;
//  }

  /** № а/м */
  public TransportFleetEntity getTransportfleet() {
    return transportfleet;
  }
  /** № а/м */
  public void setTransportfleet(TransportFleetEntity transportfleet) {
    this.transportfleet = transportfleet;
  }

//  public String getForemanSignatory() {
//    return foremanSignatory;
//  }

//  public void setForemanSignatory(String foremanSignatory) {
//    this.foremanSignatory = foremanSignatory;
//  }

  /** Подписант (Исполнитель) */
  public ContractorContactEntity getForemansignatory() {
    return foremansignatory;
  }
  /** Подписант (Исполнитель) */
  public void setForemansignatory(ContractorContactEntity foremansignatory) {
    this.foremansignatory = foremansignatory;
  }

//  public String getForemanMandate() {
//    return foremanMandate;
//  }

//  public void setForemanMandate(String foremanMandate) {
//    this.foremanMandate = foremanMandate;
//  }

  /** Доверенность (Исполнитель) */
  public PowerOfAttorneyEntity getForemanmandate() {
    return foremanmandate;
  }
  /** Доверенность (Исполнитель) */
  public void setForemanmandate(PowerOfAttorneyEntity foremanmandate) {
    this.foremanmandate = foremanmandate;
  }

//  public String getContractorSignatory() {
//    return contractorSignatory;
//  }

//  public void setContractorSignatory(String contractorSignatory) {
//    this.contractorSignatory = contractorSignatory;
//  }

  /** Подписант (Транспортировка) */
  public ContractorContactEntity getContractorsignatory() {
    return contractorsignatory;
  }
  /** Подписант (Транспортировка) */
  public void setContractorsignatory(ContractorContactEntity contractorsignatory) {
    this.contractorsignatory = contractorsignatory;
  }

//  public String getContractorMandate() {
//    return contractorMandate;
//  }
//
//  public void setContractorMandate(String contractorMandate) {
//    this.contractorMandate = contractorMandate;
//  }

  /** Доверенность (Транспортировка) */
  public PowerOfAttorneyEntity getContractormandate() {
    return contractormandate;
  }
  /** Доверенность (Транспортировка) */
  public void setContractormandate(PowerOfAttorneyEntity contractormandate) {
    this.contractormandate = contractormandate;
  }

  public LocalDateTime getDateActualStart() {
    return dateActualStart;
  }

  public void setDateActualStart(LocalDateTime dateActualStart) {
    this.dateActualStart = dateActualStart;
  }

  public LocalDateTime getDateActualEnd() {
    return dateActualEnd;
  }

  public void setDateActualEnd(LocalDateTime dateActualEnd) {
    this.dateActualEnd = dateActualEnd;
  }

  public Boolean getIsClosed() {
    return isClosed;
  }

  public void setIsClosed(Boolean closed) {
    isClosed = closed;
  }

  public String getContractorOrderNumber() {
    return contractorOrderNumber;
  }

  public void setContractorOrderNumber(String contractorOrderNumber) {
    this.contractorOrderNumber = contractorOrderNumber;
  }

  public String getWaybill() {
    return waybill;
  }

  public void setWaybill(String waybill) {
    this.waybill = waybill;
  }

  public LocalDateTime getDateWaybill() {
    return dateWaybill;
  }

  public void setDateWaybill(LocalDateTime dateWaybill) {
    this.dateWaybill = dateWaybill;
  }

  public List<LeverageDocumentPackageEntity> getLeverageDocumentPackages() {
    return leverageDocumentPackages;
  }

  public void setLeverageDocumentPackages(List<LeverageDocumentPackageEntity> leverageDocumentPackages) {
    this.leverageDocumentPackages = leverageDocumentPackages;
  }

  /** Услуги документа исполнения */
  public List<LeverageDocumentServiceEntity> getLeverageDocumentServices() {
    return leverageDocumentServices;
  }

  /** Услуги документа исполнения */
  public void setLeverageDocumentServices(List<LeverageDocumentServiceEntity> leverageDocumentServices) {
    this.leverageDocumentServices = leverageDocumentServices;
  }

  /** График авансовых платежей создан */
  public Boolean getCreatedPrepayment() {
    return createdPrepayment;
  }
  /** График авансовых платежей создан */
  public void setCreatedPrepayment(Boolean createdPrepayment) {
    this.createdPrepayment = createdPrepayment;
  }

  /** График постоплат создан */
  public Boolean getCreatedPostpayment() {
    return createdPostpayment;
  }
  /** График постоплат создан */
  public void setCreatedPostpayment(Boolean createdPostpayment) {
    this.createdPostpayment = createdPostpayment;
  }

  /** График платежей */
  public List<PaymentScheduleLogisticEntity> getListPaymentScheduleLogistic() {
    return listPaymentScheduleLogistic;
  }
  /** График платежей */
  public void setListPaymentScheduleLogistic(List<PaymentScheduleLogisticEntity> listPaymentScheduleLogistic) {
    this.listPaymentScheduleLogistic = listPaymentScheduleLogistic;
  }

  public Boolean getInHouseExecution() {
    return inHouseExecution;
  }

  public void setInHouseExecution(Boolean inHouseExecution) {
    this.inHouseExecution = inHouseExecution;
  }

  public String getReportWorkDone() {
    return reportWorkDone;
  }

  public void setReportWorkDone(String reportWorkDone) {
    this.reportWorkDone = reportWorkDone;
  }

  public LeverageDocumentEntity getParentDocument() {
    return parentDocument;
  }

  public void setParentDocument(LeverageDocumentEntity parentDocument) {
    this.parentDocument = parentDocument;
  }

  public StockNodeEntity getStockNode() {
    return stockNode;
  }

  public void setStockNode(StockNodeEntity stockNode) {
    this.stockNode = stockNode;
  }

  public StockNodeEntity getShippingStockNode() {
    return shippingStockNode;
  }

  public void setShippingStockNode(StockNodeEntity shippingStockNode) {
    this.shippingStockNode = shippingStockNode;
  }

  public StockNodeEntity getStoringStockNode() {
    return storingStockNode;
  }

  public void setStoringStockNode(StockNodeEntity storingStockNode) {
    this.storingStockNode = storingStockNode;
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

  public LeverageDocumentViewEntity getView() {
    return view;
  }

  public void setView(LeverageDocumentViewEntity view) {
    this.view = view;
  }

  public Set<LeverageDocumentEntity> getChildDocuments() {
    return childDocuments;
  }

  public void setChildDocuments(Set<LeverageDocumentEntity> childDocuments) {
    this.childDocuments = childDocuments;
  }

  public BundleEntity getBundle() {
    return bundle;
  }

  public void setBundle(BundleEntity bundle) {
    this.bundle = bundle;
  }

  public Integer getBundleSequence() {
    return bundleSequence;
  }

  public void setBundleSequence(Integer bundleSequence) {
    this.bundleSequence = bundleSequence;
  }

  public AreaEntity getShippingArea() {
    return shippingArea;
  }

  public void setShippingArea(AreaEntity shippingArea) {
    this.shippingArea = shippingArea;
  }

  public AreaEntity getDeliveryArea() {
    return deliveryArea;
  }

  public void setDeliveryArea(AreaEntity deliveryArea) {
    this.deliveryArea = deliveryArea;
  }

  public AreaEntity getDepartureArea() {
    return departureArea;
  }

  public void setDepartureArea(AreaEntity departureArea) {
    this.departureArea = departureArea;
  }

  public AreaEntity getArrivalArea() {
    return arrivalArea;
  }

  public void setArrivalArea(AreaEntity arrivalArea) {
    this.arrivalArea = arrivalArea;
  }

  public LocalDateTime getContractorNotificationDate() {
    return contractorNotificationDate;
  }

  public void setContractorNotificationDate(LocalDateTime contractorNotificationDate) {
    this.contractorNotificationDate = contractorNotificationDate;
  }

  public String getSeal() {
    return seal;
  }

  public void setSeal(String seal) {
    this.seal = seal;
  }

  public Boolean getPriceconfirmed() {
    return priceconfirmed;
  }

  public void setPriceconfirmed(Boolean priceconfirmed) {
    this.priceconfirmed = priceconfirmed;
  }

  public Set<VoucherLineLogisticEntity> getVoucherLineLogisticSet() {
    return voucherLineLogisticSet;
  }

  public void setVoucherLineLogisticSet(Set<VoucherLineLogisticEntity> voucherLineLogisticSet) {
    this.voucherLineLogisticSet = voucherLineLogisticSet;
  }

}

