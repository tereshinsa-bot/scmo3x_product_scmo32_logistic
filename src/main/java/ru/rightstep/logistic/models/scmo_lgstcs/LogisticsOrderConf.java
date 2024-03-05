package ru.rightstep.logistic.models.scmo_lgstcs;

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

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderConfEntity;
import ru.rightstep.scmo.models.scmo_amm.AbstractReportConf;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormFieldGroupDef(fieldGroupName = "LogisticsOrders", ru = "Заявки")
@StormLang(ru = "Логистическая заявка", en = "Logistics order")
@StormEntityConfig(liteLoadMode = true)
public class LogisticsOrderConf extends AbstractReportConf<LogisticsOrderConfEntity> {

  public enum VIEW_MODE {
    @StormLang(en = "ALL", ru = "Все")
    ALL,
    @StormLang(en = "My", ru = "Мои")
    MY,
    @StormLang(en = "My division", ru = "Моего подразделения")
    MY_DIVISION;

    public static final class CONST {
      public static final String ALL = "ALL";
      public static final String MY = "MY";
      public static final String MY_DIVISION = "MY_DIVISION";
    }
  }

  @StormColumn(orderNum = 10, useOnCreate = true)
  @StormLang(ru = "Заказчик", en = "Customer")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 20, useOnCreate = true)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long shipper_id;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long receiver_id;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long supplier_id;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Статус заявки", en = "Step")
  @StormEntityRef(lazyLinkTo = Status.class, isMultiple = true)
  @StormJPA("statusList_ids")
  public String status_ids;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormLang(ru = "Вид заявки", en = "Logistics order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, isMultiple = true, backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  @StormJPA("logisticsOrderTypeList_ids")
  public String logisticsorder_type_ids;

  @StormColumn(orderNum = 70, useOnCreate = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.StartOfDate))
  @StormLang(ru = "Период с", en = "Period from")
  @StormJPA("periodFrom")
  public LocalDateTime period_from;

  @StormColumn(orderNum = 80, useOnCreate = true,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.EndOfDate))
  @StormLang(ru = "Период по", en = "Period to")
  @StormJPA("periodTo")
  public LocalDateTime period_to;

  @StormColumn(orderNum = 90, useOnCreate = true, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Проект", en = "Project")
  @StormEntityRef(lazyLinkTo = Classifier.class, isMultiple = true,
    backFilterJS = "bf().eq('!root_code', '" + ClassifierEntity.Codes.PR_CL + "').endBf")
  @StormJPA("projectClassificationList_ids")
  public String projectClassification_ids;

  @StormColumn(orderNum = 100, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Employee")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long employee_id;

  @StormColumn(orderNum = 110, useOnCreate = true, widgetType = StormColumn.widget.select)
  @StormFixedSelect(enumClass = VIEW_MODE.class)
  @StormLang(ru = "Заявки", en = "Logistics orders")
  @StormJPA("viewMode")
  public String view_mode = VIEW_MODE.ALL.name();

  @StormColumn(orderNum = 900, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = {
        @StormEntityRef(
          lazyLinkTo = LogisticsOrder.class,
          backFilterJS = "bf()" +
            ".eqUnq('!customer_id', O.contractor_id)" +
            ".eqUnq('!shipper_id', O.shipper_id)" +
            ".eqUnq('!receiver_id', O.receiver_id)" +
            ".eqUnq('!supplier_id', O.supplier_id)" +
            ".in('!status_id', O.status_ids)" +
            ".in('!logisticsorder_type_id', O.logisticsorder_type_ids)" +
            ".in('!projectClassification_id', O.projectClassification_ids)" +
            ".gte('!date_due', O.period_from)" +
            ".lte('!date_due', O.period_to)" +
            ".eqUnq('!planner_contact_id', O.employee_id)" +
            ".eqUnq('!view_mode', O.view_mode)" +
            ".endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = "LogisticsOrders")
  @StormLang(ru = "Заявки", en = "Logisticsc orders")
  public String logisticsOrders;

}
