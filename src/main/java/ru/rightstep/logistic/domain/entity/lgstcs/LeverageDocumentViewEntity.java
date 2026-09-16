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
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Immutable
@Subselect("select * from leveragedocument_view")
public class LeverageDocumentViewEntity {

  @Id
  private Long id;

  @Column(name = "date_start")
  private LocalDateTime dateStart;  //ПД начала

  @Column(name = "date_calc_start")
  private LocalDateTime dateCalcStart;  //РД начала

  @Column(name = "date_due")
  private LocalDateTime dateDue; //ПД завершения

  @Column(name = "date_calc_end")
  private LocalDateTime dateCalcEnd;  //РД завершения

  @Column(name = "invoices_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesAmountBasicCurrency; //Стоимость груза в рублях

  @Column(name = "invoices_total_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesTotalAmountBasicCurrency; //Стоимость груза в рублях с НДС

  @Column(name = "invoices_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesAmount; //Стоимость груза

  @Column(name = "invoices_total_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesTotalAmount; //Стоимость груза с НДС

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "invoices_currency_id")
  private CurrencyEntity invoicesCurrency;  //Валюта стоимости груза

  @Column(name = "services_total_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal servicesTotalAmount; //Стоимость услуг с НДС

  @Column(name = "services_total_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal servicesTotalAmountBasicCurrency; //Сумма услуг в рублях с НДС

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "prev_status_id")
  private StatusEntity prevStatus; //"Худший" статус предыдущего плеча


  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDateTime getDateStart() {
    return dateStart;
  }

  public void setDateStart(LocalDateTime dateStart) {
    this.dateStart = dateStart;
  }

  public LocalDateTime getDateCalcStart() {
    return dateCalcStart;
  }

  public void setDateCalcStart(LocalDateTime dateCalcStart) {
    this.dateCalcStart = dateCalcStart;
  }

  public LocalDateTime getDateDue() {
    return dateDue;
  }

  public void setDateDue(LocalDateTime dateDue) {
    this.dateDue = dateDue;
  }

  public LocalDateTime getDateCalcEnd() {
    return dateCalcEnd;
  }

  public void setDateCalcEnd(LocalDateTime dateCalcEnd) {
    this.dateCalcEnd = dateCalcEnd;
  }

  public BigDecimal getInvoicesAmountBasicCurrency() {
    return invoicesAmountBasicCurrency;
  }

  public void setInvoicesAmountBasicCurrency(BigDecimal invoicesAmountBasicCurrency) {
    this.invoicesAmountBasicCurrency = invoicesAmountBasicCurrency;
  }

  public BigDecimal getInvoicesTotalAmountBasicCurrency() {
    return invoicesTotalAmountBasicCurrency;
  }

  public void setInvoicesTotalAmountBasicCurrency(BigDecimal invoicesTotalAmountBasicCurrency) {
    this.invoicesTotalAmountBasicCurrency = invoicesTotalAmountBasicCurrency;
  }

  public BigDecimal getInvoicesAmount() {
    return invoicesAmount;
  }

  public void setInvoicesAmount(BigDecimal invoicesAmount) {
    this.invoicesAmount = invoicesAmount;
  }

  public BigDecimal getInvoicesTotalAmount() {
    return invoicesTotalAmount;
  }

  public void setInvoicesTotalAmount(BigDecimal invoicesTotalAmount) {
    this.invoicesTotalAmount = invoicesTotalAmount;
  }

  public CurrencyEntity getInvoicesCurrency() {
    return invoicesCurrency;
  }

  public void setInvoicesCurrency(CurrencyEntity invoicesCurrency) {
    this.invoicesCurrency = invoicesCurrency;
  }

  public BigDecimal getServicesTotalAmount() {
    return servicesTotalAmount;
  }

  public void setServicesTotalAmount(BigDecimal servicesTotalAmount) {
    this.servicesTotalAmount = servicesTotalAmount;
  }

  public BigDecimal getServicesTotalAmountBasicCurrency() {
    return servicesTotalAmountBasicCurrency;
  }

  public void setServicesTotalAmountBasicCurrency(BigDecimal servicesTotalAmountBasicCurrency) {
    this.servicesTotalAmountBasicCurrency = servicesTotalAmountBasicCurrency;
  }

  public StatusEntity getPrevStatus() {
    return prevStatus;
  }

  public void setPrevStatus(StatusEntity prevStatus) {
    this.prevStatus = prevStatus;
  }

}
