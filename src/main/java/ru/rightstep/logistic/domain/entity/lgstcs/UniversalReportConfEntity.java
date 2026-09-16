package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Set;

/** Универсальный отчет. Конфигурация */
@Entity
@Table(name = "lgstcs_universal_report_conf",
        uniqueConstraints=@UniqueConstraint(name="bk_lgstcs_ureport_conf_conf_user_id_name_idx", columnNames={"user_id", "name"})
)
public class UniversalReportConfEntity extends AbstractMonitoringConfEntity {

  @Column(name = "order_date_from")
  private LocalDateTime orderDateFrom; //Дата заявки c

  @Column(name = "order_date_to")
  private LocalDateTime orderDateTo; //Дата заявки по

  @Column(name = "shipping_date_from")
  private LocalDateTime shippingDateFrom; //Дата отгрузки факт c

  @Column(name = "shipping_date_to")
  private LocalDateTime shippingDateTo; //Дата отгрузки факт по

  @Column(name = "delivery_date_from")
  private LocalDateTime deliveryDateFrom; //Дата доставки c

  @Column(name = "delivery_date_to")
  private LocalDateTime deliveryDateTo; //Дата доставки по

  @Column(name = "document_Shipping_Date_From")
  private LocalDateTime documentShippingDateFrom;

  @Column(name = "document_Shipping_Date_To")
  private LocalDateTime documentShippingDateTo;

  @Column(name = "document_Delivery_Date_From")
  private LocalDateTime documentDeliveryDateFrom;

  @Column(name = "document_Delivery_Date_To")
  private LocalDateTime documentDeliveryDateTo;

  @ManyToMany
  @JoinTable(name="lgstcs_universal_report_conf_lotype",
          joinColumns=@JoinColumn(name="conf_id"),
          inverseJoinColumns=@JoinColumn(name="type_id"),
          foreignKey=@ForeignKey(name="lgstcs_universal_report_conf_lotype_conf_id_fkey"),
          inverseForeignKey=@ForeignKey(name="lgstcs_universal_report_conf_lotype_type_id_fkey"))
  private Set<LogisticsOrderTypeEntity> logisticsorderType;

  public Set<LogisticsOrderTypeEntity> getLogisticsorderType() {
    return logisticsorderType;
  }

  public void setLogisticsorderType(Set<LogisticsOrderTypeEntity> logisticsorderType) {
    this.logisticsorderType = logisticsorderType;
  }

  public LocalDateTime getDocumentShippingDateFrom() {
    return documentShippingDateFrom;
  }

  public void setDocumentShippingDateFrom(LocalDateTime documentShippingDateFrom) {
    this.documentShippingDateFrom = documentShippingDateFrom;
  }

  public LocalDateTime getDocumentShippingDateTo() {
    return documentShippingDateTo;
  }

  public void setDocumentShippingDateTo(LocalDateTime documentShippingDateTo) {
    this.documentShippingDateTo = documentShippingDateTo;
  }

  public LocalDateTime getDocumentDeliveryDateFrom() {
    return documentDeliveryDateFrom;
  }

  public void setDocumentDeliveryDateFrom(LocalDateTime documentDeliveryDateFrom) {
    this.documentDeliveryDateFrom = documentDeliveryDateFrom;
  }

  public LocalDateTime getDocumentDeliveryDateTo() {
    return documentDeliveryDateTo;
  }

  public void setDocumentDeliveryDateTo(LocalDateTime documentDeliveryDateTo) {
    this.documentDeliveryDateTo = documentDeliveryDateTo;
  }

  public LocalDateTime getOrderDateFrom() {
    return orderDateFrom;
  }

  public void setOrderDateFrom(LocalDateTime orderDateFrom) {
    this.orderDateFrom = orderDateFrom;
  }

  public LocalDateTime getOrderDateTo() {
    return orderDateTo;
  }

  public void setOrderDateTo(LocalDateTime orderDateTo) {
    this.orderDateTo = orderDateTo;
  }

  public LocalDateTime getShippingDateFrom() {
    return shippingDateFrom;
  }

  public void setShippingDateFrom(LocalDateTime shippingDateFrom) {
    this.shippingDateFrom = shippingDateFrom;
  }

  public LocalDateTime getShippingDateTo() {
    return shippingDateTo;
  }

  public void setShippingDateTo(LocalDateTime shippingDateTo) {
    this.shippingDateTo = shippingDateTo;
  }

  public LocalDateTime getDeliveryDateFrom() {
    return deliveryDateFrom;
  }

  public void setDeliveryDateFrom(LocalDateTime deliveryDateFrom) {
    this.deliveryDateFrom = deliveryDateFrom;
  }

  public LocalDateTime getDeliveryDateTo() {
    return deliveryDateTo;
  }

  public void setDeliveryDateTo(LocalDateTime deliveryDateTo) {
    this.deliveryDateTo = deliveryDateTo;
  }
}
