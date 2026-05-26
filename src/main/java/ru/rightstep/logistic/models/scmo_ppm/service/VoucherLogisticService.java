package ru.rightstep.logistic.models.scmo_ppm.service;

import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mlm.JobTimesheet;
import ru.rightstep.scmo.models.scmo_ppm.Voucher;

import java.time.LocalDateTime;
import java.util.List;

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

  /**
   * Удаление строк Акта в Пакете
   *
   * @param bundleId ID Пакета
   * @param usr      пользователь
   */
  void deleteBundleVoucherLines(Long bundleId, UserBase usr);

  /**
   * Расчет плановой даты оплаты Акта
   *
   * @param voucher       модель Акта
   * @param jobTimesheets рабочее время сотрудника ответственного за обработку документов
   * @return Плановая дата оплаты Акта
   */
  LocalDateTime calcPaymentDueDate(Voucher voucher, List<JobTimesheet> jobTimesheets);

  /**
   * Рабочее время сотрудника
   *
   * @param employeeId ID сотрудника
   * @return список часов рабочего времени сотрудника
   */
  List<JobTimesheet> getJobTimesheetsOfEmployee(Long employeeId);

  LocalDateTime calcDate(List<JobTimesheet> jobTimesheets, LocalDateTime fromDate, int workdays);
}
