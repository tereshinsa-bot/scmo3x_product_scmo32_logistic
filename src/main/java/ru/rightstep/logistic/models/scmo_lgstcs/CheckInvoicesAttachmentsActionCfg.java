package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.CheckInvoicesAttachmentsActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

import java.math.BigDecimal;

/** Конфигурация действия "Проверка типа вложений к накладным Заявки" */
@StormLang(ru = "Конфигурация действия \"Проверка типа вложений к накладным Заявки\"", en = "\"Checking the type of attachments of logistics order invoices\" action config")
public class CheckInvoicesAttachmentsActionCfg extends ActionAbstract<CheckInvoicesAttachmentsActionCfgEntity> {

  @StormColumn(orderNum = 10)
  @StormLang(ru = "Сумма в рублях с НДС", en = "Amount in basic currency with tax")
  @StormValidator(screenRequired = true)
  public BigDecimal totalAmountBasicCurrency = BigDecimal.ZERO;

}
