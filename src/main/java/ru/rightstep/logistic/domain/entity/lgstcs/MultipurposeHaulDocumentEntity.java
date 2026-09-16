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

import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** Документ исполнения универсального плеча */
@Entity
@DiscriminatorValue(LeverageDocument.DOCUMENT_TYPE.CONST.MH)
public class MultipurposeHaulDocumentEntity extends LeverageDocumentEntity {

  @Override
  protected void doPrePersist() {
    super.doPrePersist();
    setDocumentType(LeverageDocument.DOCUMENT_TYPE.MH);
  }
}
