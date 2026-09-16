package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.Immutable;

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

import org.hibernate.annotations.Subselect;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Immutable
@Subselect("select * from logisticsorder_view")
public class LogisticsOrderViewEntity {

  @Id
  private Long id;

  @Column(name = "date_calc_end")
  private LocalDateTime dateCalcEnd;  //РД завершения

  @Column(name="date_actual_start")
  private LocalDateTime dateActualStart; //ФД начала исполнения

  @Column(name="date_actual_end")
  private LocalDateTime dateActualEnd; //ФД завершения исполнения

  @Column(name = "completion_rate", length = 22, precision = 20, scale = 8)
  private BigDecimal completionRate; //Выполнено, %

  @Column(name = "package_services_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal packageServicesAmount; //Стоимость услуг с НДС из тарных мест

  @Column(name = "package_services_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal packageServicesAmountBasicCurrency; //Сумма услуг в рублях с НДС из тарных мест

  @Column(name = "voucherline_services_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal voucherlineServicesAmount; //Стоимость услуг с НДС из строк Актов

  @Column(name="customer_email")
  private String customerEmail; //E-mail заказчика

  @Column(name="customer_phone")
  private String customerPhone; //Телефон заказчика


  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDateTime getDateCalcEnd() {
    return dateCalcEnd;
  }

  public void setDateCalcEnd(LocalDateTime dateCalcEnd) {
    this.dateCalcEnd = dateCalcEnd;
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

  public BigDecimal getCompletionRate() {
    return completionRate;
  }

  public void setCompletionRate(BigDecimal completionRate) {
    this.completionRate = completionRate;
  }

  public BigDecimal getPackageServicesAmount() {
    return packageServicesAmount;
  }

  public void setPackageServicesAmount(BigDecimal packageServicesAmount) {
    this.packageServicesAmount = packageServicesAmount;
  }

  public BigDecimal getPackageServicesAmountBasicCurrency() {
    return packageServicesAmountBasicCurrency;
  }

  public void setPackageServicesAmountBasicCurrency(BigDecimal packageServicesAmountBasicCurrency) {
    this.packageServicesAmountBasicCurrency = packageServicesAmountBasicCurrency;
  }

  public BigDecimal getVoucherlineServicesAmount() {
    return voucherlineServicesAmount;
  }

  public void setVoucherlineServicesAmount(BigDecimal voucherlineServicesAmount) {
    this.voucherlineServicesAmount = voucherlineServicesAmount;
  }

  public String getCustomerEmail() {
    return customerEmail;
  }

  public void setCustomerEmail(String customerEmail) {
    this.customerEmail = customerEmail;
  }

  public String getCustomerPhone() {
    return customerPhone;
  }

  public void setCustomerPhone(String customerPhone) {
    this.customerPhone = customerPhone;
  }

}
