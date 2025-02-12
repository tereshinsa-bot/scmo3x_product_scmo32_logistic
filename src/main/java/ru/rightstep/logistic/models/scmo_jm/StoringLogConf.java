package ru.rightstep.logistic.models.scmo_jm;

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

import ru.rightstep.logistic.domain.entity.jm.StoringLogConfEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ShipmentDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.domain.entity.mdm.ClassifierEntityCodes;
import ru.rightstep.scmo.models.scmo_amm.AbstractReportConf;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormFieldGroupDef(fieldGroupName = "StoringLog", ru = "Журнал Хранения")
@StormFieldGroupDef(fieldGroupName = "StoringDocs", ru = "Поступления на СВХ")
@StormFieldGroupDef(fieldGroupName = "InStorage", ru = "На хранении")
@StormFieldGroupDef(fieldGroupName = "ShipmentDocs", ru = "Отгрузки с СВХ")
@StormLang(ru = "Журнал Хранения. Конфигурация", en = "Storing log. Preset")
@StormEntityConfig(liteLoadMode = true)
public class StoringLogConf extends AbstractReportConf<StoringLogConfEntity> {

  public enum STATUS_MODE {
    @StormLang(en = "Active", ru = "Активные")
    TO_LAUNCH,
    @StormLang(en = "Overdue active", ru = "Просроченные активные")
    OVERDUE_ACTIVE,
    @StormLang(en = "All", ru = "Все")
    ALL
  }

  @StormColumn(orderNum = 10, useOnCreate = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Период с", en = "Period from")
  @StormValidator(js = DATE_VALIDATOR_PERIOD_FROM_TO)
  @StormJPA("periodFrom")
  public LocalDateTime period_from;

  @StormColumn(orderNum = 20, useOnCreate = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Период по", en = "Period to")
  @StormValidator(js = DATE_VALIDATOR_PERIOD_FROM_TO)
  @StormJPA("periodTo")
  public LocalDateTime period_to;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Хранитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(orderNum = 60, useOnCreate = true, widgetType = StormColumn.widget.select)
  @StormLang(ru = "Отображать", en = "Show")
  @StormFixedSelect(enumClass = STATUS_MODE.class)
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("statusMode")
  public String status_mode = STATUS_MODE.TO_LAUNCH.name();

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(en = "Warehouse", ru = "Склад")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  public Long stockNode_id;

  @StormColumn(orderNum = 900, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = StoringLog.class,
          backFilterJS = "bf()" +
            ".eqUnq('!contractor_id', O.contractor_id)" +
            ".eqUnq('!foreman_id', O.foreman_id)" +
            ".eqUnq('!stockNode_id', O.stockNode_id)" +
            ".eqUnq('!programClassification_id', O.programClassification_id)" +
            ".gte('!dateStart', O.period_from)" +
            ".lte('!dateStart', O.period_to)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "StoringLog")
  @StormLang(ru = "Журнал Хранения", en = "Storing log")
  public String leverages;

  @StormColumn(orderNum = 910, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = StoringDocument.class,
          backFilterJS = "bf()" +
            ".eqUnq('!contractor_id', O.contractor_id)" +
            ".eqUnq('!foreman_id', O.foreman_id)" +
            ".eqUnq('!stockNode_id', O.stockNode_id)" +
            ".gte('!dateStart', O.period_from)" +
            ".lte('!dateStart', O.period_to)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "StoringDocs")
  @StormLang(ru = "Поступления на СВХ", en = "Storing documents")
  public String documents;

  @StormColumn(orderNum = 920, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = InStorage.class,
          backFilterJS = "bf()" +
            ".eqUnq('!contractor_id', O.contractor_id)" +
            ".eqUnq('!foreman_id', O.foreman_id)" +
            ".eqUnq('!stockNode_id', O.stockNode_id)" +
            ".eqUnq('!programClassification_id', O.programClassification_id)" +
            ".gte('!dateStart', O.period_from)" +
            ".lte('!dateStart', O.period_to)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "InStorage")
  @StormLang(ru = "На хранении", en = "In storage")
  public String inStorage;

  @StormColumn(orderNum = 930, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = ShipmentDocument.class,
          backFilterJS = "bf()" +
            ".eqUnq('!contractor_id', O.contractor_id)" +
            ".eqUnq('!foreman_id', O.foreman_id)" +
            ".eqUnq('!stockNode_id', O.stockNode_id)" +
            ".gte('!dateStart', O.period_from)" +
            ".lte('!dateStart', O.period_to)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "ShipmentDocs")
  @StormLang(ru = "Отгрузка с СВХ", en = "Shipment documents")
  public String shipmentDocuments;

  @Deprecated
  @StormColumn(useOnTable = false, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntityCodes.PR_CL + "').endBf")
  public Long programClassification_id;

}
