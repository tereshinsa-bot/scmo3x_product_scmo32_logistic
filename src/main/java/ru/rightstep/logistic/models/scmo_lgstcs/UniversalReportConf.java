package ru.rightstep.logistic.models.scmo_lgstcs;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.Lists;
import ru.rightstep.logistic.domain.entity.lgstcs.UniversalReportConfEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_admin.CloseObsoleteObjectsModal;
import ru.rightstep.scmo.models.scmo_amm.AbstractReportConf;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormLang(ru = "Универсальный отчет. Конфигурация", en = "Universal report. Preset")
@StormFieldGroupDef(fieldGroupName = "Universal report", ru = "Универсальный отчет")
@StormEntityConfig(liteLoadMode = true)
public class UniversalReportConf extends AbstractReportConf<UniversalReportConfEntity> {

  public static final String UNIVERSAL_REPORT_LOAD_ACTION = "UniversalReportLoad";
  public final static String DATE_VALIDATOR_ORDER_DATE_FROM_TO =
          "function (x,o,oo) { return ((Date.parse(x.orderDateTo) - Date.parse(x.orderDateFrom)) > 0 || isNaN(Date.parse(x.orderDateTo))) || isNaN(Date.parse(x.orderDateFrom)) ? true :" +
                  "\"@{Order date from <= Order date to_@@_Дата заявки С должна быть меньше или равна дате заявки ПО}@\";}";

  public final static String DATE_VALIDATOR_SHIPPING_DATE_FROM_TO =
          "function (x,o,oo) { return ((Date.parse(x.shippingDateTo) - Date.parse(x.shippingDateFrom)) > 0 || isNaN(Date.parse(x.shippingDateTo))) || isNaN(Date.parse(x.shippingDateFrom)) ? true :" +
                  "\"@{Shipping date from <= Shipping date to_@@_Дата отгрузки С должна быть меньше или равна дате отгрузки ПО}@\";}";

  public final static String DATE_VALIDATOR_DELIVERY_DATE_FROM_TO =
          "function (x,o,oo) { return ((Date.parse(x.deliveryDateTo) - Date.parse(x.deliveryDateFrom)) > 0 || isNaN(Date.parse(x.deliveryDateTo))) || isNaN(Date.parse(x.deliveryDateFrom)) ? true :" +
                  "\"@{Delivery date from <= Delivery date to_@@_Дата доставки С должна быть меньше или равна дате доставки ПО}@\";}";

  public final static String DATE_VALIDATOR_DOCUMENT_SHIPPING_DATE_FROM_TO =
          "function (x,o,oo) { return ((Date.parse(x.documentShippingDateTo) - Date.parse(x.documentShippingDateFrom)) > 0 || isNaN(Date.parse(x.documentShippingDateTo))) || isNaN(Date.parse(x.documentShippingDateFrom)) ? true :" +
                  "\"@{Document Shipping date from <= Document Shipping date to_@@_Дата отгрузки ДИ (факт) c должна быть меньше или равна Дата отгрузки ДИ (факт) по}@\";}";

  public final static String DATE_VALIDATOR_DOCUMENT_DELIVERY_DATE_FROM_TO =
          "function (x,o,oo) { return ((Date.parse(x.documentDeliveryDateTo) - Date.parse(x.documentDeliveryDateFrom)) > 0 || isNaN(Date.parse(x.documentDeliveryDateTo))) || isNaN(Date.parse(x.documentDeliveryDateFrom)) ? true :" +
                  "\"@{Document Delivery date from <= Document Delivery date to_@@_Дата доставки ДИ (факт) c должна быть меньше или равна Дата доставки ДИ (факт) по}@\";}";


  @StormColumn(orderNum = 10, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата заявки c", en = "Order date from")
  @StormValidator(js = DATE_VALIDATOR_ORDER_DATE_FROM_TO)
  public LocalDateTime orderDateFrom;

  @StormColumn(orderNum = 20, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Дата заявки по", en = "Order date to")
  @StormValidator(js = DATE_VALIDATOR_ORDER_DATE_FROM_TO)
  public LocalDateTime orderDateTo;

  @StormColumn(orderNum = 30, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата отгрузки факт c", en = "Shipping date from")
  @StormValidator(js = DATE_VALIDATOR_SHIPPING_DATE_FROM_TO)
  public LocalDateTime shippingDateFrom;

  @StormColumn(orderNum = 40, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Дата отгрузки факт по", en = "Shipping date to")
  @StormValidator(js = DATE_VALIDATOR_SHIPPING_DATE_FROM_TO)
  public LocalDateTime shippingDateTo;

  @StormColumn(orderNum = 50, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата доставки c", en = "Delivery date from")
  @StormValidator(js = DATE_VALIDATOR_DELIVERY_DATE_FROM_TO)
  public LocalDateTime deliveryDateFrom;

  @StormColumn(orderNum = 60, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Дата доставки по", en = "Delivery date to")
  @StormValidator(js = DATE_VALIDATOR_DELIVERY_DATE_FROM_TO)
  public LocalDateTime deliveryDateTo;

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, forceShortPack = true,
          backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS, isMultiple = true)
  @StormJPA("logisticsorderType_ids")
  public String loIds;

  @StormColumn(orderNum = 80, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата отгрузки ДИ (факт) c", en = "Document shipping date from")
  @StormValidator(js = DATE_VALIDATOR_DOCUMENT_SHIPPING_DATE_FROM_TO)
  public LocalDateTime documentShippingDateFrom;

  @StormColumn(orderNum = 90, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Дата отгрузки ДИ (факт) по", en = "Document shipping date to")
  @StormValidator(js = DATE_VALIDATOR_DOCUMENT_SHIPPING_DATE_FROM_TO)
  public LocalDateTime documentShippingDateTo;

  @StormColumn(orderNum = 100, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата доставки ДИ (факт) c", en = "Document delivery date from")
  @StormValidator(js = DATE_VALIDATOR_DOCUMENT_DELIVERY_DATE_FROM_TO)
  public LocalDateTime documentDeliveryDateFrom;

  @StormColumn(orderNum = 110, useOnCreate = true,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.endOf))
  @StormLang(ru = "Дата доставки ДИ (факт) по", en = "Document delivery date to")
  @StormValidator(js = DATE_VALIDATOR_DOCUMENT_DELIVERY_DATE_FROM_TO)
  public LocalDateTime documentDeliveryDateTo;

  @StormColumn(orderNum = 900, showOnTable = false, isPersisted = false, useOnEdit = false,
          widgetType = extTable,
          widgetParms = @StormWidgetParams(
                  blockDetailedView = false,
                  links = {
                          @StormEntityRef(
                                  lazyLinkTo = UniversalReportLine.class,
                                  backFilterJS = "bf()" +
                                          ".gte('!dateReceive', O.orderDateFrom)" +
                                          ".lte('!dateReceive', O.orderDateTo)" +
                                          ".gte('!dateActualStartLO', O.shippingDateFrom)" +
                                          ".lte('!dateActualStartLO', O.shippingDateTo)" +
                                          ".gte('!dateActualEndLO', O.deliveryDateFrom)" +
                                          ".lte('!dateActualEndLO', O.deliveryDateTo)" +
                                          ".gte('!dateActualStartNotLO', O.documentShippingDateFrom)" +
                                          ".lte('!dateActualStartNotLO', O.documentShippingDateTo)" +
                                          ".gte('!dateActualEndNotLO', O.documentDeliveryDateFrom)" +
                                          ".lte('!dateActualEndNotLO', O.documentDeliveryDateTo)" +
                                          ".in('!logisticsorderType_id', O.loIds)" +
                                          ".endBf")
                  }
          ))
  @StormFieldGroup(fieldGroupName = "Universal report")
  @StormLang(ru = "Универсальный отчет", en = "Universal report")
  public String universalReport;
}
