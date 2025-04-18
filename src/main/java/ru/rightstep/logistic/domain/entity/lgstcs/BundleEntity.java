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
import ru.rightstep.logistic.domain.entity.ppm.VoucherLineLogisticEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherLineEntity;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

/** Пакет */
@Entity
@Table(name = "lgstcs_bundle",
  uniqueConstraints = @UniqueConstraint(name = "bk_lgstcs_bundle_code_idx", columnNames = "str_code")
)
public class BundleEntity extends EntityBase {

  @Column(name = "str_code")
  private String code; //Номер пакета

  @ManyToOne(fetch = FetchType.LAZY)
  private StatusEntity status; //Статус пакета

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity contractor; //ТЭК-исполнитель

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractEntity contract; //Договор ТЭК

  @Column(name="contractor_order_number")
  private String contractorOrderNumber; //Поручение экспедитору

  @Column(name = "contractor_notification")
  @ColumnDefault("false")
  private Boolean contractorNotification = false; //Уведомление ТЭК

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "contractorcontact_id")
  private ContractorContactEntity contractorContact; //Контакт ТЭК (исполнителя)

  @ManyToMany()
  @JoinTable(name = "lgstcs_bundle_contractor_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> contractorPhones = new HashSet<>(); //Телефон отв. исполнителя ТЭК

  @ManyToMany()
  @JoinTable(name = "lgstcs_bundle_contractor_email",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "email_id")
  )
  private Set<ContractorContactEmailEntity> contractorEmails = new HashSet<>(); //E-mail отв. исполнителя ТЭК

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorContactEntity contractorsignatory; //Подписант ТЭК (исполнителя)

  @ManyToOne(fetch = FetchType.LAZY)
  private PowerOfAttorneyEntity contractormandate; //Доверенность ТЭК (исполнителя)

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "drivercontact_id")
  private ContractorContactEntity driverContact; //ФИО водителя

  @ManyToMany()
  @JoinTable(name = "lgstcs_bundle_driver_phone",
    joinColumns = @JoinColumn(name = "document_id"),
    inverseJoinColumns = @JoinColumn(name = "phone_id")
  )
  private Set<ContractorContactPhoneEntity> driverPhones = new HashSet<>(); //Телефон водителя

  @ManyToOne(fetch = FetchType.LAZY)
  private TransportFleetEntity transportfleet; //№ а/м

  @Column(name="document_receipt")
  private String documentReceipt; //Номер Акта

  @Column(name="date_document_receipt")
  private LocalDateTime dateDocumentReceipt; //Дата Акта

  @Column
  private String waybill; //№ ТН

  @Column(name="date_waybill")
  private LocalDateTime dateWaybill; //Дата ТН

  @ManyToOne(fetch = FetchType.LAZY)
  private EmployeeEntity foreman; //Ответственный исполнитель

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorContactEntity foremansignatory; //Подписант ответственного

  @ManyToOne(fetch = FetchType.LAZY)
  private PowerOfAttorneyEntity foremanmandate; //Доверенность ответственного

  @Column(name="report_work_done", length = 4000)
  private String reportWorkDone; //Комментарии

  @OneToMany(mappedBy = "bundle")
//  @OrderBy("bundle, bundleSequence")
  private Set<LeverageDocumentEntity> documents = new HashSet<>();

  @OneToMany(mappedBy = "bundle")
  private Set<ServiceOfBundleEntity> services  = new HashSet<>(); //Услуги Пакета

  @OneToMany(mappedBy = "bundle")
  private Set<VoucherLineLogisticEntity> voucherLineLogisticSet = new HashSet<>(); //Строки Акта

  @Column(name="contractor_notification_date")
  private LocalDateTime contractorNotificationDate;

  public LocalDateTime getContractorNotificationDate() {
    return contractorNotificationDate;
  }

  public void setContractorNotificationDate(LocalDateTime contractorNotificationDate) {
    this.contractorNotificationDate = contractorNotificationDate;
  }

  @Transient
  public LocalDateTime getDateStart() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return null;
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getView).filter(Objects::nonNull)
      .map(LeverageDocumentViewEntity::getDateStart).filter(Objects::nonNull)
      .min(LocalDateTime::compareTo).orElse(null); //TODO уточнить min или max
  }

  @Transient
  public LocalDateTime getDateActualStart() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return null;
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getDateActualStart).filter(Objects::nonNull)
      .min(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public LocalDateTime getDateDue() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return null;
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getView).filter(Objects::nonNull)
      .map(LeverageDocumentViewEntity::getDateDue).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null); //TODO уточнить min или max
  }

  @Transient
  public LocalDateTime getDateActualEnd() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return null;
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getDateActualEnd).filter(Objects::nonNull)
      .max(LocalDateTime::compareTo).orElse(null);
  }

  @Transient
  public Boolean getOwnTransport() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return false;
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getOwnTransport).filter(Objects::nonNull)
      .min(Boolean::compareTo).orElse(false);
  }

  @Transient
  public CurrencyEntity getServicesCurrency() {
    if (this.getServices() != null && !this.getServices().isEmpty()) {
      return this.getServices().stream()
        .map(ServiceOfBundleEntity::getCurrency).filter(Objects::nonNull)
        .findAny().orElse(null);
    } else if (this.getDocuments() != null && !this.getDocuments().isEmpty()) {
      return this.getDocuments().stream()
        .map(LeverageDocumentEntity::getServicesCurrency).filter(Objects::nonNull)
        .findAny().orElse(null);
    }
    return null;
  }

  @Transient
  public Boolean getPriceconfirmed() {
    if ((this.getServices() == null || this.getServices().isEmpty()) &&
      (this.getDocuments() == null || this.getDocuments().isEmpty() || this.getDocuments().stream()
        .map(LeverageDocumentEntity::getLeverageDocumentServices).filter(Objects::nonNull)
        .allMatch(List::isEmpty))) {
      return false; //нет услуг ни в Пакете, ни в ДИ
    }
    boolean notPriceconfirmed = this.getServices() != null &&
      this.getServices().stream().anyMatch(s -> !TRUE.equals(s.getPriceconfirmed()));
    return !notPriceconfirmed &&
      (this.getDocuments() == null ||
        this.getDocuments().stream()
          .map(LeverageDocumentEntity::getLeverageDocumentServices).filter(Objects::nonNull)
          .flatMap(Collection::stream)
          .allMatch(s -> TRUE.equals(s.getPriceconfirmed()))
      );
  }

  @Transient
  public List<LogisticsOrderEntity> getLogisticsOrders() {
    if (this.getDocuments() == null || this.getDocuments().isEmpty()) {
      return new ArrayList<>();
    }
    return this.getDocuments().stream()
      .map(LeverageDocumentEntity::getLogisticsOrders)
      .flatMap(Collection::stream)
      .distinct().sorted(Comparator.comparing(EntityBase::getId))
      .collect(Collectors.toList());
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


  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public StatusEntity getStatus() {
    return status;
  }

  public void setStatus(StatusEntity status) {
    this.status = status;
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

  public String getContractorOrderNumber() {
    return contractorOrderNumber;
  }

  public void setContractorOrderNumber(String contractorOrderNumber) {
    this.contractorOrderNumber = contractorOrderNumber;
  }

  public Boolean getContractorNotification() {
    return contractorNotification;
  }

  public void setContractorNotification(Boolean contractorNotification) {
    this.contractorNotification = contractorNotification;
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

  public ContractorContactEntity getContractorsignatory() {
    return contractorsignatory;
  }

  public void setContractorsignatory(ContractorContactEntity contractorsignatory) {
    this.contractorsignatory = contractorsignatory;
  }

  public PowerOfAttorneyEntity getContractormandate() {
    return contractormandate;
  }

  public void setContractormandate(PowerOfAttorneyEntity contractormandate) {
    this.contractormandate = contractormandate;
  }

  public ContractorContactEntity getDriverContact() {
    return driverContact;
  }

  public void setDriverContact(ContractorContactEntity driverContact) {
    this.driverContact = driverContact;
  }

  public Set<ContractorContactPhoneEntity> getDriverPhones() {
    return driverPhones;
  }

  public void setDriverPhones(Set<ContractorContactPhoneEntity> driverPhones) {
    this.driverPhones = driverPhones;
  }

  public TransportFleetEntity getTransportfleet() {
    return transportfleet;
  }

  public void setTransportfleet(TransportFleetEntity transportfleet) {
    this.transportfleet = transportfleet;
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

  public EmployeeEntity getForeman() {
    return foreman;
  }

  public ContractorContactEntity getForemansignatory() {
    return foremansignatory;
  }

  public void setForemansignatory(ContractorContactEntity foremansignatory) {
    this.foremansignatory = foremansignatory;
  }

  public PowerOfAttorneyEntity getForemanmandate() {
    return foremanmandate;
  }

  public void setForemanmandate(PowerOfAttorneyEntity foremanmandate) {
    this.foremanmandate = foremanmandate;
  }

  public void setForeman(EmployeeEntity foreman) {
    this.foreman = foreman;
  }

  public String getReportWorkDone() {
    return reportWorkDone;
  }

  public void setReportWorkDone(String reportWorkDone) {
    this.reportWorkDone = reportWorkDone;
  }

  public Set<LeverageDocumentEntity> getDocuments() {
    return documents;
  }

  public void setDocuments(Set<LeverageDocumentEntity> documents) {
    this.documents = documents;
  }

  public Set<ServiceOfBundleEntity> getServices() {
    return services;
  }

  public void setServices(Set<ServiceOfBundleEntity> services) {
    this.services = services;
  }

  public Set<VoucherLineLogisticEntity> getVoucherLineLogisticSet() {
    return voucherLineLogisticSet;
  }

  public void setVoucherLineLogisticSet(Set<VoucherLineLogisticEntity> voucherLineLogisticSet) {
    this.voucherLineLogisticSet = voucherLineLogisticSet;
  }

}

