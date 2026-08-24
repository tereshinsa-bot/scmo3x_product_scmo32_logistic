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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Товарная накладная/инвойс */
@Entity
@Table(
  name = "lgstcs_logisticsorder_invoice",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_logisticsorder_invoice_logisticsorder_id_number_idx",
    columnNames = {"logisticsorder_id", "number"}
  )
)
public class LogisticsOrderInvoiceEntity extends EntityBase implements IParent {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_id")
  private LogisticsOrderEntity logisticsOrder; //Заявка

  private Integer number; //Номер

  /** Классификатор типа документа */
  @ManyToOne(fetch = FetchType.LAZY)
  private ClassifierEntity classifier;

  @Column(name = "date_document")
  private LocalDateTime dateDocument; //Дата документа

  @ManyToOne(fetch = FetchType.LAZY)
  private CurrencyEntity currency;  //Валюта

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal amount; //Сумма

  @Column(name = "total_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal totalAmount; //Сумма с НДС

  @Column(name = "amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal amountBasicCurrency; //Сумма в рублях

  @Column(name = "total_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal totalAmountBasicCurrency; //Сумма в рублях с НДС

  @ManyToOne(fetch = FetchType.LAZY)
  private TaxEntity tax; //Налог

  @Column(name = "document_number", length = 4000)
  private String documentNumber; //Номер документа


	@Override
	public EntityBase getParent() {
		return logisticsOrder;
	}

  public LogisticsOrderEntity getLogisticsOrder() {
    return logisticsOrder;
  }

  public void setLogisticsOrder(LogisticsOrderEntity logisticsOrder) {
    this.logisticsOrder = logisticsOrder;
  }

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  /** Классификатор типа документа */
  public ClassifierEntity getClassifier() {
    return classifier;
  }
  /** Классификатор типа документа */
  public void setClassifier(ClassifierEntity classifier) {
    this.classifier = classifier;
  }

  public LocalDateTime getDateDocument() {
    return dateDocument;
  }

  public void setDateDocument(LocalDateTime dateDocument) {
    this.dateDocument = dateDocument;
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

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public void setTotalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
  }

  public BigDecimal getAmountBasicCurrency() {
    return amountBasicCurrency;
  }

  public void setAmountBasicCurrency(BigDecimal amountBasicCurrency) {
    this.amountBasicCurrency = amountBasicCurrency;
  }

  public BigDecimal getTotalAmountBasicCurrency() {
    return totalAmountBasicCurrency;
  }

  public void setTotalAmountBasicCurrency(BigDecimal totalAmountBasicCurrency) {
    this.totalAmountBasicCurrency = totalAmountBasicCurrency;
  }

  public TaxEntity getTax() {
    return tax;
  }

  public void setTax(TaxEntity tax) {
    this.tax = tax;
  }

  public String getDocumentNumber() {
    return documentNumber;
  }

  public void setDocumentNumber(String documentNumber) {
    this.documentNumber = documentNumber;
  }

}
