package ru.rightstep.logistic.models.scmo_lgstcs.service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface LogisticsOrderInvoiceService {

  String NAME = "LogisticsOrderInvoiceService";

  /**
   * Расчет суммы в рублях по курсу на указанную дату
   *
   * @param amount         сумма в валюте
   * @param currencyId     ID валюты
   * @param date           дата, на которую происходит конвертация
   * @param currencyBaseId ID базовой валюты (опционально)
   * @return Сумма в рублях
   */
  BigDecimal getAmountBasicCurrency(BigDecimal amount, Long currencyId, LocalDateTime date, Long currencyBaseId);

  /**
   * Получение суммарной стоимости груза в рублях по всем Товарным накладным/инвойсам логиситической заявки
   *
   * @param logisticsOrderId ID логистической заявки
   * @param currencyBaseId   ID базовой валюты (опционально)
   * @return Общая сумма в рублях по всем Товарным накладным/инвойсам заявки
   */
  BigDecimal getSumAmountBasicCurrencyByOrder(Long logisticsOrderId, Long currencyBaseId);

  /**
   * Получение суммарной стоимости груза в рублях с НДС по всем Товарным накладным/инвойсам логиситической заявки
   *
   * @param logisticsOrderId ID логистической заявки
   * @param currencyBaseId   ID базовой валюты (опционально)
   * @return Общая сумма в рублях по всем Товарным накладным/инвойсам заявки
   */
  BigDecimal getSumTotalAmountBasicCurrencyByOrder(Long logisticsOrderId, Long currencyBaseId);

  /**
   * Получение общей суммы в рублях по всем Товарным накладным/инвойсам в разрезе документов исполнения
   *
   * @param documnentIds   список ID документов исполнения
   * @param currencyBaseId ID базовой валюты (опционально)
   * @return карта Документ исполнения, Сумма в рублях по всем Товарным накладным/инвойсам
   */
  Map<Long, BigDecimal> getSumAmountBasicCurrencyByDocument(List<Long> documnentIds, Long currencyBaseId);

  /**
   * Получение Товарных накладных/инвойсов в разрезе логиситических заявок
   *
   * @param logisticsOrderIds список ID логистических заявок
   * @param em                EntityManager
   * @return карта Логиситическая заявка, список Товарных накладных/инвойсов
   */
  Map<Long, List<LogisticsOrderInvoiceEntity>> getInvoiceByLogisticsOrderMap(List<Long> logisticsOrderIds, EntityManager em);

}
