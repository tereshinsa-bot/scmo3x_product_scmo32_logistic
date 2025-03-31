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

import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_pdm.LogisticLeverage;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;

public interface IRouteRevisionServiceLogistic {

  /**
   * Поиск Route "эталонного маршрута") по атрибутам RouteRevision:
   * name, shipper_id, shipper_address_id, receiver_id, receiver_address_id, logisticOrderType_id.<br>
   * Если такой ревизии нет, то создается новая ТМЦ с технологическим маршрутом типа "Логистический маршрут".
   *
   * @param routeRevision эталонный маршрут (ревизия маршрута)
   * @param usr           пользователь
   * @return ID найденного/созданного маршрута ТМЦ
   */
  Long findOrCreateRoute(RouteRevisionLog routeRevision, UserBase usr);

  /**
   * Валидация эталонного маршрута
   *
   * @param routeRevision модель эталонного маршрута
   */
  void validateStandardRoute(RouteRevisionLog routeRevision);

  /**
   * Валидация плеч эталонного маршрута
   *
   * @param routeRevision модель эталонного маршрута
   * @param usr           пользователь
   */
  void validateStandardRouteLeverages(RouteRevisionLog routeRevision, UserBase usr);

  /**
   * Получение логистической площадки по умолчанию
   *
   * @return сущность Площадки
   */
  SiteEntity getLogisticSite();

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
   * Копирование плеч эталонного маршрута в другой эталонный маршрут
   *
   * @param frRtRevisionId ID эталонного маршрута ОТКУДА
   * @param toRtRevisionId ID эталонного маршрута КУДА
   * @param usr            пользователь
   */
  void copyLeverages(Long frRtRevisionId, Long toRtRevisionId, UserBase usr);

  /**
   * Вычисление обозначения ТМЦ плеча по его атрибутам
   *
   * @param item ТМЦ
   * @return вычисленное значение name
   */
  String calcLeverageName(ItemLog item);

}
