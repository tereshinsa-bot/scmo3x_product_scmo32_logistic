package ru.rightstep.logistic.models.scmo_ppm.service;

import ru.rightstep.scmo.models.scmo_adm.UserBase;

/**
 * Интерфейс для работы с Актами (модуль "Логистика")
 */
public interface VoucherLogisticService {

  /**
   * Создание либо обновление строк Акта для документа исполнения универсального плеча (ДИ)
   *
   * @param documentId ID ДИ
   * @param usr        пользователь
   */
  void syncMultipurposeHaulDocumentVoucherLines(Long documentId, UserBase usr);

  /**
   * Создание либо обновление строк Акта для Пакета
   *
   * @param bundleId ID Пакета
   * @param usr      пользователь
   */
  void syncBundleVoucherLines(Long bundleId, UserBase usr);

}
