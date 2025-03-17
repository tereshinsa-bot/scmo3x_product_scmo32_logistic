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

import ru.rightstep.logistic.domain.entity.jm.TransportationLogConfEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.domain.entity.mdm.ClassifierEntityCodes;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_amm.AbstractReportConf;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.Vendor;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormFieldGroupDef(fieldGroupName = "TransportationLog", ru = "Журнал транспортировок")
@StormFieldGroupDef(fieldGroupName = "TransportationDocs", ru = "Документы исполнения")
@StormFieldGroupDef(fieldGroupName = "Bundles", ru = "Пакеты")
@StormLang(ru = "Журнал транспортировок. Конфигурация", en = "Transportation log. Preset")
@StormEntityConfig(liteLoadMode = true)
public class TransportationLogConf extends AbstractReportConf<TransportationLogConfEntity> {

  public enum STATUS_MODE {
    @StormLang(en = "To launch", ru = "К запуску")
    TO_LAUNCH,
    @StormLang(en = "All", ru = "Все")
    ALL
  }

  public enum DOC_CLOSED_MODE {
    @StormLang(en = "Not closed", ru = "Не закрыто")
    NOT_CLOSED,
    @StormLang(en = "Closed", ru = "Закрыто")
    CLOSED,
    @StormLang(en = "All", ru = "Все")
    ALL
  }

  public enum OWN_TRANSPORT {
    @StormLang(en = "All", ru = "Все")
    ALL,
    @StormLang(en = "Yes", ru = "Да")
    YES,
    @StormLang(en = "No", ru = "Нет")
    NO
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

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Склад отгрузки", en = "Shipping warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long shippingStockNode_id;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = Vendor.class)
  public Long supplier_id;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Employee")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long employee_id;

  @StormColumn(orderNum = 60, useOnCreate = true, widgetType = StormColumn.widget.select)
  @StormLang(ru = "Отображать плечи", en = "Show leverages")
  @StormFixedSelect(enumClass = STATUS_MODE.class)
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("statusMode")
  public String status_mode = STATUS_MODE.TO_LAUNCH.name();

  @StormColumn(orderNum = 70, useOnCreate = true, widgetType = StormColumn.widget.select)
  @StormLang(ru = "Закрыто", en = "Closed")
  @StormFixedSelect(enumClass = DOC_CLOSED_MODE.class)
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("docClosedMode")
  public String doc_closed_mode = DOC_CLOSED_MODE.NOT_CLOSED.name();

  @StormColumn(orderNum = 80, useOnCreate = true)
  @StormLang(ru = "Шаг", en = "Step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, isMultiple = true)
  public String workflowSteps_ids;

  @StormColumn(orderNum = 90, useOnCreate = true, widgetType = StormColumn.widget.select)
  @StormLang(ru = "Собственный транспорт", en = "Own transport")
  @StormFixedSelect(enumClass = OWN_TRANSPORT.class)
  public String ownTransport = OWN_TRANSPORT.ALL.name();

  @StormColumn(orderNum = 100, useOnCreate = true)
  @StormLang(ru = "Склад поставки", en = "Storing warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long storingStockNode_id;

  @StormColumn(orderNum = 110, useOnCreate = true)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, forceShortPack = true,
    backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  public Long logisticsorderType_id;

  @StormColumn(orderNum = 120, useOnCreate = true)
  @StormLang(ru = "№ заявки", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 130, useOnCreate = true)
  @StormLang(ru = "№ ДИ", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, forceShortPack = true)
  public Long document_id;

  @StormColumn(orderNum = 140, useOnCreate = true)
  @StormLang(ru = "№ пакета", en = "Bundle number")
  @StormEntityRef(lazyLinkTo = Bundle.class, forceShortPack = true)
  public Long bundle_id;


  @StormColumn(orderNum = 900, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = TransportationLog.class,
          backFilterJS = "bf()" +
            ".eqUnq('!supplier_id', O.supplier_id)" +
            ".eqUnq('!foreman_id', O.employee_id)" +
            ".eqUnq('!shippingStockNode_id', O.shippingStockNode_id)" +
//            ".eqUnq('!programClassification_id', O.programClassification_id)" +
            ".gte('!dateStart', O.period_from)" +
            ".lte('!dateStart', O.period_to)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".eqUnq('!storingStockNode_id', O.storingStockNode_id)" +
            ".eqUnq('!logisticsOrderType_id', O.logisticsorderType_id)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "TransportationLog")
  @StormLang(ru = "Журнал транспортировок", en = "Transportation log")
  public String transportationLog;

  @StormColumn(orderNum = 910, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = TransportationDocument.class,
          backFilterJS = "bf()" +
            ".eqUnq('!supplier_id', O.supplier_id)" +
            ".eqUnq('!foreman_id', O.employee_id)" +
            ".eqUnq('!stockNode_id', O.shippingStockNode_id)" +
//            ".eqUnq('!programClassification_id', O.programClassification_id)" +
            ".gte('!created_at', O.period_from)" +
            ".lte('!created_at', O.period_to)" +
            ".eqUnq('!doc_closed_mode', O.doc_closed_mode)" +
            ".in('!workflowStep_id', O.workflowSteps_ids)" +
            ".eqUnq('!own_transport', O.ownTransport)" +
            ".eqUnq('!status_mode', O.status_mode)" +
            ".eqUnq('!storingStockNode_id', O.storingStockNode_id)" +
            ".eqUnq('!logisticsorder_type_id', O.logisticsorderType_id)" +
            ".eqUnq('!logisticsorderId', O.logisticsorder_id)" +
            ".eqUnq('!id', O.document_id)" +
            ".eqUnq('!bundle_id', O.bundle_id)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "TransportationDocs")
  @StormLang(ru = "Документы исполнения", en = "Transportation documents")
  public String documents;

  @StormColumn(orderNum = 920, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = @StormEntityRef(
        lazyLinkTo = BundlePivot.class,
        crudType = StormEntityRef.CrudType.TREETABLE,
        backFilterJS = "bf()" +
          ".eqUnq('!foreman_id', O.employee_id)" +
          ".eqUnq('!logisticsorderId', O.logisticsorder_id)" +
          ".eqUnq('!documentId', O.document_id)" +
          ".eqUnq('!id', O.bundle_id)" +
          ".gte('!created_at', O.period_from)" +
          ".lte('!created_at', O.period_to)" +
          ".endBf"
    )))
  @StormFieldGroup(fieldGroupName = "Bundles")
  @StormLang(ru = "Пакеты", en = "Bundles")
  public String bundles;


  @StormColumn(useOnTable = false, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntityCodes.PR_CL + "').endBf")
  public Long programClassification_id;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "workflowSteps_ids":
        IWorkflowService wfService = Storm.getBean(IWorkflowService.class);
        Long workflowId = wfService.getDefaultWorkflow(TransportationDocument.class);
        if (workflowId != null) {
          mef.back_filter_js = "bf().eqUnq('!workflow_id', " + workflowId + ").endBf";
        }
        break;
    }
  }

}
