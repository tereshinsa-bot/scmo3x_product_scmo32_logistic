package ru.rightstep.logistic.models.scmo_lgstcs.service;

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.storm.StormResult;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface LogisticsOrderService {

  String NAME = "LogisticsOrderService";

  /**
   * Планирование логистической заявки
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void planningLogisticsOrder(Long logisticsorderId, UserBase usr);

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
   * Разделение логистической заявки
   *
   * @param jobComponentLogisticId ID плеча логистической заявки (jobComponent). Первое из плеч, тарные места которых пойдут по разным маршрутам.
   * @param usr                    пользователь
   */
  void splitLogisticsOrder(Long jobComponentLogisticId, UserBase usr);

  /**
   * Разделение дочерней логистической заявки
   *
   * @param logisticsorderId ID дочерней логистической заявки
   * @param usr              пользователь
   */
  void splitChildLogisticsOrder(Long logisticsorderId, UserBase usr);

  /**
   * Отменить разделение логистической заявки
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  void cancelSplitLogisticsOrder(Long logisticsorderId, UserBase usr);

  /**
   * Переопределение MEF логистичекой заявки
   * (используется для переопределения в специфике, когда недостаточно AbstractStormExtension::overrideCols)
   *
   * @param mef   переопределяемая колонка
   * @param model модель логистической заявки
   */
  void overrideCol(MetaEntityField mef, LogisticsOrder model);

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
   * Получение ID шага рабочего процесса по ID статуса, который будет установлен.</br>
   * Будет выбран <b>первый</b> по orderNum шаг.
   *
   * @param logisticsorderId ID логистической заявки
   * @param toStatusId       ID устаналиваемого статуса
   * @return ID шага, <b>первого</b> по orderNum
   */
  Long getWorkflowStepId(Long logisticsorderId, Long toStatusId);

  /**
   * Получение ID шага рабочего процесса по ID статуса, который будет установлен.</br>
   * Будет выбран <b>последний</b> по orderNum шаг.
   *
   * @param logisticsorderId ID логистической заявки
   * @param toStatusId       ID устаналиваемого статуса
   * @return ID шага, <b>последнего</b> по orderNum
   */
  Long getLastWorkflowStepId(Long logisticsorderId, Long toStatusId);

  /**
   * Получение ID пройденного заявкой шага рабочего процесса по ID статуса, который будет установлен.</br>
   * Ищется по истории переходов: последний пройденный шаг, кроме текущего, чтобы откат шел тем же путем, что и вперед.
   *
   * @param logisticsorderId ID логистической заявки
   * @param toStatusId       ID устаналиваемого статуса
   * @return ID шага или <b>null</b>, если в истории переходов такого шага нет
   */
  Long getVisitedWorkflowStepId(Long logisticsorderId, Long toStatusId);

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
  List<Long> getListLogisticsOrderIdsByLeverageDocumentId(Long leverageDocumentId);

  /**
   * Изменение шага РП логистической заявки при утверждении всех плеч
   *
   * @param logisticsorderId ID логистической заявки
   */
  void changeWorkflowStepByLeveragesStatus(Long logisticsorderId);

  /**
   * Список id всех участников по логистическим заявкам, привязанных к документам исполнения Пакета
   *
   * @param bundleId          ID Пакета
   * @param logisticsOrderIds (опционально) список ID логистических заявок Пакета, которыми надо ограничиться
   * @return ID участников по логистическим заявкам, привязанных к документам исполнения Пакета
   */
  List<Long> getOrderMembersByBundle(Long bundleId, List<Long> logisticsOrderIds);

  /** Список id всех участников по логистическим заявкам, привязанных к документу исполнения*/
  List<Long> getOrderMembersByLeverageDocument(Long leverageDocumentId);

  /**
   * Список id всех исполнителей по логистическим заявкам, привязанных к документам исполнения Пакета
   *
   * @param bundleId          ID Пакета
   * @param logisticsOrderIds (опционально) список ID логистических заявок Пакета, которыми надо ограничиться
   * @return ID исполнителей по логистическим заявкам, привязанных к документам исполнения Пакета
   */
  List<Long> getOrderExecutorsByBundle(Long bundleId, List<Long> logisticsOrderIds);

  /** Список id всех исполнителей по логистическим заявкам, привязанных к документу исполнения*/
  List<Long> getOrderExecutorsByLeverageDocument(Long leverageDocumentId);

  /**
   * Список id всех заказчиков по логистическим заявкам, привязанных к документам исполнения Пакета
   *
   * @param bundleId          ID Пакета
   * @param logisticsOrderIds (опционально) список ID логистических заявок Пакета, которыми надо ограничиться
   * @return ID заказчиков по логистическим заявкам, привязанных к документам исполнения Пакета
   */
  List<Long> getOrderCustomersByBundle(Long bundleId, List<Long> logisticsOrderIds);

  /** Список id всех заказчиков по логистическим заявкам, привязанных к документу исполнения*/
  List<Long> getOrderCustomersByLeverageDocument(Long leverageDocumentId);

  /**
   * Список id всех плановиков по логистическим заявкам, привязанных к документам исполнения Пакета
   *
   * @param bundleId          ID Пакета
   * @param logisticsOrderIds (опционально) список ID логистических заявок Пакета, которыми надо ограничиться
   * @return ID плановиков по логистическим заявкам, привязанных к документам исполнения Пакета
   */
  List<Long> getOrderPlannersByBundle(Long bundleId, List<Long> logisticsOrderIds);

  /** Список id всех плановиков по логистическим заявкам, привязанных к документу исполнения*/
  List<Long> getOrderPlannersByLeverageDocument(Long leverageDocumentId);

  /** Список id всех участников по логистической заявки */
  List<Long> getOrderMembers(Long logisticsorderId);

  /** Список id всех исполнителей по заявке */
  List<Long> getOrderExecutors(Long logisticsorderId);

  /** id заказчика заявки */
  List<Long> getOrderCustomer(Long logisticsorderId);

  /** id плановика заявки */
  List<Long> getOrderPlanner(Long logisticsorderId);

  /** id руководителя заявки */
  List<Long> getOrderLeader(Long logisticsorderId);

  /** id контролера заявки */
  List<Long> getOrderController(Long logisticsorderId);

  /** id руководителей заказчика заявки */
  List<Long> getCustomerLeaders(Long logisticsorderId);

  /** id контролеров заказчика заявки */
  List<Long> getCustomerControllers(Long logisticsorderId);

  /** Список id участников по логистической заявки плеча */
  List<Long> getOrderMembersByLeverageLog(Long leverageLogId);

  /** Список id исполнителей по логистической заявки плеча */
  List<Long> getOrderExecutorsByLeverageLog(Long leverageLogId);

  /** id заказчика по логистической заявки плеча */
  List<Long> getOrderCustomerByLeverageLog(Long leverageLogId);

  /** id плановика по логистической заявки плеча */
  List<Long> getOrderPlannerByLeverageLog(Long leverageLogId);

  /** Получение списка именованных групп адресатов */
  List<UserGroupComplex> getUserGroups(List<ObjectUserGroup> beanGroupsDefinitions);

  void saveObjectMessageLink(ObjectMessage objectMessage, Set<LogisticsOrderEntity> setLogisticsOrderEntity);

  /**
   * Необходимость проверки Логистической заявки финансовым контролером рабочей группы Заказчика
   *
   * @param logisticsorderId ID логистической заявки
   * @return TRUE - требуется проверка финансовым контролером; FALSE - проверка не требуется
   */
  boolean needControllerReview(Long logisticsorderId);

  /**
   * Необходимость проверки Логистической заявки руководителем рабочей группы Заказчика
   *
   * @param logisticsorderId ID логистической заявки
   * @return TRUE - требуется проверка руководителем; FALSE - проверка не требуется
   */
  boolean needLeaderReview(Long logisticsorderId);

  /**
   * Попытка перевода логистической заявки в статус "Исполнена" или "Аннулирована"
   * при выполнении всех её плеч, с учётом актуального состояния заявки и её плеч
   *
   * @param logisticsOrderId ID логистической заявки
   * @return true - если действие завершено (успешный перевод, заявка уже закрыта или условия не выполнены);<br>
   * false - если требуется повторная попытка
   */
  boolean tryCompleteOrObsoleteLogisticsOrder(Long logisticsOrderId);

  /**
   * Перевод логистической заявки в статус "Исполнена" или "Аннулирована" с повторными
   * попытками при возникновении блокировки
   *
   * @param logisticsOrderId ID логистической заявки
   */
  void completeOrObsoleteLogisticsOrderWithRetry(Long logisticsOrderId);

}
