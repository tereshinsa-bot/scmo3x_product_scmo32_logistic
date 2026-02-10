package ru.rightstep.logistic.models.scmo_jm.service;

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

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLog;
import ru.rightstep.logistic.models.scmo_jm.StoringLog;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocumentLine;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocumentLine;
import ru.rightstep.scmo.domain.entity.mdm.TransportationTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;

import java.math.BigDecimal;
import java.util.List;

public interface JobLeverageService {

  /**
   * Создание плеча логистической заявки
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   * @return ID созданной ревизии (плеча эталонного маршрута)
   */
  Long createLeverage(JobLeverage leverage, UserBase usr);

  /**
   * Удаление плеча логистической заявки
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   */
  void deleteLeverage(JobLeverage leverage, UserBase usr);

  /**
   * Поиск первой попавшейся аннулированной дочерней заявки. Будет создана, если не найдётся.
   *
   * @param logisticsorderId ID логистической заявки
   * @param usr              пользователь
   */
  LogisticsOrderEntity findOrCreateArchiveLogisticsOrder(Long logisticsorderId, UserBase usr);

  /**
   * Обновление/создание плеча логистической заявки.<br>
   * Если изменились ключевые атрибуты (shipper_id, shipper_address_id, receiver_id, receiver_address_id, logisticOrderType_id),
   * то вместо исходного будет создано новое плечо.
   *
   * @param leverage модель плеча
   * @param usr      пользователь
   * @return ID измененной/созданной ревизии (плеча эталонного маршрута)
   */
  Long updateLeverage(JobLeverage leverage, UserBase usr);

  /**
   * Создание документов исполнения транспортировки
   *
   * @param models список моделей (Журнал транспортировок)
   * @param usr    пользователь
   */
  void createTransportationDocuments(List<TransportationLog> models, UserBase usr);

  /**
   * Консолидация документов исполнения транспортировки
   *
   * @param documentId  ID базового документа исполнения, на основе которого будет выполнена консолидация
   * @param documentIds список ID документов исполнения транспортировки для консолидации
   * @param usr         пользователь
   */
  void consolidateTransportationDocuments(Long documentId, List<Long> documentIds, UserBase usr);

  /**
   * Перенести строки документов исполнения (ДИ) транспортировки в новый ДИ без консолидации
   *
   * @param lines       список строк ДИ транспортировки
   * @param usr         пользователь
   * @param consolidate TRUE консолидировать строки в общий документ, FALSE не консолидировать
   */
  void moveTransportationDocumentLinesToNewDoc(List<TransportationDocumentLine> lines, UserBase usr, boolean consolidate);

  /**
   * Создание документа исполнения универсального плеча
   *
   * @param model  модель Журнала универсальных плеч
   * @param usr    пользователь
   */
  void createMultipurposeHaulDocument(MultipurposeHaulLog model, UserBase usr);

  /**
   * Создание документов исполнения универсальных плеч с консолидацией
   *
   * @param models список моделей (Журнал универсальных плеч)
   * @param usr    пользователь
   */
  void createMultipurposeHaulDocuments(List<MultipurposeHaulLog> models, UserBase usr);

  /**
   * Консолидация документов исполнения универсальных плеч
   *
   * @param documentId  ID базового документа исполнения, на основе которого будет выполнена консолидация
   * @param documentIds список ID документов исполнения универсальных плеч для консолидации
   * @param usr         пользователь
   */
  void consolidateMultipurposeHaulDocuments(Long documentId, List<Long> documentIds, UserBase usr);

  /**
   * Перенести строки документов исполнения (ДИ) универсальных плеч в новый ДИ
   *
   * @param lines список строк документов исполнения (ДИ) универсальных плеч
   * @param usr   пользователь
   */
  void moveMultipurposeHaulDocumentLinesToNewDoc(List<MultipurposeHaulDocumentLine> lines, UserBase usr);

  /**
   * Перевод плеч хранения в статус "Утвержден"
   *
   * @param models список моделей (Журнал хранения)
   * @param usr    пользователь
   */
  void setStoringLeveragesToApprovedStatus(List<StoringLog> models, UserBase usr);

  /**
   * Создание документов исполнения поступления на СВХ из ДИ транспортировки
   *
   * @param fromDocumentId ID документа исполнения транспортировки
   * @param usr            пользователь
   */
  void createStoringDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr);

  /**
   * Удаление документов исполнения поступления на СВХ связанных с ДИ транспортировки
   *
   * @param fromDocumentId ID документа исполнения транспортировки
   * @param usr            пользователь
   */
  void deleteStoringDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr);

  /**
   * Консолидация дочерних документов исполнения хранения
   *
   * @param parentDocumentId ID базового родительского документа исполнения. В его дочерние ДИ хранения будут сконсолидированы другие дочерние документы.
   * @param parentDocIds     список ID родительских по отношению к ДИ хранения документов исполнения. Консолидация будет выполняться для их дочерних документов хранения.
   * @param usr              пользователь
   */
  void consolidateChildStoringDocuments(Long parentDocumentId, List<Long> parentDocIds, UserBase usr);

  /**
   * Консолидация документов исполнения хранения
   *
   * @param documentId  ID базового документа исполнения, на основе которого будет выполнена консолидация
   * @param documentIds список ID документов исполнения хранения для консолидации
   * @param usr         пользователь
   */
  void consolidateStoringDocuments(Long documentId, List<Long> documentIds, UserBase usr);

  /**
   * Создание документов исполнения отгрузки с СВХ из ДИ транспортировки
   *
   * @param fromDocumentId ID документа исполнения транспортировки
   * @param usr            пользователь
   */
  void createShipmentDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr);

  /**
   * Консолидация дочерних документов исполнения отгрузки
   *
   * @param parentDocumentId ID базового родительского документа исполнения. В его дочерние ДИ отгрузки будут сконсолидированы другие дочерние документы.
   * @param parentDocIds     список ID родительских по отношению к ДИ отгрузки документов исполнения. Консолидация будет выполняться для их дочерних документов отгрузки.
   * @param usr              пользователь
   */
  void consolidateChildShipmentDocuments(Long parentDocumentId, List<Long> parentDocIds, UserBase usr);

  /**
   * Консолидация документов исполнения отгрузки
   *
   * @param documentId  ID базового документа исполнения, на основе которого будет выполнена консолидация
   * @param documentIds список ID документов исполнения отгрузки для консолидации
   * @param usr         пользователь
   */
  void consolidateShipmentDocuments(Long documentId, List<Long> documentIds, UserBase usr);

  /**
   * Удаление документов исполнения отгрузки с СВХ связанных с ДИ транспортировки
   *
   * @param fromDocumentId ID документа исполнения транспортировки
   * @param usr            пользователь
   */
  void deleteShipmentDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr);

  /**
   * Возвращает публикатор (контекстный переход на детальную карточку) по типу плеча
   *
   * @param leverageType тип плеча
   * @param leverageId   id плеча (Id JobComponent)
   * @return mef
   */
  MetaEntityRef getPublicator(ServiceType.LEVERAGE_TYPE leverageType, Long leverageId);

  /**
   * Поиск и добавление найденного контекстного перехода согласно типу и id плеча
   *
   * @param leverageId    id плеча (Id JobComponent)
   * @param leverageType  строка типа плеча
   * @param refs          лист контекстных переходов
   * @param fromClassName имя класса откуда вызывался метод, для отлавливания классов в которых не определен тип плеча (Временный)
   */
  void findAndAddMetaEntityRef(Long leverageId, String leverageType, List<MetaEntityRef> refs, String fromClassName);

  /**
   * Проверка превышения установленных для Вида транспорта показателей объема или веса
   *
   * @param transportationType  проверяемый Вид транспорта
   * @param packsVolume         суммарный показатель объема тарных мест
   * @param packsGrossWeight    суммарный показатель веса тарных мест
   */
  String checkVolumeAndGrossWeightExceed(TransportationTypeEntity transportationType, BigDecimal packsVolume, BigDecimal packsGrossWeight);

  /**
   * Отправка сообщения о назначении ответственным за плечо заявки
   *
   * @param leverageId   id плеча (Id JobComponent)
   * @param oldForemanId предыдущий ответственный
   * @param newForemanId новый ответственный
   * @param usr          пользователь
   */
  void messageToForeman(Long leverageId, Long oldForemanId, Long newForemanId, UserBase usr);

}
