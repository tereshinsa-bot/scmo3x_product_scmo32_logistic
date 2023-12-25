package ru.rightstep.logistic.models.scmo_pdm.service;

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

import ru.rightstep.logistic.models.scmo_pdm.LogisticLeverage;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;

public interface IRouteRevisionServiceLogistic {

  /**
   * Поиск Route по атрибутам RouteRevision ("эталонного маршрута") shipper_id, shipper_address_id, receiver_id, receiver_address_id, logisticOrderType_id.
   *
   * @param routeRevision эталонный маршрут (ревизия маршрута)
   * @return ID маршрута ТМЦ
   */
  Long findRoute(RouteRevisionLog routeRevision);

  /**
   * Поиск Route по атрибутам RouteRevision ("эталонного маршрута"): shipper_id, shipper_address_id, receiver_id, receiver_address_id, logisticOrderType_id.
   * Если такой ревизии нет, то создается новая ТМЦ с технологическим маршрутом типа "Логистический маршрут".
   *
   * @param routeRevision эталонный маршрут (ревизия маршрута)
   * @param usr           пользователь
   * @return ID найденного/созданного маршрута ТМЦ
   */
  Long findOrCreateRoute(RouteRevisionLog routeRevision, UserBase usr);

  /**
   * Создание захода и ограничения ревизии "эталонного маршрута"/"плеча маршрута"
   *
   * @param routeRevision ревизия "эталонного маршрута"/"плеча маршрута"
   * @param usr           пользователь
   */
  void createStepAndRestriction(RouteRevisionLog routeRevision, UserBase usr);

  /**
   * Создание плеча эталонного маршрута
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   * @return ID созданной ревизии (плеча эталонного маршрута)
   */
  Long createLeverage(LogisticLeverage leverage, UserBase usr);

  /**
   * Обновление/создание плеча эталонного маршрута.<br>
   * Если изменились ключевые атрибуты (shipper_id, shipper_address_id, receiver_id, receiver_address_id, logisticOrderType_id),
   * то вместо исходного будет создано новое плечо.
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   * @return ID измененной/созданной ревизии (плеча эталонного маршрута)
   */
  Long updateLeverage(LogisticLeverage leverage, UserBase usr);

  /**
   * Удаление плеча эталонного маршрута
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   */
  void deleteLeverage(LogisticLeverage leverage, UserBase usr);

  /**
   * Удаление плеч эталонного маршрута
   *
   * @param routeRevisionId ID эталонного маршрута (ревизии)
   * @param usr             пользователь
   */
  void deleteLeverages(Long routeRevisionId, UserBase usr);

  /**
   * Удаление ТМЦ эталонного маршрута.
   *
   * @param routeRevision ревизия "эталонного маршрута"
   * @param usr           пользователь
   */
  void deleteStandardRouteItem(RouteRevisionLog routeRevision, UserBase usr);

}
