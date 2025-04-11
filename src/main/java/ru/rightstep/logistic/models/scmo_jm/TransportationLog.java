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

import com.google.common.collect.Lists;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.init.InitLogisticData;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrder;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_jm.TransportationLog.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPPER, ru = "Грузоотправитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = RECEIVER, ru = "Грузополучатель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = TRANSPORTATION, ru = "Транспортировка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Информация о грузе/Специальные требования", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = ANALYTICS, ru = "Коды аналитического учета", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = FINANCIAL_ANALYSTS, ru = "Финансовые аналитики", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, collapsable = false, headerless = true)
@StormLang(ru = "Журнал транспортировок", en = "Transportation log")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true,
  defaultOrder = @StormDefaultOrder(column = "logisticsorder_id", isDesc = true))
@StormSmartPack(shortPackRef = true)
public class TransportationLog extends AbstractLeverageLog {

  public static final String SHIPPER = "Shipper";
  public static final String RECEIVER = "Receiver";
  public static final String DATES = "Dates";
  public static final String EXECUTOR = "Executor";
  public static final String TRANSPORTATION = "Transportation";
  public static final String ANALYTICS = "Analytics";
  public static final String FINANCIAL_ANALYSTS = "Financial analysts";
  public static final String SHIPMENT_INFORMATION = "Shipment information";

  public final static String ERR_TRANSPORTATION_ATTRIBUTES = "Transportation details are not specified.";
  public final static String ERR_FOREMAN = "Unspecified responsible Transporter.";
  public final static String ERR_NOTIFICATION = "No transportation documents attached.";

  public static final String CREATE_DOCUMENTS_ACTION = "createDocuments";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_TRANSPORTATION_ATTRIBUTES, "Реквизиты транспортировки \"ТЭК\", \"Договор\", \"Ответственный\", \"Вид транспорта\" должны быть заполнены.");
    LangRU.put(ERR_FOREMAN, "Не указан ответственный Транспортник.");
    LangRU.put(ERR_NOTIFICATION, "Не приложены документы транспортировки.");

    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION), "Запустить в работу", "Create documents");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), AbstractLeverageLog.REJECT_ACTION), "Отклонить", "Reject");
  }


  @StormColumn(orderNum = 55, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Подписант ТЭК", en = "Contractor signatory")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA(value = "jobComponentLogistic_lastDocument_contractorsignatory_id", queryField = "docView_lastDocument_contractorsignatory_id")
  public Long contractorsignatory_id;

  @StormColumn(orderNum = 96, useOnEdit = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "Срок исполнения, дней", en = "Execution time, days")
  public Integer executionTime;

  @StormColumn(orderNum = 164, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Подписант ответственного", en = "Foreman signatory")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA(value = "jobComponentLogistic_lastDocument_foremansignatory_id", queryField = "docView_lastDocument_foremansignatory_id")
  public Long foremansignatory_id;

  @StormColumn(orderNum = 180, useOnEdit = false)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("itemLogistic_shipperAddress_area_id")
  public Long shippingArea_id;

  @StormColumn(orderNum = 181, useOnEdit = false)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("itemLogistic_receiverAddress_area_id")
  public Long deliveryArea_id;

  @StormColumn(orderNum = 212, useOnEdit = false)
  @StormLang(ru = "Номер заказа", en = "Customer order")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = CustomerOrder.class)
  @StormJPA("logisticsorder_analytics_customerorder_id")
  public Long customerorder_id;

  @StormColumn(orderNum = 213, useOnEdit = false)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class, isMultiple = true)
  @StormJPA("logisticsorder_colList_ids")
  public String colList_ids;

  @StormColumn(orderNum = 214, useOnEdit = false)
  @StormLang(ru = "Тип потребности", en = "Type of need")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class)
  @StormJPA("logisticsorder_deliveryObjective_id")
  public Long deliveryObjective_id;

  @StormColumn(orderNum = 215, useOnEdit = false)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = GoodsOwner.class)
  @StormJPA("logisticsorder_goodsOwner_id")
  public Long goodsOwner_id;

  @StormColumn(orderNum = 216, useOnEdit = false)
  @StormLang(ru = "Идентификатор ГОЗ/ГОС", en = "Government contract")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = GovernmentContract.class, isMultiple = true)
  @StormJPA("logisticsorder_governmentContracts_ids")
  public Long governmentContracts_ids;

  @StormColumn(orderNum = 220, useOnEdit = false)
  @StormLang(ru = "МВЗ", en = "Cost center")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = CostCenter.class)
  @StormJPA("logisticsorder_costcenter_id")
  public Long costcenter_id;

  @StormColumn(orderNum = 221, useOnEdit = false)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class)
  @StormJPA("logisticsorder_analyticalObject_id")
  public Long analyticalObject_id;

  @StormColumn(orderNum = 222, useOnEdit = false)
  @StormLang(ru = "Статья БДДС", en = "Cash flow bidget item")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = CashFlowBidgetItem.class)
  @StormJPA("logisticsorder_cashflowbidgetitem_id")
  public Long cashflowbidgetitem_id;

  @StormColumn(orderNum = 223, useOnEdit = false)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = FundingSource.class)
  @StormJPA("logisticsorder_fundingSource_id")
  public Long fundingSource_id;

  @StormColumn(orderNum = 260, useOnEdit = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  @StormJPA(value = "paidWeightVisible", queryField = "paidWeight")
  public BigDecimal paidWeightVisible;

  @StormColumn(orderNum = 270)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA(value = "jobComponentLogistic_lastDocument_waybill", queryField = "docView_lastDocument_waybill")
  public String waybill;

  @StormColumn(orderNum = 280)
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  @StormJPA(value = "jobComponentLogistic_lastDocument_dateWaybill", queryField = "docView_lastDocument_dateWaybill")
  public LocalDateTime dateWaybill;

  @StormColumn(orderNum = 320, useOnEdit = false)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_shipmentName")
  public String shipment_name;

  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormLang(ru = "Наименование груза (eng)", en = "Shipment name (eng)")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_shipmentNameEng")
  public String shipment_name_eng;

  @StormColumn(orderNum = 340, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_fragile")
  public Boolean fragile = false;

  @StormColumn(orderNum = 350, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_proneToBroke")
  public Boolean prone_to_broke = false;

  @StormColumn(orderNum = 360, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_doNotTilt")
  public Boolean do_not_tilt = false;

  @StormColumn(orderNum = 370, useOnEdit = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = DangerClasses.class, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
  @StormJPA("logisticsorder_hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 380, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_numberStackingTiers")
  @StormValidator(valGE = 0, valLE = 100)
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 390, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 400, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 410, useOnEdit = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("logisticsorder_note")
  public String note;

  @StormColumn(orderNum = 600, useOnEdit = false)
  @StormLang(ru = "Склад отгрузки", en = "Shipping warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  @StormJPA("prevJobComponentLogistic_stockNode_id")
  public Long shippingStockNode_id;

  @StormColumn(orderNum = 610, useOnEdit = false)
  @StormLang(ru = "Склад поставки", en = "Storing warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  @StormJPA("nextJobComponentLogistic_stockNode_id")
  public Long storingStockNode_id;


  /** Служебные поля */
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("logisticsorder_logisticsOrderType_approvalTime")
  public BigDecimal approvalTime;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Boolean logisticsorder_isArchive = false;  //Архивная заявка

  @StormColumn(useOnTable = false)
  public String coloredStatusLogisticsorderType;

  public String getColoredStatus() {
    Status status = StormEntity.findByIDRO(Status.class, this.status_id);
    if (status != null && Status.APPROVING.equals(status.str_code) && //TODO избавиться от хардкода статуса
      this.approvalTime != null && this.dateApprovalStart != null &&
      LocalDateTime.now().isAfter(this.dateApprovalStart.plusMinutes(this.approvalTime.multiply(BigDecimal.valueOf(60)).longValue()))) {
      return ColorClass.base_red.getCode();
    }
    return super.getColoredStatus(this.status_id);
  }


  @Override
  public void overrideColEach(MetaEntityField mef) {
  	IWorkflowService workflowService = Storm.getBean(IWorkflowService.class);

    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "contractorsignatory_id":
      case "executionTime":
      case "foremansignatory_id":
      case "customerorder_id":
      case "colList_ids":
      case "deliveryObjective_id":
      case "goodsOwner_id":
      case "governmentContract_id":
      case "costcenter_id":
      case "analyticalObject_id":
      case "cashflowbidgetitem_id":
      case "fundingSource_id":
      case "paidWeightVisible":
      case "waybill":
      case "dateWaybill":
      case "shipment_name":
      case "shipment_name_eng":
      case "fragile":
      case "prone_to_broke":
      case "do_not_tilt":
      case "hazard_class_id":
      case "number_stacking_tiers":
      case "temperature_min":
      case "temperature_max":
      case "note":
      case "shippingStockNode_id":
      case "storingStockNode_id":
        break;
      case "auditlog":
        mef.order_num = 1040;
        mef.use_on_table = true;
        break;
      case "created_at":
        mef.order_num = 2;
        mef.use_on_table = true;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.columnNameRU = "Дата создания плеча";
        break;
      case "leverage_num":
        mef.order_num = 1;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.is_persisted = false;
        break;
      case "dateReceive":
        mef.order_num = 10;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "logisticsorder_id":
        mef.order_num = 20;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "logisticsOrderType_id":
        mef.order_num = 25;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.wdg_pars = new StormWidgetParamsMeta()
          .assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig()
            .assignColorClassCodeGetter("coloredStatusLogisticsorderType"))
          .toJson();
        break;
//      case "document_id":
      case "document_ids":
        mef.order_num = 26;
        break;
      case "document_workflowStep_id":
        mef.order_num = 27;
        mef.use_on_edit = false;
        workflowService.storeObjectClassToContext(mef, TransportationDocument.class);
        break;
      case "supplier_id":
        mef.order_num = 30;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "shipmentName":
        mef.order_num = 40;
        mef.use_on_edit = false;
        break;
      case "shipment_abroad":
        mef.order_num = 45;
        mef.use_on_edit = false;
        break;
      case "contractor_id":
        mef.order_num = 50;
        mef.group_name = TRANSPORTATION;
        break;
      case "contract_id":
        mef.order_num = 51;
        mef.show_on_table = false;
        mef.group_name = TRANSPORTATION;
        break;
      case "contractorContact_id":
        mef.order_num = 52;
        mef.group_name = TRANSPORTATION;
        break;
      case "contractorEmails_ids":
        mef.order_num = 53;
        mef.use_on_edit = true;
        mef.show_on_table = false;
        mef.group_name = TRANSPORTATION;
        break;
      case "contractorPhones_ids":
        mef.order_num = 54;
        mef.use_on_edit = true;
        mef.show_on_table = false;
        mef.group_name = TRANSPORTATION;
        break;
      case "status_id":
        mef.order_num = 60;
        break;
      case "contractorNotification":
        mef.order_num = 61;
        mef.show_on_table = false;
        break;
      case "transportationType_id":
        mef.order_num = 62;
        break;
      case "dateStart":
        mef.order_num = 80;
        mef.use_on_edit = false;
        mef.group_name = DATES;
        break;
      case "dateCalcStart":
        mef.order_num = 90;
        mef.use_on_edit = false;
        mef.group_name = DATES;
        break;
      case "dateActualStart":
        mef.order_num = 91;
        mef.group_name = DATES;
        break;
      case "dateDue":
        mef.order_num = 92;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = DATES;
        break;
      case "dateCalcEnd":
        mef.order_num = 93;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = DATES;
        break;
      case "dateActualEnd":
        mef.order_num = 94;
        mef.use_on_edit = false;
        break;
      case "dateApprovalStart":
        mef.order_num = 95;
        mef.use_on_edit = false;
        break;
      case "shipper_id":
        mef.order_num = 140;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "shipperCountry_id":
        mef.order_num = 141;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "shipperAddress_id":
        mef.order_num = 142;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "shipperContact_id":
        mef.order_num = 143;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "shipperEmails_ids":
        mef.order_num = 144;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "shipperPhones_ids":
        mef.order_num = 145;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = SHIPPER;
        break;
      case "receiver_id":
        mef.order_num = 150;
        mef.use_on_edit = false;
        mef.group_name = RECEIVER;
        break;
      case "receiverCountry_id":
        mef.order_num = 151;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = RECEIVER;
        break;
      case "receiverAddress_id":
        mef.order_num = 152;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = RECEIVER;
        break;
      case "receiverContact_id":
        mef.order_num = 153;
        mef.show_on_table = false;
        mef.group_name = RECEIVER;
        break;
      case "receiverEmails_ids":
        mef.order_num = 154;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = RECEIVER;
        break;
      case "receiverPhones_ids":
        mef.order_num = 155;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = RECEIVER;
        break;
      case "foreman_id":
        mef.order_num = 160;
        mef.group_name = EXECUTOR;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 161;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.group_name = EXECUTOR;
        break;
      case "foremanEmail":
        mef.order_num = 162;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.is_persisted = false;
        mef.group_name = EXECUTOR;
        break;
      case "foremanPhone":
        mef.order_num = 163;
        mef.use_on_edit = false;
        mef.show_on_table = false;
        mef.is_persisted = false;
        mef.group_name = EXECUTOR;
        break;
      case "prevStatus_id":
        mef.order_num = 180;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "documentsReceived":
        mef.order_num = 196;
        break;
      case "customerContact_id":
        mef.order_num = 200;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "customerContactEmail":
        mef.order_num = 201;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        mef.is_persisted = false;
        break;
      case "customerContactPhone":
        mef.order_num = 202;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        mef.is_persisted = false;
        break;
      case "programClassification_id":
        mef.order_num = 210;
        mef.use_on_edit = false;
        mef.group_name = ANALYTICS;
        break;
      case "projectClassification_id":
        mef.order_num = 211;
        mef.use_on_edit = false;
        mef.group_name = ANALYTICS;
        break;
      case "routerevision_id":
        mef.order_num = 230;
        mef.use_on_edit = false;
        mef.show_on_detail = false;
        break;
      case "volume":
        mef.order_num = 240;
        break;
      case "paidWeight":
        mef.order_num = 250;
        mef.use_on_table = false;
        break;
      case "amount":
        mef.order_num = 300;
        mef.show_on_detail = true;
        mef.group_name = SHIPMENT_INFORMATION;
        break;
      case "currency_id":
        mef.order_num = 310;
        mef.show_on_detail = true;
        mef.group_name = SHIPMENT_INFORMATION;
        break;
      case "services":
        mef.order_num = 1010;
        break;
      case "packages":
        mef.order_num = 1020;
        break;
      default:
        mef.show_on_table = false;
        mef.show_on_detail = false;
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return mefs;
    }
    mefs.forEach(mef -> {
      switch (mef.field_name) {
/*TODO Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
        case "transportationType_id":
          Status status = StormEntity.findByIDRO(Status.class, this.status_id);
          mef.use_on_edit = this.document_id == null &&
            (status == null || status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) < 0);
          mef.is_screen_required = status != null &&
            status.compareToMinInternalFlag(Status.InternalFlags.IS_STOPPED) > 0 &&
            status.compareToMaxInternalFlag(Status.InternalFlags.IS_CLOSED) < 0;
          break;
*/
      }
    });
    return mefs;
  }

  @Override
  public void entity2Model(TransportationLogViewEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.paidWeightVisible = this.paidWeight != null ? this.paidWeight.setScale(2, RoundingMode.HALF_UP) : null;

  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    Map<Long, String> loTypeMap = entities.parallelStream()
      .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
      .map(LogisticsOrderEntity::getLogisticsOrderType).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, LogisticsOrderTypeEntity::getCode, (f, s) -> f));

    ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
    Map<Long, Integer> executionTimeMap = models.stream()
      .map(m -> ((TransportationLog) m).document_id).filter(Objects::nonNull).distinct()
      .collect(Collectors.toMap(docId -> docId, docId -> serviceLeverageDocument.calcExecutionTime(docId)));

    for (StormEntity model : models) {
      TransportationLog m = (TransportationLog) model;
      if (m.document_id != null && executionTimeMap.containsKey(m.document_id)) {
        m.executionTime = executionTimeMap.get(m.document_id);
      }
      if (m.logisticsOrderType_id != null && loTypeMap.containsKey(m.logisticsOrderType_id)) {
        m.coloredStatusLogisticsorderType = LogisticsOrderTypeEntity.Codes.EMERGENCY.equals(loTypeMap.get(m.logisticsOrderType_id))
          ? ColorClass.base_red.getCode() : "";
      }
    }
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;

    colSearch
      .eqUnquoted("leverageType", ServiceType.LEVERAGE_TYPE.TRANSPORT)
      .eqUnquoted("isNew", false);

    SearchElement seStatusMode = colSearch.deleteSearchElement("!status_mode");
    String statusMode = (seStatusMode == null) ? TransportationLogConf.STATUS_MODE.ALL.name() : seStatusMode.readFilterValFS(TransportationLogConf.class);
    if (TransportationLogConf.STATUS_MODE.TO_LAUNCH.name().equals(statusMode)) {
      List<Status> statuses = StormEntity.asList(Status.class);
      List<Long> loStatuses = statuses.stream()
        .filter(s -> s.compareToMinInternalFlag(Status.InternalFlags.IS_APPROVING) >= 0)
        .map(StormEntity::getId).collect(Collectors.toList());
      List<Long> lvStatuses = statuses.stream().filter(s -> s.is_approving).map(StormEntity::getId).collect(Collectors.toList());
      colSearch
        .in("logisticsorder_status_id", loStatuses)
        .in("status_id", lvStatuses)
        .eqUnquoted("logisticsorder_isArchive", false);
    }
    return colSearch;
  }

  public void validateBeforeSave(UserBase usr, StormWidgetParamsMeta.Contexts contextWp) {
  	//Этот метод вызван явно из this.save - использовать его вместо привычных сигнатур
    if (this.firstJobstep_id != null) {
      if (!Objects.equals(this.status_id, this.oldStatus_id)) {
        Status status = StormEntity.findByIDRO(Status.class, this.status_id);
        Status oldStatus = StormEntity.findByIDRO(Status.class, this.oldStatus_id);
        if (status != null && status.is_approved && (oldStatus == null || oldStatus.is_new || oldStatus.is_approving)) {
          if (this.contractor_id == null || this.contract_id == null ||
            this.contractorContact_id == null || this.transportationType_id == null) {
            throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, false,
              ERR_TRANSPORTATION_ATTRIBUTES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
          }
          if (this.foreman_id == null) {
            throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, false,
              ERR_FOREMAN, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
          }
        }
        if (status != null && status.is_completed &&
          oldStatus != null && InitLogisticData.StatusCodes.ENROUTE.equals(oldStatus.str_code)) {
          if (!Boolean.TRUE.equals(this.contractorNotification) || !Boolean.TRUE.equals(this.documentsReceived)) {
            throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, false,
              ERR_NOTIFICATION, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
          }
        }
      }
    }
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
    boolean needCreateDoc = false; //необходимо создание ДИ
    if (this.firstJobstep_id != null) {
      if (!Objects.equals(this.status_id, this.oldStatus_id)) {
        Status status = StormEntity.findByIDRO(Status.class, this.status_id);
        Status oldStatus = StormEntity.findByIDRO(Status.class, this.oldStatus_id);
        needCreateDoc = (oldStatus == null || oldStatus.is_new) &&
          status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) <= 0;
      }
    }
    StormResult res = super.save(usr, isSilent, disableSec, contextWp);
    if (res.wasSuccessful() && needCreateDoc) {
      JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
      try {
	        jobLeverageService.createTransportationDocuments(Arrays.asList(this), usr);
      } catch (Exception e) {
        usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
      }
    }
    return res;
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
            // Запустить в работу
            new StormModalAction(
                    CREATE_DOCUMENTS_ACTION,
                    new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION)),
                    CreateTransportationDocumentModal.class
            ),
            new StormModalAction(
                    AbstractLeverageLog.REJECT_ACTION,
                    new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), AbstractLeverageLog.REJECT_ACTION)),
                    RejectJobLeverageModal.class)
    );
  }

  @Override
  public List<String> getDisabledActions() {
    List<String> disabledActions = new ArrayList<>(super.getDisabledActions());
    Status status = StormEntity.findByIDRO(Status.class, this.status_id);
    if (status != null && !status.is_approving && !status.is_stopped) {
      disabledActions.add(CREATE_DOCUMENTS_ACTION);
    }
    if (status != null && status.is_stopped) {
      disabledActions.add(AbstractLeverageLog.REJECT_ACTION);
    }
    return disabledActions;
  }
}

