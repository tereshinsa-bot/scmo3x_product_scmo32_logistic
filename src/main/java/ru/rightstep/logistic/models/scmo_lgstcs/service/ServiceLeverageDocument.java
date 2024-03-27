package ru.rightstep.logistic.models.scmo_lgstcs.service;

/*-
 * #%L
 * RightStep Core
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

public interface ServiceLeverageDocument {

  String NAME = "ServiceLeverageDocument";

  /**
   * Перенос данных тарных мест для документа исполнения
   *
   * @param logisticsorderId ID логистической заявки откуда переносить
   * @param documentId       ID Документа исполнения куда переносить
   * @param usr              пользователь
   */
  void updatePackageFromOrder(Long logisticsorderId, Long documentId, UserBase usr);

  /**
   * Уведомление заказчика. Создание комментария по каждой из заявок, плечи которых входят в ДИ.
   *
   * @param documentId       ID Документа исполнения
   * @param usr              пользователь
   */
  void messageToCustomer(Long documentId, UserBase usr);

}
