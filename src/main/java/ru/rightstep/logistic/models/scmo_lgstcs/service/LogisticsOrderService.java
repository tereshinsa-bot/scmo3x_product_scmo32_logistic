package ru.rightstep.logistic.models.scmo_lgstcs.service;

import java.util.List;
import java.util.Map;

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
import ru.rightstep.scmo.storm.StormResult;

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

  /**
   * Создание структуры логистической заявки. Для создания используется рекурсивный обход по дереву ТСИ.
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void createJobBOM(Long logisticsorderId, UserBase usr);

  /**
   * Пересчет порядковых номеров тарных мест.
   *
   * @param logisticsorderId ID логистической заявки
   */
  void renumberPackages(Long logisticsorderId);

  /**
   * Проверка на соответствие грузоотправителя и грузополучателя между плечами и с исходными данными Заявки.
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  StormResult validateRoute(Long logisticsorderId, UserBase usr);

  /**
   * Создание эталонного маршрута на основе "маршрута" логистической заявки
   *
   * @param name             наименование эталонного маршрута
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void createStandardRoute(String name, Long logisticsorderId, UserBase usr);

  /**
   * Получение ID шага рабочего процесса по его наименованию
   *
   * @param logisticsorderId ID логистической заявки
   * @param workflowStepName наименование шага раобчего процесса, который хотим найти
   */
	Long getWorkflowStepId(Long logisticsorderId, String workflowStepName);

  /**
   * Получение ID шага рабочего процесса по ID статуса, который будет установлен
   *
   * @param logisticsorderId ID логистической заявки
   * @param toStatusId ID устаналиваемого статуса
   */
	Long getWorkflowStepId(Long logisticsorderId, Long toStatusId);

  /**
   * Получение мапы плеч заявок, привязанных к документу исполнения
   *
   * @param leverageDocumentId ID документа исполнения
   * @return мапа (LogisticsOrderId,список ID JobComponentLogisticEntity) 
   */
	Map<Long, List<Long>> getMapJobLeverageIdsByLeverageDocumentId(Long leverageDocumentId);

  /**
   * Получение списка ID логистических заявок, привязанных к документу исполнения
   *
   * @param leverageDocumentId ID документа исполнения
   */
	List<Long> getListLogisticsOrderIdsByLeverageDocumentIds(Long leverageDocumentId);

}
