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
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;

import javax.persistence.*;
import java.time.LocalDateTime;

/** Документ исполнения поступления на СВХ */
@Entity
@DiscriminatorValue(LeverageDocument.DOCUMENT_TYPE.CONST.ST)
public class StoringDocumentEntity extends LeverageDocumentEntity {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "stock_node_id")
  private StockNodeEntity stockNode; //Склад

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


  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    setDocumentType(LeverageDocument.DOCUMENT_TYPE.ST);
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

}
