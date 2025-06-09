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

import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Bundle;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;

import java.util.List;
import java.util.Set;

public interface BundleService {

  String NAME = "BundleService";

  /**
   * Удаление Пакетов у которых нет документов исполнения. Если у Пакета есть сообщения либо вложения, он будет Аннулирован.
   *
   * @param bundleIds список ID Пакетов для удаления
   * @param usr       пользователь
   */
  void deleteEmptyBundles(List<Long> bundleIds, UserBase usr);

  /**
   * Объединение документов исполнения транспортировки в Пакет
   *
   * @param bundleId    ID Пакета, в который будут объеденины документы исполнения
   * @param documentIds список ID документов исполнения транспортировки для объединения
   * @param usr         пользователь
   */
  void combineTransportationDocumentsIntoBundle(Long bundleId, List<Long> documentIds, UserBase usr);

  /**
   * Выделение документа исполнения транспортировки из Пакета в отдельный новый Пакет.</br>
   * Будет выполнено, только если существующий Пакет объединяет несколько ДИ.
   *
   * @param documentId ID документов исполнения транспортировки, который будет исключен из Пакета
   * @param usr        пользователь
   */
  void removeTransportationDocumentFromBundle(Long documentId, UserBase usr);

  /**
   * Проверка необходимости аннулирования Пакета вместо удаления
   *
   * @param bundleId ID документа исполнения
   * @return TRUE - Пакет необходимо аннулировать, FALSE - Пакет можно удалить
   */
  boolean needObsoleteBundle(Long bundleId);

  void saveObjectMessageLink(ObjectMessage objectMessage, Set<BundleEntity> bundles);

  /**
   * Переопределение контекстных переходов Пакета. Используется для возможности переопределить в специфике.
   *
   * @param mef   MEF для определения колонки
   * @param refs  набор контекстных переходов для этой колонки
   * @param model модель, для которой переопределяется переход
   * @return true, если есть переопределение, false - если нет
   */
  boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs, Bundle model);

  /**
   * Перевести Пакет в статус Выполнен, если все документы исполнения Пакета в статусе Выполнен и Ставка согласована Пакета ДА
   *
   * @param bundleId ID Пакета
   * @param usr      пользователь
   */
  void completeBundle(Long bundleId, UserBase usr);

  /**
   * Перевести Пакет в статус Выполняется, если Пакет в статусе Выполнен и Ставка согласована Пакета НЕТ
   *
   * @param bundleId ID Пакета
   * @param usr      пользователь
   */
  void uncompleteBundle(Long bundleId, UserBase usr);

}
