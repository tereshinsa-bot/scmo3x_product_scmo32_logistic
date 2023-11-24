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

public interface LogisticsOrderService {

  String NAME = "LogisticsOrderService";

  /**
   * Обновление "маршрута" в логистической заявке
   *
   * @param logisticsorderId ID логистической заявки
   * @param routerevisionId  ID ревизии маршрута для сахранения в заявке
   * @param usr              пользователь
   */
  void updateRouteRevision(Long logisticsorderId, Long routerevisionId, UserBase usr);

  /**
   * Обновление "страхования" в логистической заявке
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void updateInsurance(Long logisticsorderId, UserBase usr);

  //TODO перенести метод в JobComponentLogisticService
  /**
   * Удаление всей структуры логистической заявки
   *
   * @param logisticsorderId ID логистической заявки
   */
  void deleteJobComponents(Long logisticsorderId) throws Exception;

  /**
   * Создание структуры логистической заявки. Для создания используется рекурсивный обход по дереву ТСИ.
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void createJobBOM(Long logisticsorderId, UserBase usr);
}
