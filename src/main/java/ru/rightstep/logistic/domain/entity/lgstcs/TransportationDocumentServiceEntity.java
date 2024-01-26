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
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.scmo.domain.entity.mdm.Service2ContractEntity;

import javax.persistence.*;
import java.math.BigDecimal;

/** Услуги документа исполнения */
@Entity
@Table(
  name = "lgstcs_transportation_document_service",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_transportation_document_service_document_service2contract_idx",
    columnNames = {"document_id", "service2contract_id"}
  )
)
public class TransportationDocumentServiceEntity extends EntityBase implements IParent {

  @ManyToOne(fetch = FetchType.LAZY)
  private TransportationDocumentEntity document;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "service2contract_id")
  private Service2ContractEntity service2Contract;

  @Column(length = 22, precision = 20, scale = 8)
  private BigDecimal qty;


  @Override
  public EntityBase getParent() {
    return document;
  }


  public TransportationDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(TransportationDocumentEntity document) {
    this.document = document;
  }

  public Service2ContractEntity getService2Contract() {
    return service2Contract;
  }

  public void setService2Contract(Service2ContractEntity service2Contract) {
    this.service2Contract = service2Contract;
  }

  public BigDecimal getQty() {
    return qty;
  }

  public void setQty(BigDecimal qty) {
    this.qty = qty;
  }

}
