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

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Immutable
@Subselect("select * from bundle_view")
public class BundleViewEntity {

  @Id
  private Long id;

  @Column(name = "invoices_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesAmountBasicCurrency; //Стоимость груза в рублях

  @Column(name = "invoices_total_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal invoicesTotalAmountBasicCurrency; //Стоимость груза в рублях с НДС

  @Column(name = "services_total_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal servicesTotalAmount; //Стоимость услуг с НДС

  @Column(name = "services_total_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal servicesTotalAmountBasicCurrency; //Сумма услуг в рублях с НДС


  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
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

}
