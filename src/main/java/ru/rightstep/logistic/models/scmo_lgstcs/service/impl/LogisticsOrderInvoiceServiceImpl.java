package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service(LogisticsOrderInvoiceService.NAME)
public class LogisticsOrderInvoiceServiceImpl extends ServiceCommon implements LogisticsOrderInvoiceService {

  @Autowired
  private LogisticsOrderInvoiceService self;

  @Autowired
  private ExchangeRatesService exchRatesService;


  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public BigDecimal getAmountBasicCurrency(BigDecimal amount, Long currencyId, LocalDateTime date, Long currencyBaseId) {
    if (amount == null || currencyId == null) {
      return null;
    }
    BigDecimal amountBasicCurrency = amount;
    Long currBaseId = currencyBaseId == null ? getCurrencyBaseId() : currencyBaseId;
    if (!Objects.equals(currencyId, currBaseId)) {
      ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currencyId, date);
      if (exchangeRate != null) {
        BigDecimal ratio = exchangeRate.getRatio() != null ? BigDecimal.valueOf(exchangeRate.getRatio()) : BigDecimal.ONE;
        BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
        int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
          ? exchangeRate.getCurrencybase().getPlacesStore() : 2;
        amountBasicCurrency = exchangeRateValue != null
          ? amount.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP) : null;
      }
    }
    return amountBasicCurrency == null ? amountBasicCurrency : amountBasicCurrency.setScale(2, RoundingMode.HALF_UP);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public BigDecimal getSumAmountBasicCurrencyByOrder(Long logisticsOrderId, Long currencyBaseId) {
    BigDecimal sumAmountBasicCurrency = BigDecimal.ZERO;
    if (ScmoTools.isEmptyId(logisticsOrderId)) {
      return sumAmountBasicCurrency;
    }
    sumAmountBasicCurrency = self.getInvoiceByLogisticsOrderMap(Arrays.asList(logisticsOrderId), entityManager)
      .values().stream()
      .flatMap(List::stream)
      .filter(invoice -> invoice.getCurrency() != null)
      .map(invoice ->
        self.getAmountBasicCurrency(invoice.getAmount(), invoice.getCurrency().getId(), invoice.getDateDocument(), currencyBaseId))
      .filter(Objects::nonNull)
      .reduce(BigDecimal.ZERO, BigDecimal::add);
    return sumAmountBasicCurrency.setScale(2, RoundingMode.HALF_UP);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public BigDecimal getSumTotalAmountBasicCurrencyByOrder(Long logisticsOrderId, Long currencyBaseId) {
    BigDecimal sumAmountBasicCurrency = BigDecimal.ZERO;
    if (ScmoTools.isEmptyId(logisticsOrderId)) {
      return sumAmountBasicCurrency;
    }
    sumAmountBasicCurrency = self.getInvoiceByLogisticsOrderMap(Arrays.asList(logisticsOrderId), entityManager)
      .values().stream()
      .flatMap(List::stream)
      .filter(invoice -> invoice.getCurrency() != null)
      .map(invoice ->
        self.getAmountBasicCurrency(invoice.getTotalAmount(), invoice.getCurrency().getId(), invoice.getDateDocument(), currencyBaseId))
      .filter(Objects::nonNull)
      .reduce(BigDecimal.ZERO, BigDecimal::add);
    return sumAmountBasicCurrency.setScale(2, RoundingMode.HALF_UP);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public Map<Long, BigDecimal> getSumAmountBasicCurrencyByDocument(List<Long> documnentIds, Long currencyBaseId) {
    HashMap<Long, BigDecimal> ret = new HashMap<>();
    if (documnentIds == null || documnentIds.isEmpty()) {
      return ret;
    }
    Map<Long, List<Long>> loMap = documnentIds.stream()
      .map(id -> entityManager.find(LeverageDocumentEntity.class, id)).filter(Objects::nonNull)
      .filter(doc -> !doc.getLogisticsOrders().isEmpty())
      .collect(Collectors.toMap(EntityBase::getId,
        doc -> doc.getLogisticsOrders().stream().map(EntityBase::getId).collect(Collectors.toList())));
    List<Long> loIds = loMap.values().stream().flatMap(List::stream).distinct().collect(Collectors.toList());
    if (loIds.isEmpty()) {
      return ret;
    }
    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = self.getInvoiceByLogisticsOrderMap(loIds, entityManager);
    for (Long id : documnentIds) {
      BigDecimal sumAmountBasicCurrency = BigDecimal.ZERO;
      if (!invoiceMap.isEmpty() && loMap.containsKey(id)) {
        List<Long> orderIds = loMap.get(id);
        sumAmountBasicCurrency = invoiceMap.entrySet().stream()
          .filter(entry -> orderIds.contains(entry.getKey()))
          .flatMap(entry -> entry.getValue().stream())
          .filter(invoice -> invoice.getCurrency() != null)
          .map(invoice ->
            self.getAmountBasicCurrency(invoice.getAmount(), invoice.getCurrency().getId(), invoice.getDateDocument(), currencyBaseId))
          .filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
      }
      ret.put(id, sumAmountBasicCurrency);
    }
    return ret;
  }

  @Override
  public Map<Long, List<LogisticsOrderInvoiceEntity>> getInvoiceByLogisticsOrderMap(List<Long> logisticsOrderIds, EntityManager em) {
    if (logisticsOrderIds == null || logisticsOrderIds.isEmpty()) {
      return new HashMap<>();
    }
    return em
      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
      .setParameter("ids", logisticsOrderIds)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));
  }

  private Long getCurrencyBaseId() {
    Long ret = SystemParams.obtainRO().currency_id;
    return ret;
  }

}
