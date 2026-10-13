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

import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;

import java.util.List;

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

  /**
   * Поиск и добавление найденного контекстного перехода на детальную карточку документа исполнения согласно типу и id документа
   *
   * @param documentId   id документа исполнения
   * @param documentType строка типа документа
   * @param refs         лист контекстных переходов
   */
  void findAndAddMetaEntityRef(Long documentId, String documentType, List<MetaEntityRef> refs);

  /**
   * Поиск и добавление найденного контекстного перехода на детальную карточку документа исполнения согласно типу и id плеча
   *
   * @param leverageId id плеча (Id JobComponent)
   * @param refs       лист контекстных переходов
   */
  void findAndAddMetaEntityRefByLeverage(Long leverageId, List<MetaEntityRef> refs);

  /**
   * Возвращает публикатор (контекстный переход на детальную карточку документа исполнения) по типу документа
   *
   * @param documentType тип документа
   * @param documentId   id документа исполнения
   * @return mef
   */
  MetaEntityRef getPublicator(LeverageDocument.DOCUMENT_TYPE documentType, Long documentId);

  /**
   * Расчет срока исполнения Документа исполнения в днях
   *
   * @param documentId ID Документа исполнения
   * @return срок исполнения ДИ в днях
   */
  Integer calcExecutionTime(Long documentId);

  /**
   * Пересчет значений атрибутов Грузоотправителя и Грузополучателя в документе исполнения транспортировки.<BR>
   * Для каждого атрибута проверяется значение этого атрибута во всех плечах ДИ.
   * Если одинаковые, то проставлется это значение, иначе NULL.
   *
   * @param documentId ID Документа исполнения транспортировки
   * @param usr        пользователь
   */
  void updateShipperAndReceiverByLines(Long documentId, UserBase usr);

  /**
   * Получение ID шага рабочего процесса по ID статуса, который будет установлен
   *
   * @param documentId ID логистической заявки
   * @param toStatusId ID устанавливаемого статуса
   * @return ID шага рабочего процесса документа исполнения
   */
  Long getWorkflowStepId(Long documentId, Long toStatusId);

  /**
   * Пересчет номеров строк ДИ
   *
   * @param documentId ID Документа исполнения
   * @param usr        пользователь
   */
  void recalcLineNumbers(Long documentId, UserBase usr);

  /**
   * Переопределение контекстных переходов документа исполнения. Используется для возможности переопределить в специфике.
   *
   * @param mef   MEF для определения колонки
   * @param refs  набор контекстных переходов для этой колонки
   * @param model модель, для которой переопределяется переход
   * @return true, если есть переопределение, false - если нет
   */
  <T extends LeverageDocument> boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs, T model);

  /**
   * Распределение стоимости логистических услуг в Документах исполнения (ДИ) и Пакетах на тарные места.</br>
   * Распределяются общие суммы услуг Пакета (основная и в базовой валюте) на тарные места всех ДИ Пакета пропорционально весу тарных мест.</br>
   * Если у ДИ есть свои услуги, то их итоговая стоимость распределяется на тарные места этого ДИ и добавляется к распределению стоимости услуг из Пакета.
   *
   * @param bundleId   пакет
   * @param documentId документ исполнения
   * @param usr        пользователь
   */
  void allocateServicesAmountByPackage(Long bundleId, Long documentId, UserBase usr);

  /**
   * Действие "Расчет стоимости услуг по тарным местам" Пакета или ДИ транспортировки.
   * Специфика может переопределить, чтобы выполнить свои расчеты до распределения стоимости услуг.
   *
   * @param bundleId   пакет
   * @param documentId документ исполнения
   * @param usr        пользователь
   */
  void allocateServicesAmountByPackageAction(Long bundleId, Long documentId, UserBase usr);

}
