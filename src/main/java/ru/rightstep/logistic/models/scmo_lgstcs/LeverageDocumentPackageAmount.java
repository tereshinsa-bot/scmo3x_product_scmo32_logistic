package ru.rightstep.logistic.models.scmo_lgstcs;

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

import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.scmo.models.scmo_mdm.ServiceTypeForVoucher;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

import java.math.BigDecimal;

@StormLang(ru = "Стоимость услуг с НДС для тарных мест", en = "Services amount for document packages")
@StormEntityConfig(disableSave = true, disableCopy = true, disableCreate = true, disableDelete = true, disableEdit = true, disableBulkUpdate = true)
public class LeverageDocumentPackageAmount extends StormEntityJPA<LeverageDocumentPackageAmountEntity> {

  @StormColumn(orderNum = 10, useOnEdit = false, showOnTable = false)
  @StormEntityRef(lazyLinkTo = LeverageDocumentPackage.class)
  @StormLang(ru = "Тарное место документа исполнения", en = "Document package")
  public Long documentPackage_id;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ServiceTypeForVoucher.class)
  @StormLang(ru = "Вид услуги для Актов", en = "Service type for Vouchers")
  public Long serviceTypeForVoucher_id;

  @StormColumn(orderNum = 30, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  public BigDecimal totalServicesAmountBasicCurrency;

  @StormColumn(orderNum = 40, useOnEdit = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  public BigDecimal totalServicesAmount;

}
