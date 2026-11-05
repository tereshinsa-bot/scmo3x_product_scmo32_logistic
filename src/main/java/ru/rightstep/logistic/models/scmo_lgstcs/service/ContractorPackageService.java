package ru.rightstep.logistic.models.scmo_lgstcs.service;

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

import ru.rightstep.scmo.models.scmo_adm.UserBase;

import java.math.BigDecimal;

public interface ContractorPackageService {

  String NAME = "ContractorPackageService";
  String ERR_NO_SUPPLIER = "В логистической заявке отсутствует Поставщик";

  /**
   * Сохранение тарного места поставщика в реестр, если оно еще не сохранено
   *
   * @param supplierId  ID поставщика
   * @param containerId ID типа тары
   * @param dimLength   длина (мм)
   * @param dimWidth    ширина (мм)
   * @param dimHeight   высота (мм)
   */
  void saveIfNotExists(Long supplierId, Long containerId, BigDecimal dimLength, BigDecimal dimWidth, BigDecimal dimHeight);
}
