package ru.rightstep.logistic.domain.entity.ppm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherLineEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Строки Актов (модуль "Логистика") */
@Entity
@Table(
  name = "ppm_voucherline_logistic",
  uniqueConstraints = @UniqueConstraint(columnNames = "voucherline_id")
)
public class VoucherLineLogisticEntity extends EntityBase {

  @OneToOne(fetch = FetchType.LAZY)
  private VoucherLineEntity voucherLine; //Референс на основную сущность

  @ManyToOne(fetch = FetchType.LAZY)
  private BundleEntity bundle; //Номер Пакета

  @ManyToOne(fetch = FetchType.LAZY)
  private LeverageDocumentEntity document; //Документ исполнения

  @ManyToOne(fetch = FetchType.LAZY)
  private LogisticsOrderEntity logisticsorder; //Заявка

  @Column(name = "contractor_order_number")
  private String contractorOrderNumber; //Номер поручения экспедитора

  @Column(name = "gross_weight", length = 22, precision = 20, scale = 8)
  private BigDecimal grossWeight; //Вес БРУТТО (кг)

  @Column(name = "paid_weight", length = 22, precision = 20, scale = 8)
  private BigDecimal paidWeight; //Платный вес (кг)

  @Column(name="date_actual_start")
  private LocalDateTime dateActualStart; //ФД отгрузки

  @Column(name="date_actual_end")
  private LocalDateTime dateActualEnd; //ФД доставки

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity shipper; //Грузоотправитель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipper_address_id")
  private ContractorAddressEntity shipperAddress; //Адрес отгрузки

  @ManyToOne(fetch = FetchType.LAZY)
  private ContractorEntity receiver; //Грузополучатель

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "receiver_address_id")
  private ContractorAddressEntity receiverAddress; //Адрес доставки

  @Column(name="number_of_packages")
  private Integer numberOfPackages; //Количество тарных мест


  public VoucherLineEntity getVoucherLine() {
    return voucherLine;
  }

  public void setVoucherLine(VoucherLineEntity voucherLine) {
    this.voucherLine = voucherLine;
  }

  public BundleEntity getBundle() {
    return bundle;
  }

  public void setBundle(BundleEntity bundle) {
    this.bundle = bundle;
  }

  public LeverageDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(LeverageDocumentEntity document) {
    this.document = document;
  }

  public LogisticsOrderEntity getLogisticsorder() {
    return logisticsorder;
  }

  public void setLogisticsorder(LogisticsOrderEntity logisticsorder) {
    this.logisticsorder = logisticsorder;
  }

  public String getContractorOrderNumber() {
    return contractorOrderNumber;
  }

  public void setContractorOrderNumber(String contractorOrderNumber) {
    this.contractorOrderNumber = contractorOrderNumber;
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

  public Integer getNumberOfPackages() {
    return numberOfPackages;
  }

  public void setNumberOfPackages(Integer numberOfPackages) {
    this.numberOfPackages = numberOfPackages;
  }

}
