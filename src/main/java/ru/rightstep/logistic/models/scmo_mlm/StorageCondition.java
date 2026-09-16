package ru.rightstep.logistic.models.scmo_mlm;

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

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.mlm.StorageConditionEntity;
import ru.rightstep.scmo.components.services.IScmoCommonService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@StormCachedEntity
@StormLang(ru = "Условия хранения", en = "Storage conditions")
public class StorageCondition extends StormEntityJPA<StorageConditionEntity> {

  private final static String ERR_PERIOD_CROSSING = "The period overlaps with the existing one.";

  private final static String DATEFROMTO =
    "function (x,o,oo) { return isNaN(Date.parse(x.dateFrom)) || isNaN(Date.parse(x.dateTo)) || (Date.parse(x.dateTo) - Date.parse(x.dateFrom)) >= 0 " +
      "? true : \"@{Date from <= Date to_@@_ДАТА С должна быть меньше или равна ДАТЕ ПО}@\";}";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_PERIOD_CROSSING, "Указанный период пересекается с уже существующим.");
  }


  @StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Склад", en = "Warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  @StormValidator(screenRequired = true)
  public Long stockNode_id;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATE)
  )
  @StormLang(ru = "Дата с", en = "Date from")
  @StormValidator(js = DATEFROMTO)
  public LocalDateTime dateFrom;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATE)
  )
  @StormLang(ru = "Дата по", en = "Date to")
  @StormValidator(js = DATEFROMTO)
  public LocalDateTime dateTo;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Нормативный срок хранения", en = "Standard days")
  @StormValidator(screenRequired = true, valGE = 0)
  public Integer standardDays = 0;

  @StormColumn(orderNum = 50, useOnTable = false, useOnCopy = true, useOnCreate = true, isPersisted = false)
  @StormLang(ru = "Перезаписать периоды", en = "Rewrite periods")
  @StormValidator(screenRequired = true)
  public Boolean rewritePeriods = false;


  @Override
  public void validateBeforeSave(StorageConditionEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (this.rewritePeriods) {
      IScmoCommonService scmoCommonService = appContext.getBean(IScmoCommonService.class);
      List<StorageConditionEntity> existingElements = em
        .createQuery("select e from StorageConditionEntity e where e.stockNode.id = :stockNodeId", StorageConditionEntity.class)
        .setParameter("stockNodeId", this.stockNode_id)
        .getResultList();
      scmoCommonService.checkInterCrossing(this.dateFrom, this.dateTo, existingElements, ChronoUnit.DAYS);
    } else {
      List<StorageCondition> storageConditions = asList(StorageCondition.class, null, "",
        new Search().eqUnquoted("stockNode_id", this.stockNode_id));
      for (StorageCondition condition : storageConditions) {
        if (condition.id.equals(this.id)) {
          continue;
        }
        LocalDate otherDateFrom = condition.getLocalDateFrom();
        LocalDate thisDateFrom = this.getLocalDateFrom();
        LocalDate otherDateTo = condition.getLocalDateTo();
        LocalDate thisDateTo = this.getLocalDateTo();
        if (!(thisDateFrom.isAfter(otherDateTo) || thisDateTo.isBefore(otherDateFrom))) {
          throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
            ERR_PERIOD_CROSSING, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()).getLastMessage());
        }
      }
    }
  }

  @JsonIgnore
  private LocalDate getLocalDateFrom() {
    return this.dateFrom == null ? LocalDate.MIN : this.dateFrom.toLocalDate();
  }

  @JsonIgnore
  private LocalDate getLocalDateTo() {
    return this.dateTo == null ? LocalDate.MAX : this.dateTo.toLocalDate();
  }

}
