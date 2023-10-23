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
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.utils.FinanceHelper;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Товарная накладная/инвойс */
@Entity
@Table(
  name = "lgstcs_logisticsorder_invoices",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_logisticsorder_invoices_logisticsorder_id_number_idx",
    columnNames = {"logisticsorder_id", "number"}
  )
)
public class LogisticsOrderInvoicesEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_id")
  private LogisticsOrderEntity logisticsOrder; //Заявка

  private Integer number; //Номер

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "documenttype_id")
  private DocumentTypeEntity documentType; //Тип документа

  @Column(name = "date_document")
  private LocalDateTime dateDocument; //Дата документа

  @ManyToOne(fetch = FetchType.LAZY)
  private CurrencyEntity currency;  //Валюта

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal amount; //Сумма

  @ManyToOne(fetch = FetchType.LAZY)
  private TaxEntity tax; //Налог

  @Column(name = "document_number", length = 4000)
  private String documentNumber; //Номер документа


  @Transient
  public BigDecimal getTotalAmount() {
    if (this.getCurrency() != null && this.getTax() != null) {
      return this.getAmount().add(
        FinanceHelper.calcTax(this.amount, true, this.getTax().getTaxRate(), BigDecimal.ONE, this.getCurrency().getPlacesStore())); //TODO уточнить правильность расчета
    } else {
      return this.getAmount();
    }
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

  public DocumentTypeEntity getDocumentType() {
    return documentType;
  }

  public void setDocumentType(DocumentTypeEntity documentType) {
    this.documentType = documentType;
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
