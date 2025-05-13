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

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.adm.permissions.SecurityACLs;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.JobLeverageStatus;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.IScmoSecurity;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.interfaces.IOverrideFileToEntitySummary;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_attachment.FileToEntitySummary;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_dm.service.PrimaryDemandService;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_jm.service.JobComponentService;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_ppm.PurchasePlanConf;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.RowInfo.PostSaveAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.ICopyable;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormStepBoxMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.scmo.models.scmo_mdm.CostCenter.COSTCENTER_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = VENDOR, ru = "Поставщик", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1000, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CONTRACTORS, ru = "Контрагенты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CUSTOMER, ru = "Заказчик", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, collapsable = false)
@StormFieldGroupDef(fieldGroupName = PLANNER, ru = "Ответственный за планирование", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false)
@StormFieldGroupDef(fieldGroupName = LEADER, ru = "Руководитель заказчика", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false)
@StormFieldGroupDef(fieldGroupName = COMPTROLLER, ru = "Финансовый контролер", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false)
@StormFieldGroupDef(fieldGroupName = GROUP1, ru = "Группа1", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false)
@StormFieldGroupDef(fieldGroupName = GROUP2, ru = "Группа2", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS, ru = "Информация о грузе + Коды аналитического учета")
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Информация о грузе/Специальные требования", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, parent = SHIPMENT_INFORMATION_AND_ANALYTICS, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = ANALYTICS, ru = "Коды аналитического учета", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1009, parent = SHIPMENT_INFORMATION_AND_ANALYTICS, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = FINANCIAL_ANALYSTS, ru = "Финансовые аналитики", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1010, parent = SHIPMENT_INFORMATION_AND_ANALYTICS, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = INVOICES, ru = "Товарные накладные/инвойсы")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = ADDITIONAL_ORDERS, ru = "Дополнительные заявки")
@StormFieldGroupDef(fieldGroupName = ROUTE, ru = "Маршрут")
@StormFieldGroupDef(fieldGroupName = VOUCHER_LINES, ru = "Строки Актов")
@StormLang(ru = "Логистическая заявка", en = "Logistics order")
@StormEntityConfig(useAutoCreate = true, defaultOrder = {@StormDefaultOrder(column = "str_code", isDesc = true)})
@StormSmartPack(shortPackRef = true)
public class LogisticsOrder extends PrimaryDemand implements ICopyable, ITreeView, IOverrideFileToEntitySummary {

  public static final String JS_VALIDATOR_SHIPMENT = "function(x,o,oo){" +
    "return o.shipment_RF || o.shipment_abroad" +
    " ? true" +
    " : \"@{Shipment RF or shipment abroad must be filled_@@_Необходимо выбрать один из атрибутов - либо Транспортировка РФ, либо Транспортировка м/н}@\"; }";
  private final static String JS_VALIDATOR_TEMPERATURE = "function (x,o,oo) {" +
    "return !x.temperature_max || !x.temperature_min || (x.temperature_max - x.temperature_min > 0)" +
    " ? true" +
    " : \"@{The minimum temperature must be less than the maximum temperature_@@_\"Минимальная температура должна быть меньше максимальной}@\";}";

  public static final String VENDOR = "Vendor";
  public static final String CONTRACTORS = "Supplier";
  public static final String CUSTOMER = "Customer";
  public static final String PLANNER = "Planner";
  public static final String SHIPMENT_INFORMATION_AND_ANALYTICS = "Shipment information + Analytics";
  public static final String SHIPMENT_INFORMATION = "Shipment information";
  public static final String ANALYTICS = "Analytics";
  public static final String FINANCIAL_ANALYSTS = "Financial analysts";
  public static final String LEADER = "Leader";
  public static final String COMPTROLLER = "Comptroller";
  public static final String GROUP1 = "Group1";
  public static final String GROUP2 = "Group2";
  public static final String INVOICES = "Invoices";
  public static final String PACKAGES = "Packages";
  public static final String ADDITIONAL_ORDERS = "Additional orders";
  public static final String ROUTE = "Route";
  public static final String VOUCHER_LINES = "Voucher lines";

  public static final String ROUTE_SELECTION_ACTION = "routeSelection";
  public static final String PLAN_ORDER_ACTION = "planLogisticsOrder";
  public static final String CREATE_ROUTE_ACTION = "createRoute";
  public static final String CANCEL_SPLIT_LOGISTICS_ORDER_ACTION = "cancelSplitLogisticsOrder";
  public static final String SPLIT_CHILD_LOGISTICS_ORDER_ACTION = "splitChildLogisticsOrder";

  public static final String ERR_DELETE_ARCHIVE = "You cannot delete the archive logistics order.";

  //Условие-предикат для определения полей для создания объектов на основе донора
  public final static Predicate<MetaEntityField> COPY_FILTER_WITHOUT_USEONCOPY_CONDITION = mef -> {
    if (mef == null || Stream
      .of("workflowStep_id", "status_id", "mdm_code", "is_fixed_release", "asSingleString", "str_code",
        "routerevision_id", "is_changed", "insurance_id", "date_due", "date_ready_to_ship", "requested_date",
        "planner_contact_id", "customer_contact_id", "leader_id", "economist_id")
      .anyMatch(s -> s.equalsIgnoreCase(mef.getColumnName()))) {
      return false;
    } else {
      return !mef.useOnCopy() && mef.isPersisted();
    }
  };

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_DELETE_ARCHIVE, "Нельзя удалять вспомогательную заявку.");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ROUTE_SELECTION_ACTION), "Выбор маршрута", "Route selection");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), PLAN_ORDER_ACTION), "Планировать заявку", "Plan logistics order");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_ROUTE_ACTION), "Создать Эталонный маршрут", "Create Standard Route");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CANCEL_SPLIT_LOGISTICS_ORDER_ACTION), "Отменить разделение заявки", "Cancel split logistics order");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), SPLIT_CHILD_LOGISTICS_ORDER_ACTION), "Разделить дочернюю заявку", "Split child logistics order");
  }


  @StormColumn(orderNum = 10, useOnLookup = true, useOnEdit = false, useInSingleString = true)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode, screenRequired = true)
  @StormTBD()
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("dateReceive")
  public LocalDateTime date_receive; //Дата перевода заявки в статус «Обработка»

  @StormColumn(orderNum = 30,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(initDate = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата готовности груза", en = "Ready to ship date")
  @StormJPA("dateReadyToShip")
  @StormValidator(js = "function (x,o,oo) { " +
    "var currDate = new Date(); " +
    "var dateReady = new Date(x.date_ready_to_ship); " +
    "var dateRequested = new Date(x.requested_date); " +
    "var currDateWoTime = (new Date(currDate.getFullYear(), currDate.getMonth(), currDate.getDate())).getTime(); " +
    "var dateReadyWoTime = (new Date(dateReady.getFullYear(), dateReady.getMonth(), dateReady.getDate())).getTime(); " +
    "var dateRequestedWoTime = (new Date(dateRequested.getFullYear(), dateRequested.getMonth(), dateRequested.getDate())).getTime(); " +
    "return " +
    "isNaN(Date.parse(x.date_ready_to_ship)) || Date.parse(oo.date_ready_to_ship) === Date.parse(x.date_ready_to_ship) || (dateReadyWoTime >= currDateWoTime && dateReadyWoTime < dateRequestedWoTime) ? true : " +
    "\"@{Ready to ship date must be greater than or equal to the current date and less than due date_@@_Дата готовности груза не может быть меньше текущей даты и больше требуемой дата доставки}@\";}")
  public LocalDateTime date_ready_to_ship;

  @StormColumn(orderNum = 35,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(initDate = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Требуемая дата доставки", en = "Requested date")
  @StormJPA("requestedDate")
  @StormValidator(js = "function (x,o,oo) { " +
    "var currDate = new Date(); " +
    "var dateReady = new Date(x.date_ready_to_ship); " +
    "var dateRequested = new Date(x.requested_date); " +
    "var currDateWoTime = (new Date(currDate.getFullYear(), currDate.getMonth(), currDate.getDate())).getTime(); " +
    "var dateReadyWoTime = (new Date(dateReady.getFullYear(), dateReady.getMonth(), dateReady.getDate())).getTime(); " +
    "var dateRequestedWoTime = (new Date(dateRequested.getFullYear(), dateRequested.getMonth(), dateRequested.getDate())).getTime(); " +
    "return " +
    "isNaN(Date.parse(x.requested_date)) || Date.parse(oo.requested_date) === Date.parse(x.requested_date) || (dateRequestedWoTime > currDateWoTime && (isNaN(Date.parse(x.date_ready_to_ship)) || dateRequestedWoTime > dateReadyWoTime)) ? true : " +
    "\"@{Due date must be greater than current date and ready to ship date_@@_Требуемая дата доставки должна быть больше текущей даты и даты готовности груза}@\";}")
  public LocalDateTime requested_date;

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormLang(ru = "Связанная заявка", en = "Parent logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  @StormJPA("parentPrimaryDemand_id")
  public Long parent_primarydemand_id;

  @StormColumn(orderNum = 80, useOnCreate = true, widgetParms = @StormWidgetParams(
    colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusLogisticsorderType")
  ))
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class,
    backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS, forceShortPack = true)
  @StormJPA("logisticsOrderType_id")
  @StormValidator(screenRequired = true)
  public Long logisticsorder_type_id;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Расчетная дата доставки", en = "Calc Delivery Date")
  @StormJPA("view_dateCalcEnd")
  public LocalDateTime date_calc_end;

  @StormColumn(orderNum = 100, useOnEdit = false, showOnDetail = false, isPersisted = false, disableFilter = true, disableSort = true)
  @StormLang(ru = "Вложения", en = "View attachments")
  @StormCrudLookup(
      hasRecordGetter = "hasRecordViewAttachments",
      titleGetter = "titleViewAttachments",
      links = @StormEntityRef(
          lazyLinkTo = FileToEntitySummary.class,
          backFilterJS = "bf().eqUnq('!entity_id', O.id).endBf",
          tabLang = @StormLang(ru = "Вложения", en = "Attachments")
          ),
      onCloseAction = PostSaveAction.DoNothing
      )
  public String viewAttachments;

  @StormColumn(orderNum = 100, useOnEdit = false)
  @StormLang(ru = "Заявка скорректирована", en = "Is changed")
  @StormJPA("isChanged")
  public Boolean is_changed = false;

  @StormColumn(orderNum = 101, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Транспортировка РФ", en = "Shipment RF")
  @StormJPA("shipmentRF")
  @StormValidator(js = JS_VALIDATOR_SHIPMENT)
  public Boolean shipment_RF = true;

  @StormColumn(orderNum = 102, refreshFormOnChange = true)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  @StormJPA("shipmentAbroad")
  @StormValidator(js = JS_VALIDATOR_SHIPMENT)
  public Boolean shipment_abroad = false;

  @StormColumn(orderNum = 103)
  @StormLang(ru = "Таможенное оформление", en = "Customs")
  public Boolean customs = false;

  @StormColumn(orderNum = 104)
  @StormLang(ru = "Хранение", en = "Storing")
  public Boolean storing = false;

  @StormColumn(orderNum = 105)
  @StormLang(ru = "Страхование", en = "Insurance")
  @StormEntityRef(lazyLinkTo = Insurance.class, forceShortPack = true)
  public Long insurance_id;

  //TODO кандидат на перенос в LogisticsOrderVisible
  @StormColumn(orderNum = 110, useOnTable = false, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Задачи", en = "Tasks")
//TODO
//  @StormCrudLookup(
//    hasRecordGetter = "hasTasks",
//    links = @StormEntityRef(
//      lazyLinkTo = Tasks.class,
//      backFilterJS = "bf().in('id', O.бла-бла.endBf",
//      tabLang = @StormLang(ru = "Список документов", en = "Documents List")
//    )
//  )
//  @StormJPA("parentPrimaryDemandList_ids") //TODO сделать select count(*) from ... ?
  public Integer tasks_count; // Системный счетчик на выполненных комментариев-заданий по заявке

  @StormColumn(orderNum = 120)
  @StormLang(ru = "Перевыставить затраты", en = "Cost Reclaim")
  @StormJPA("costReclaim")
  public Boolean cost_reclaim = false;  // Индикатор, что по заявке необходимо выполнить процедуру перевыставления затрат


  /* Поставщик */
  @StormColumn(orderNum = 200, refreshFormOnChange = true)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormFieldGroup(fieldGroupName = VENDOR)
  @StormEntityRef(lazyLinkTo = ContractorLog.class,
    lookupShowColumns = {"str_code", "name", "taxpayer_number"},
    backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  public Long supplier_id;

  @StormColumn(orderNum = 210, refreshFormOnChange = true)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormFieldGroup(fieldGroupName = VENDOR)
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eq('!contractor_id', O.supplier_id).endBf")
  @StormJPA("supplierContract_id")
  @StormValidator(screenRequired = true)
  public Long supplier_contract_id;

  @StormColumn(useOnTable = false)
  @StormJPA("supplierContract_topContract_id")
  public Long supplier_topContract_id;

  @StormColumn(orderNum = 220)
  @StormLang(ru = "Условия поставки", en = "Delivery terms")
  @StormFieldGroup(fieldGroupName = VENDOR)
  @StormEntityRef(lazyLinkTo = Incoterm.class)
  @StormValidator(screenRequired = true)
  public Long incoterm_id;

  @StormColumn(orderNum = 230)
  @StormLang(ru = "Назначение груза", en = "Destination of the shipment")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ShippingReason.class)
  @StormValidator(screenRequired = true)
  public Long shippingReason_id;

  @StormColumn(orderNum = 231, refreshFormOnChange = true)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = GoodsOwner.class)
  @StormJPA("goodsOwner_id")
  @StormValidator(screenRequired = true)
  public Long goods_owner_id;


  /* Грузоотправитель */
  @StormColumn(orderNum = 300, refreshFormOnChange = true)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class,
    lookupShowColumns = {"str_code", "name", "taxpayer_number"},
    backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  public Long shipper_id;

  @StormColumn(orderNum = 310, widgetParms=@StormWidgetParams(create=true))
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').eqUnq('!active', true).endBf")
  @StormJPA("shipperAddress_id")
  @StormValidator(screenRequired = true)
  public Long shipper_address_id;

  @StormColumn(orderNum = 320, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузоотправителя", en = "Shipper contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContact.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true, shortPackFields = {"contractor_id","obsoleted"})
  @StormJPA("shipperContact_id")
  public Long shipper_contact_id;

  @StormColumn(orderNum = 330)
  @StormLang(ru = "E-mail грузоотправителя", en = "Shipper e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipper_contact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("shipperEmails_ids")
  public String shipper_email_ids;

  @StormColumn(orderNum = 340)
  @StormLang(ru = "Телефон грузоотправителя", en = "Shipper phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipper_contact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("shipperPhones_ids")
  public String shipper_phone_ids;


  /* Грузополучатель */
  @StormColumn(orderNum = 400, refreshFormOnChange = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class,
    lookupShowColumns = {"str_code", "name", "taxpayer_number"},
    backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  public Long receiver_id;

  @StormColumn(orderNum = 410, widgetParms=@StormWidgetParams(create=true))
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').eqUnq('!active', true).endBf")
  @StormJPA("receiverAddress_id")
  @StormValidator(screenRequired = true)
  public Long receiver_address_id;

  @StormColumn(orderNum = 420, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузополучателя", en = "Receiver contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContact.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true, shortPackFields = {"contractor_id","obsoleted"})
  @StormJPA("receiverContact_id")
  public Long receiver_contact_id;

  @StormColumn(orderNum = 430)
  @StormLang(ru = "E-mail грузополучателя", en = "Receiver e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiver_contact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("receiverEmails_ids")
  public String receiver_email_ids;

  @StormColumn(orderNum = 440)
  @StormLang(ru = "Телефон грузополучателя", en = "Receiver phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiver_contact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("receiverPhones_ids")
  public String receiver_phone_ids;

  @StormColumn(orderNum = 450, useOnEdit = false)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("shipperAddress_area_id")
  public Long shippingArea_id;

  @StormColumn(orderNum = 460, useOnEdit = false)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA("receiverAddress_area_id")
  public Long deliveryArea_id;


  /* Заказчик */
  @StormColumn(orderNum = 510, useOnEdit = false)
  @StormLang(ru = "Подразделение", en = "Customer department")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("customerContact_mlmNode_id")
  public Long customer_mlmnode_id;

  @StormColumn(orderNum = 520, refreshFormOnChange = true)
  @StormLang(ru = "Контакт", en = "Customer contact")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("customerContact_id")
  public Long customer_contact_id;

  @StormColumn(orderNum = 530, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "Customer e-mail")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  public String customer_email;

  @StormColumn(orderNum = 540, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Customer phone")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  public String customer_phone;


  /* Ответственный за планирование */
  @StormColumn(orderNum = 610, useOnEdit = false)
  @StormLang(ru = "Подразделение", en = "Planner department")
  @StormFieldGroup(fieldGroupName = PLANNER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("plannerContact_mlmNode_id")
  public Long planner_mlmnode_id;

  @StormColumn(orderNum = 620, refreshFormOnChange = true)
  @StormLang(ru = "Контакт", en = "Planner contact")
  @StormFieldGroup(fieldGroupName = PLANNER)
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("plannerContact_id")
  public Long planner_contact_id;

  @StormColumn(orderNum = 630, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "Planner e-mail")
  @StormFieldGroup(fieldGroupName = PLANNER)
  public String planner_email;

  @StormColumn(orderNum = 640, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Planner phone")
  @StormFieldGroup(fieldGroupName = PLANNER)
  public String planner_phone;



  /* Информация о грузе + Коды аналитического учета */
  @StormColumn(orderNum = 700)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean fragile = false;

  @StormColumn(orderNum = 710)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("proneToBroke")
  public Boolean prone_to_broke = false;

  @StormColumn(orderNum = 720)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("doNotTilt")
  public Boolean do_not_tilt = false;

  @StormColumn(orderNum = 730, refreshFormOnChange = true)
  @StormLang(ru = "Опасный", en = "Hazardous")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean hazardous = false;

  @StormColumn(orderNum = 740)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = DangerClasses.class, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
  @StormJPA("hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 750, refreshFormOnChange = true)
  @StormLang(ru = "Контроль штабелирования", en = "Stacking control")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("stackingControl")
  public Boolean stacking_control = false;

  @StormColumn(orderNum = 760)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("numberStackingTiers")
  @StormValidator(valGE = 0, valLE = 100)
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 770, refreshFormOnChange = true)
  @StormLang(ru = "Температурный контроль", en = "Temperature control")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("temperatureControl")
  public Boolean temperature_control = false;

  @StormColumn(orderNum = 780)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("temperatureMin")
  @StormValidator(valGE = -100, valLE = 100, js = JS_VALIDATOR_TEMPERATURE)
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 790)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("temperatureMax")
  @StormValidator(valGE = -100, valLE = 100, js = JS_VALIDATOR_TEMPERATURE)
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 800)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("shipmentName")
  @StormValidator(screenRequired = true)
  public String shipment_name;

  @StormColumn(orderNum = 810)
  @StormLang(ru = "Наименование груза (eng)", en = "Shipment name (eng)")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("shipmentNameEng")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"shipment_name_eng\", \"^[^а-яА-ЯёЁ]*$\", false, scrvName, null, null, null, null, null, null, null, null, null);}")
  public String shipment_name_eng;

  @StormColumn(orderNum = 820, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза с НДС", en = "Cost of goods with VAT")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormValidator(valGE = 0)
  public BigDecimal cost_of_goods;

  @StormColumn(orderNum = 830, showOnTable = false, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 840, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public String note;

  @StormColumn(orderNum = 850, refreshFormOnChange = true)
  @StormLang(ru = "Программа", en = "Program")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntityCodes.PR_CL + "').endBf",
    forceShortPack = true, shortPackFields = {"parent_code","id","top_id","root_code"})
  @StormValidator(screenRequired = true)
  public Long programClassification_id;

  @StormColumn(orderNum = 860, refreshFormOnChange = true, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Проект", en = "Project")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf()" +
      ".eqUnq('!top_id', O.programClassification_id)" +
      ".eq('!root_code', '" + ClassifierEntityCodes.PR_CL + "')" +
      ".endBf",
    forceShortPack = true, shortPackFields = {"parent_code","id","top_id","root_code"})
  @StormValidator(screenRequired = true)
  public Long projectClassification_id;

  @StormColumn(orderNum = 875, refreshFormOnChange = true)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class,
    lookupShowColumns = {"co_id", "number", "item_id", "sn"},
    backFilterJS = "bf().eqUnq('!co_id', O.customerorder_id).endBf",
    isMultiple = true, forceShortPack = true, shortPackFields = {"co_id", "number", "item_id", "sn"})
  public String colList_ids;

  @StormColumn(orderNum = 878)
  @StormLang(ru = "Тип потребности", en = "Type of need")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class)
  @StormJPA("deliveryObjective_id")
  @StormValidator(screenRequired = true)
  public Long delivery_objective_id;

  @StormColumn(orderNum = 910, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "ФИО руководителя заказчика", en = "Customer's leader")
  @StormFieldGroup(fieldGroupName = LEADER)
  @StormJPA("leader_personRole_stormSingleString")
  public String leader;

  @StormColumn(orderNum = 911, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Подразделение руководителя заказчика", en = "Department of customer's leader")
  @StormFieldGroup(fieldGroupName = LEADER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long leader_mlmnode_id;

  @StormColumn(orderNum = 912, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail руководителя заказчика", en = "Customer's leader e-mail")
  @StormFieldGroup(fieldGroupName = LEADER)
  public String leader_email;

  @StormColumn(orderNum = 913, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон руководителя заказчика", en = "Customer's leader phone")
  @StormFieldGroup(fieldGroupName = LEADER)
  public String leader_phone;

  @StormColumn(orderNum = 920)
  @StormLang(ru = "МВЗ", en = "Cost center")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = CostCenter.class, backFilterJS = COSTCENTER_BACK_FILTER_JS)
  @StormValidator(screenRequired = true)
  public Long costcenter_id;

  @StormColumn(orderNum = 940)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class)
  @StormJPA("analyticalObject_id")
  @StormValidator(screenRequired = true)
  public Long analytical_object_id;

  @StormColumn(orderNum = 950)
  @StormLang(ru = "Статья БДДС", en = "Cash flow bidget item")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = CashFlowBidgetItem.class)
  public Long cashflowbidgetitem_id;

  @StormColumn(orderNum = 970, refreshFormOnChange = true)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormFieldGroup(fieldGroupName = FINANCIAL_ANALYSTS)
  @StormEntityRef(lazyLinkTo = FundingSource.class)
  @StormJPA("fundingSource_id")
  @StormValidator(screenRequired = true)
  public Long funding_source_id;

  @StormColumn(orderNum = 975)
  @StormLang(ru = "Иной источник финансирования", en = "Other funding source")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormJPA("fundingSourceOther")
  public String funding_source_other;

  @StormColumn(orderNum = 980)
  @StormLang(ru = "Идентификатор ГОЗ/ГОС", en = "Government contract")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = GovernmentContract.class, isMultiple = true)
  public String governmentContracts_ids;

  @StormColumn(orderNum = 985, useOnEdit = false, isPersisted = false)
  @StormCrudLookup(
    hasRecordGetter = "hasLeverages",
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageStatus.class,
      backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf",
      tabLang = @StormLang(ru = "Статусы плеч заявки", en = "Order leverages statuses")
    )
  )
  @StormLang(ru = "Выполнено, %", en = "Completed, %")
  public BigDecimal completion_rate;

  @StormColumn(orderNum = 990, useOnEdit = false)
  @StormLang(ru = "Финансовый контролер", en = "Comptroller")
  @StormFieldGroup(fieldGroupName = COMPTROLLER)
  @StormJPA("economist_personRole_stormSingleString")
  public String economist;

  @StormColumn(orderNum = 991, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подразделение финансового контролера", en = "Comptroller department")
  @StormFieldGroup(fieldGroupName = COMPTROLLER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long economist_mlmnode_id;

  @StormColumn(orderNum = 992, useOnEdit = false)
  @StormLang(ru = "E-mail финансового контролера", en = "Comptroller e-mail")
  @StormFieldGroup(fieldGroupName = COMPTROLLER)
  public String economist_email;

  @StormColumn(orderNum = 993, useOnEdit = false)
  @StormLang(ru = "Телефон финансового контролера", en = "Comptroller phone")
  @StormFieldGroup(fieldGroupName = COMPTROLLER)
  public String economist_phone;

  @StormColumn(orderNum = 1010)
  @StormLang(ru = "Доставка силами поставщика", en = "Delivery by supplier")
  public Boolean deliveryBySupplier = false;

  @StormColumn(orderNum = 1020)
  @StormLang(ru = "Отгрузка со склада силами поставщика", en = "Shipment by supplier")
  public Boolean shipmentBySupplier = false;

  @StormColumn(orderNum = 1030, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Дата начала исполнения", en = "Actual start date")
  public LocalDateTime date_actual_start;

  @StormColumn(orderNum = 1040, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Дата завершения исполнения", en = "Actual end date")
  public LocalDateTime date_actual_end;

  @StormColumn(orderNum = 1150, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormFieldGroup(fieldGroupName = LogisticsOrder.ANALYTICS)
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(orderNum = 1160, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  @StormFieldGroup(fieldGroupName = LogisticsOrder.ANALYTICS)
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmountBasicCurrency;


  @StormColumn(orderNum = 2010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderInvoice.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = INVOICES)
  @StormLang(ru = "Товарные накладные/инвойсы", en = "Invoices")
  public String invoices;

  @StormColumn(orderNum = 2020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderPackages.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  @StormColumn(orderNum = 2040, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderChildren.class,
        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = ADDITIONAL_ORDERS)
  @StormLang(ru = "Дополнительные заявки", en = "Additional orders")
  public String children;

  @StormColumn(orderNum = 2050, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      blockDetailedView = false,
      links = @StormEntityRef(
        lazyLinkTo = JobLeverage.class,
        backFilterJS = "bf().eqUnq('!primarydemand_id', O.id || 0).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = ROUTE)
  @StormLang(ru = "Маршрут", en = "Order route")
  public String order_route;

  @StormColumn(orderNum = 2060, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = VoucherLine.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = VOUCHER_LINES)
  @StormLang(ru = "Строки Актов", en = "Voucher lines")
  public String voucherLines;


  @StormColumn(orderNum = 3000, isPersisted = false, useOnTable = false, useOnCopy = true)
  @StormLang(ru = "Копировать строку", en = "Copy line")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormValidator(screenRequired = true)
  public Long copyFrom_id;

  @StormColumn(useOnTable = false)
  public String coloredStatusLogisticsorderType;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean hasLeverages;

  @Override
  public Long getCopyFrom_id() {
    return copyFrom_id;
  }

  @Override
  public void setCopyFrom_id(Long copyFrom_id) {
    this.copyFrom_id = copyFrom_id;
  }

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean isMyDivision;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Boolean isArchive = false;  //Архивная заявка

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long leader_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long economist_id;

  private Long old_item_id;

  public boolean hasCost = false; //TRUE если стоимость груза без НДС > 0

  public String getWorkflowStep_colorClass_code() {
    IDataSource ds = getDataSource();
    if (ScmoTools.isNotEmptyId(this.id)) {
      boolean expiredApproval = ds.executeInCommonTransaction((em, l) -> {
        LogisticsOrderEntity ord = em.find(LogisticsOrderEntity.class, this.id);
        List<JobComponentLogisticViewEntity> lgjcViews = ord.getJcLogViews().stream()
          .filter(jc -> jc.getJobcomponent().getBomLevel() > 1 &&
            jc.getJobComponentLogistic().getExtensionType().equals(LEVERAGE))
          .collect(Collectors.toList());
        for(JobComponentLogisticViewEntity jc:lgjcViews) {
          if (!jc.getJobcomponent().getJobSteps().isEmpty()) {
            JobStepEntity js = jc.getJobcomponent().getJobSteps().get(0);
            if (js != null && js.getStatus() != null) {
              Status  status = StormEntity.findByIDRO(Status.class, js.getStatus().getId());
              assert status != null;
              if (status.is_stopped) {
                return true;
              }
              if (status.is_approving) {
                BigDecimal approvalTime = ord.getLogisticsOrderType() != null ? ord.getLogisticsOrderType().getApprovalTime() : null;
                if(approvalTime != null && jc.getJobComponentLogistic().getDateApprovalStart() != null &&
                  LocalDateTime.now()
                    .isAfter(jc.getJobComponentLogistic().getDateApprovalStart()
                      .plusMinutes(approvalTime.multiply(BigDecimal.valueOf(60)).longValue()))){
                  return true;
                }
              }
            }

          }
        }
        return false;
      }, null);
      if (expiredApproval) {
        return ColorClass.base_red.getCode();
      }
    }
    return this.workflowStep_colorClass_code;
  }

  @JsonIgnore
  @Override
  public Predicate<MetaEntityField> getFieldsFilter() {
    return COPY_FILTER_WITHOUT_USEONCOPY_CONDITION;
  }


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    List<String> pdMefs = MetaEntityField.getEntityBaseColumns(PrimaryDemand.class).stream()
      .map(col -> col.field_name).collect(Collectors.toList());
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
        break;
      case "workflowStep_id":
        mef.order_num = 25;
        mef.show_on_detail = false;
        break;
      case "date_due":
        mef.order_num = 40;
        mef.use_on_edit = true;
        mef.use_on_create = true;
        mef.show_on_table = true;
        mef.use_on_table = true;
        mef.columnNameRU = "Утвержденная дата доставки";
        mef.wdg_pars = new StormWidgetParamsMeta().assignCastTo(StormWidgetParams.CastToOption.startOf).toJson();
        break;
      case "status_id":
        mef.order_num = 60;
        mef.use_on_create = false;
        mef.use_on_edit = false;
        mef.use_on_copy = false;
        mef.show_on_table = true;
        mef.use_on_table = true;
        mef.columnNameRU = "Статус заявки";
        break;
      case "routerevision_id":
        mef.order_num = 70;
        mef.use_on_create = false;
        mef.use_on_edit = false;
        mef.use_on_copy = false;
        mef.show_on_table = true;
        mef.use_on_table = true;
        mef.back_filter_js = "bf()" +
          ".eq('!itemtype_code', '" + ItemTypeEntity.Codes.STANDARD_ROUTES + "')" +
          ".eq('!route_type', '" + Route.ROUTE_TYPE.LOGISTIC_ROUTE.name() + "')" +
          ".endBf";
        mef.columnNameRU = "Маршрут";
        mef.ref_entity = Optional.ofNullable(MetaEntity.getForEntityClass(RouteRevisionLog.class)).map(i -> i.id).orElse(null);
        break;
      case "customerorder_id":
        mef.order_num = 870;
        mef.group_name = ANALYTICS;
        mef.refreshFormOnChange = true;
        mef.columnNameRU = "Номер заказа";
        break;
      default:
        if (pdMefs.contains(mef.field_name)) {
          mef.use_on_create = false;
          mef.use_on_edit = false;
          mef.use_on_table = false;
          mef.use_on_lookup = false;
        }
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    LogisticsOrderService loService = Storm.getBean(LogisticsOrderService.class);

    if (ScmoTools.isNotEmptyId(entId)) {
      mefs.forEach(mef -> {
        if (TRUE.equals(this.isArchive)) {
          mef.use_on_edit = false;
        } else {
          switch (mef.field_name) {
            case "funding_source_other":
              mef.use_on_edit = mef.is_screen_required = (mef.use_on_edit && isEditableFSO());
              break;
            case "shipper_address_id":
            case "shipper_contact_id":
              mef.use_on_edit = (mef.use_on_edit && this.shipper_id != null);
              break;
            case "receiver_address_id":
            case "receiver_contact_id":
              mef.use_on_edit = (mef.use_on_edit && this.receiver_id != null);
              break;
            case "hazard_class_id":
              mef.use_on_edit = mef.is_screen_required = (mef.use_on_edit && this.hazardous != null && this.hazardous);
              break;
            case "number_stacking_tiers":
              mef.use_on_edit = mef.is_screen_required = (mef.use_on_edit && this.stacking_control != null && this.stacking_control);
              break;
            case "temperature_min":
            case "temperature_max":
              mef.use_on_edit = mef.is_screen_required = (mef.use_on_edit && this.temperature_control != null && this.temperature_control);
              break;
            case "insurance_id":
              loService.overrideCol(mef, this);
              break;
          }
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    IEmployeeService empService = Storm.getBean(IEmployeeService.class);

    switch (fieldName) {
      case "customer_contact_id":
        this.customer_email = null;
        this.customer_phone = null;
        this.customer_mlmnode_id = null;
      case "planner_contact_id":
        if (this.planner_contact_id != null) {
          UserEntity userEn =
          		ds.executeInCommonTransaction((em, l) ->
          		empService.getUserByEmployeeMap(Arrays.asList(planner_contact_id), em).get(planner_contact_id)
          		, null);

          if (userEn != null) {
            this.planner_email = userEn.getEmail();
            this.planner_phone = userEn.getPhone();
          }
          Employee empl = StormEntity.findByIDRO(Employee.class, this.planner_contact_id);
          if (empl != null) {
            this.planner_mlmnode_id = empl.mlm_node_id;
          }
        } else {
          this.planner_email = null;
          this.planner_phone = null;
          this.planner_mlmnode_id = null;
        }
        break;
      case "programClassification_id":
        this.projectClassification_id = null;
        break;
      case "projectClassification_id":
        if (this.programClassification_id == null && this.projectClassification_id != null) {
          this.programClassification_id = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ClassifierEntity.class, this.projectClassification_id))
            .map(ClassifierEntity::getTop).filter(Objects::nonNull)
            .map(EntityBase::getId).orElse(null), null);
        }
        break;
      case "supplier_id":
        this.supplier_contract_id = null;
        break;
      case "supplier_contract_id":
        if (this.supplier_contract_id != null) {
          Contract contract = StormEntity.findByIDRO(Contract.class, this.supplier_contract_id);
          if (contract != null) {
            if (this.supplier_id == null) {
              this.supplier_id = contract.contractor_id;
            }
            this.governmentContracts_ids = contract.government_contract_id.getVal(contract).val.toString();
          }
        }
        break;
      case "shipper_id":
        this.shipper_contact_id = null;
        this.shipper_address_id = null;
        this.shipper_email_ids = null;
        this.shipper_phone_ids = null;
        break;
      case "shipper_contact_id":
        if (this.shipper_contact_id == null) {
          this.shipper_email_ids = null;
          this.shipper_phone_ids = null;
        } else {
          this.shipper_email_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.shipper_contact_id)).map(Object::toString).orElse(null);
          this.shipper_phone_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.shipper_contact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "receiver_id":
        this.receiver_contact_id = null;
        this.receiver_address_id = null;
        this.receiver_email_ids = null;
        this.receiver_phone_ids = null;
        break;
      case "receiver_contact_id":
        if (this.receiver_contact_id == null) {
          this.receiver_email_ids = null;
          this.receiver_phone_ids = null;
        } else {
          this.receiver_email_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.receiver_contact_id)).map(Object::toString).orElse(null);
          this.receiver_phone_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.receiver_contact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "shipment_RF":
        if (TRUE.equals(this.shipment_RF)) {
          this.shipment_abroad = false;
        }
        break;
      case "shipment_abroad":
        if (TRUE.equals(this.shipment_abroad)) {
          this.shipment_RF = false;
        }
        break;
      case "customerorder_id":
        this.colList_ids = null;
        break;
      case "colList_ids":
        setCustomerOrderId(ds);
        break;
      case "hazardous":
        if (!TRUE.equals(this.hazardous)) {
          this.hazard_class_id = null;
        }
        break;
      case "stacking_control":
        if (!TRUE.equals(this.stacking_control)) {
          this.number_stacking_tiers = null;
        }
        break;
      case "temperature_control":
        if (!TRUE.equals(this.temperature_control)) {
          this.temperature_min = this.temperature_max = null;
        }
        break;
    }

    cols.forEach(col -> {
      switch (col.field_name) {
        case "shipper_address_id":
        case "shipper_contact_id":
          col.use_on_edit = (col.use_on_edit && this.shipper_id != null);
          break;
        case "receiver_address_id":
        case "receiver_contact_id":
          col.use_on_edit = (col.use_on_edit && this.receiver_id != null);
          break;
        case "funding_source_other":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && isEditableFSO());
          if (!col.use_on_edit) {
            this.funding_source_other = null;
          }
          break;
        case "hazard_class_id":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && this.hazardous != null && this.hazardous);
          break;
        case "number_stacking_tiers":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && this.stacking_control != null && this.stacking_control);
          break;
        case "temperature_min":
        case "temperature_max":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && this.temperature_control != null && this.temperature_control);
          break;
//        case "customerorder_id":
//          col.use_on_edit = (col.use_on_edit && (StringUtils.isBlank(this.colList_ids) || this.customerorder_id != null));
//          break;
      }
    });
    return cols;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    if (ScmoTools.isNotEmptyId(this.id) && isDisabledByAuthConditions(usr)) {
      entityConfigMeta.setDisableEdit(true);
      entityConfigMeta.setDisableSave(true);
    }
  }

  @Override
  public StormStepBoxMeta buildStepBoxMeta(String fldName, Locale locale, UserBase usr) {
    StormStepBoxMeta stepBoxMeta = super.buildStepBoxMeta(fldName, locale, usr);

    if (isDisabledByAuthConditions(usr)) {
      for (StormStepBoxMeta.Step s : stepBoxMeta.getSteps()) {
        if (Objects.equals(s.getId(), stepBoxMeta.getCurrentStepId())) {
          continue;
        }
        if (s.getChild() != null && !s.getChild().isEmpty()) {
          s.getChild().forEach(ch -> ch.setEnabled(false));
        } else {
          s.setEnabled(false);
        }
      }
    }
    return stepBoxMeta;
  }

  @JsonIgnore
  private static IScmoSecurity getScmoSecurityService() {
    return Storm.getBean(IScmoSecurity.class);
  }

  private boolean isDisabledByAuthConditions(UserBase usr) {
    return !getScmoSecurityService()
      .getDisabledByAuthConditions(this.getClass(), Arrays.asList(this.id), SecurityACLs.EDIT, usr.id)
      .isEmpty();
  }

  private boolean isEditableFSO() {
    FundingSource fundingSource = null;
    if (this.funding_source_id != null) {
      fundingSource = StormEntity.findByIDRO(FundingSource.class, this.funding_source_id);
    }
    return fundingSource != null && FundingSourceEntity.Codes.OTHER.equals(fundingSource.str_code);
  }

  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    LogisticsOrder m = (LogisticsOrder) super.initRecord(copyFromId, usr, locale);
    IDataSource ds = Storm.getBean(IDataSource.class);
    m.logisticsorder_type_id = ds.executeInCommonTransaction((em, l) -> em
      .createQuery("select e.id from LogisticsOrderTypeEntity e where e.code = :code", Long.class)
      .setParameter("code", LogisticsOrderTypeEntity.Codes.PLANNED)
      .getResultStream().findAny().orElse(null), null);
    return m;
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    if (colSearch == null) {
      colSearch = new Search();
    }

    SearchElement elMode = colSearch.deleteSearchElement("!view_mode", Eq.class);
    if (elMode != null) {
      switch (elMode.readFilterValFS(PurchasePlanConf.class)) {
        case LogisticsOrderConf.VIEW_MODE.CONST.MY:
          colSearch.eqUnquoted("!created_by", usr.id);
          break;
        case LogisticsOrderConf.VIEW_MODE.CONST.MY_DIVISION:
          colSearch.eqUnquoted("!isMyDivision", true);
          break;
      }
    }
    return colSearch;
  }

  @Override
  public void entity2Model(PrimaryDemandEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    LogisticsOrderEntity line = (LogisticsOrderEntity) entity;
    this.hasCost = line.getLogOrderInvoiceList().stream()
      .anyMatch(f -> f.getAmount() != null && f.getAmount().compareTo(BigDecimal.ZERO) > 0);
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends PrimaryDemandEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    List<Long> ids = entities.stream().map(e -> e.getId()).collect(Collectors.toList());
    if (ids.size() == 0) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    int limit = 15000;
    em.createQuery("select e from LogisticsOrderEntity e " +
      " left join fetch e.view " +
      " left join fetch e.supplier " +
      " left join fetch e.supplierContract " +
      " left join fetch e.shipper " +
      " left join fetch e.logisticsOrderType " +
      " left join fetch e.colList " +
      " where e.id in (:ids) ", LogisticsOrderEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from LogisticsOrderEntity e " +
      " left join fetch e.programClassification " +
      " left join fetch e.projectClassification " +
      " left join fetch e.logOrderInvoiceList " +
      " where e.id in (:ids) ", LogisticsOrderEntity.class)
      .setParameter("ids", ids)
      .getResultList();

    em.createQuery("select e from LogisticsOrderEntity e " +
      " left join fetch e.receiverContact receiverContact " +
      " left join fetch receiverContact.poaList " +
      " where e.id in (:ids) ", LogisticsOrderEntity.class)
      .setParameter("ids", ids)
      .getResultList();

    em.createQuery("select e from LogisticsOrderEntity e " +
        " left join fetch e.shipperContact shipperContact " +
        " left join fetch shipperContact.poaList " +
      " where e.id in (:ids) ", LogisticsOrderEntity.class)
      .setParameter("ids", ids)
      .getResultList();

    List<LogisticsOrderEntity> lgOreders = em.createQuery("select e from LogisticsOrderEntity e " +
      " left join fetch e.jcLogViews jcLogViews " +
      " left join fetch jcLogViews.jobcomponent " +
      " left join fetch jcLogViews.jobComponentLogistic " +
      " where e.id in (:ids) ", LogisticsOrderEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    List<Long> jcIds = lgOreders.stream()
      .flatMap(ord -> ord.getJcLogViews().stream())
      .map(v -> v.getJobcomponent().getId()).collect(Collectors.toList());
    if (!jcIds.isEmpty()) {
      JPAHelper.splitInSelect(JobComponentEntity.class,
      "select e from JobComponentEntity e left join fetch e.jobSteps " +
        " where e.id in (:ids)", "ids",
        jcIds, limit, null, null, em);
    }

  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends PrimaryDemandEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }
    IEmployeeService empService = Storm.getBean(IEmployeeService.class);

    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    Long userMlmNodeId = null;
    if (usr != null && usr.findEmployee() != null) {
      userMlmNodeId = usr.findEmployee().mlm_node_id;
    }

    List<Long> customerIds = models.parallelStream()
      .map(m -> ((LogisticsOrder) m).customer_contact_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, UserEntity> customerUserMap = empService.getUserByEmployeeMap(customerIds, em);

    List<Long> plannerIds = models.parallelStream()
      .map(m -> ((LogisticsOrder) m).planner_contact_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, UserEntity> plannerUserMap = empService.getUserByEmployeeMap(plannerIds, em);

    List<Long> leaderIds = models.parallelStream()
      .map(m -> ((LogisticsOrder) m).leader_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, EmployeeEntity> leaderEmplMap = empService.getEmployeeByUserMap(leaderIds, em);

    List<Long> economistIds = models.parallelStream()
      .map(m -> ((LogisticsOrder) m).economist_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, EmployeeEntity> economistEmplMap = empService.getEmployeeByUserMap(economistIds, em);

    SystemParams systemParams = SystemParams.obtainRO();
    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = em
      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));
    Map<Long, List<TransportationLogViewEntity>> leverageMap = em
      .createQuery("select e from TransportationLogViewEntity e " +
        "join fetch e.firstJobstep js " +
        "where e.bomLevel > 1 and e.logisticsorder.id in (:ids) " +
        "  and e.jobComponentLogistic.extensionType = :type", TransportationLogViewEntity.class)
      .setParameter("ids", ids)
      .setParameter("type", LEVERAGE)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsorder().getId()));
    Map<Long, List<LeverageDocumentPackageEntity>> pckMap = em
      .createQuery("select e.logisticsOrder.id, e from LeverageDocumentPackageEntity e " +
        "where e.logisticsOrder.id in (:ids)", Object[].class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(o -> (Long) o[0],
        Collectors.mapping(o -> (LeverageDocumentPackageEntity) o[1], Collectors.toList())));

    Map<Long, String> loTypeMap = entities.parallelStream()
      .map(e -> ((LogisticsOrderEntity) e).getLogisticsOrderType()).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, LogisticsOrderTypeEntity::getCode, (f, s) -> f));

    for (StormEntity model : models) {
      LogisticsOrder m = (LogisticsOrder) model;
      if (m.customer_contact_id != null && customerUserMap.containsKey(m.customer_contact_id)) {
        UserEntityBase user = customerUserMap.get(m.customer_contact_id);
        m.customer_email = user.getEmail();
        m.customer_phone = user.getPhone();
      }
      if (m.planner_contact_id != null && plannerUserMap.containsKey(m.planner_contact_id)) {
        UserEntityBase user = plannerUserMap.get(m.planner_contact_id);
        m.planner_email = user.getEmail();
        m.planner_phone = user.getPhone();
      }
      if (m.leader_id != null && leaderEmplMap.containsKey(m.leader_id)) {
        if (leaderEmplMap.get(m.leader_id).getMlmNode() != null) {
          m.leader_mlmnode_id = leaderEmplMap.get(m.leader_id).getMlmNode().getId();
        }
      }
      if (m.economist_id != null && economistEmplMap.containsKey(m.economist_id)) {
        if (economistEmplMap.get(m.economist_id).getMlmNode() != null) {
          m.economist_mlmnode_id = economistEmplMap.get(m.economist_id).getMlmNode().getId();
        }
      }
      m.isMyDivision = m.customer_mlmnode_id == userMlmNodeId || m.planner_mlmnode_id == userMlmNodeId;
      if (invoiceMap.containsKey(m.id)) {
        List<Long> currs = invoiceMap.get(m.id).stream()
          .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
          .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          m.currency_id = currs.get(0);
          m.cost_of_goods = invoiceMap.get(m.id).stream()
            .map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
          m.currency_id = systemParams.currency_id;
          m.cost_of_goods = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
            new Search().eqUnquoted("logisticsorder_id", m.id)).stream()
            .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
      }
      m.hasLeverages = leverageMap.containsKey(m.id);
      m.completion_rate = BigDecimal.ZERO;
      if (m.hasLeverages) {
        List<TransportationLogViewEntity> leverages = leverageMap.get(m.id);
        BigDecimal productionTimeTotal = leverages.stream()
          .map(l -> l.getFirstJobstep().getProductionTime()).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (productionTimeTotal.compareTo(BigDecimal.ZERO) != 0) {
          BigDecimal productionTimeCompleted = leverages.stream()
            .map(TransportationLogViewEntity::getFirstJobstep)
            .filter(js -> js.getStatus() != null && js.getStatus().getIsCompleted())
            .map(JobStepEntity::getProductionTime).filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
          m.completion_rate = productionTimeCompleted.divide(productionTimeTotal, 2, BigDecimal.ROUND_DOWN).multiply(NumbersHelper.ONE_HUNDRED);
        }
        m.date_actual_start = leverages.stream()
          .filter(lv
            -> lv.getIsFirstLeverage()
            && lv.getDocument() != null && lv.getDocument().getDateActualStart() != null)
          .map(lv -> lv.getDocument().getDateActualStart())
          .findAny().orElse(null);
        m.date_actual_end = leverages.stream()
          .filter(lv
            -> lv.getBomLevel() != null && lv.getBomLevel() == 2
            && lv.getDocument() != null && lv.getDocument().getDateActualEnd() != null)
          .map(lv -> lv.getDocument().getDateActualEnd())
          .findAny().orElse(null);
      }
      if (pckMap.containsKey(model.id)) {
        List<LeverageDocumentPackageEntity> pcks = pckMap.get(model.id);
        m.totalServicesAmountBasicCurrency = pcks.stream()
          .map(LeverageDocumentPackageEntity::getTotalServicesAmountBasicCurrency).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
        m.totalServicesAmount = pcks.stream()
          .map(LeverageDocumentPackageEntity::getTotalServicesAmount).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
      }
      if (m.logisticsorder_type_id != null && loTypeMap.containsKey(m.logisticsorder_type_id)) {
        m.coloredStatusLogisticsorderType = LogisticsOrderTypeEntity.Codes.EMERGENCY.equals(loTypeMap.get(m.logisticsorder_type_id))
          ? ColorClass.base_red.getCode() : "";
      }
    }
  }

  @Override
  public void validateBeforeSave(PrimaryDemandEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    StormResult res;
    IDataSource ds = appContext.getBean(IDataSource.class);
    LogisticDefaults defaults = LogisticDefaults.obtainRO();

    if (this.isJustCreated) {
      if (this.status_id == null) {
        this.status_id = getInitStatusId(usr);
        if (this.status_id == null) {
          String msg = LangRU.get(StatusTransition.ERR_STATUS_INIT);
          throw new ApplicationException(msg);
        }
      }
      if (this.customer_contact_id == null && usr != null) {
        UserEntity user = em.find(UserEntity.class, usr.id);
        if (user != null && user.getEmployee() != null) {
          this.customer_contact_id = user.getEmployee().getId();
        }
      }
      if (this.insurance_id == null) {
        this.insurance_id = Insurance.getDefaultRecordId();
      }
      if (this.delivery_objective_id == null) {
        this.delivery_objective_id = DeliveryObjective.getDefaultRecordId();
      }
      if (this.goods_owner_id == null) {
        this.goods_owner_id = GoodsOwner.getDefaultRecordId();
      }
      if (this.costcenter_id == null) {
        this.costcenter_id = CostCenter.getDefaultRecordId();
      }
      if (this.analytical_object_id == null) {
        this.analytical_object_id = AnalyticalObject.getDefaultRecordId();
      }
      if (this.cashflowbidgetitem_id == null) {
        this.cashflowbidgetitem_id = CashFlowBidgetItem.getDefaultRecordId();
      }
      if (this.funding_source_id == null) {
        this.funding_source_id = FundingSource.getDefaultRecordId();
      }
    }
    if (!this.isJustCreated) {
      this.old_item_id = entity.getItem().getId();
    }
    if (this.getQty() == null) {
      this.setQty(BigDecimal.ONE);
    }
    if (!TRUE.equals(this.hazardous)) {
      this.hazard_class_id = null;
    }
    if (!TRUE.equals(this.stacking_control)) {
      this.number_stacking_tiers = null;
    }
    if (!TRUE.equals(this.temperature_control)) {
      this.temperature_min = this.temperature_max = null;
    }

    if (ScmoTools.isNotEmptyId(this.copyFrom_id)) {
      this.date_receive = null;
    }
    if (this.isJustCreated) {
      if (this.demand_type == null) {
        this.demand_type = DEMAND_TYPE.LOG.name();
      }
    }
    if (this.routerevision_id != null) {
      RouteRevisionLog revision = StormEntity.findByIDRO(RouteRevisionLog.class, this.routerevision_id);
      if (revision != null) {
        this.item_id = revision.item_id;
      }
    }
    if (this.item_id == null) {
      if (defaults != null && defaults.item_id != null) {
        this.item_id = defaults.item_id;
      } else {
        res = StormResult.processError(StormResult.Action.SAVE, usr, false,
          String.format(LangRU.get(LogisticDefaults.ERR_EMPTY_DEFAULTS)));
        throw new ApplicationException(res);
      }
    }
    if (this.customerorder_id != null && StringUtils.isNotBlank(this.colList_ids)) {
      Boolean mismatch = em
        .createQuery("select e.id from CustomerOrderLineEntity e " +
          "where e.customerorder.id <> :coId " +
          "  and e.id in (:ids)", Long.class)
        .setParameter("coId", this.customerorder_id)
        .setParameter("ids", ScmoTools.StringToIds(this.colList_ids))
        .getResultStream().findAny().isPresent();
      if (mismatch) {
        this.colList_ids = null;
      }
    }
    setCustomerOrderId(ds);
    if (this.programClassification_id == null) {
      this.projectClassification_id = null;
    }
    if (this.shipper_id == null) {
      this.shipper_address_id = null;
      this.shipper_contact_id = null;
    }
    if (this.receiver_id == null) {
      this.receiver_address_id = null;
      this.receiver_contact_id = null;
    }
    if (this.temperature_control == null || !this.temperature_control) {
      this.temperature_min = null;
      this.temperature_max = null;
    }
    if (this.stacking_control == null || !this.stacking_control) {
      this.number_stacking_tiers = null;
    }
    if (this.mlm_node_id == null && defaults != null) {
      this.mlm_node_id = defaults.site_id;
    }
    if (this.mlm_node_id == null) {
      Long mlmnodeId = this.customer_mlmnode_id; //TODO выяснить причину почему this.customer_mlmnode_id == null
      if (mlmnodeId == null && this.created_by != null) {
        User createdByUser = StormEntity.findByIDRO(User.class, this.created_by);
        if (createdByUser != null) {
          Employee empl = createdByUser.findEmployee();
          mlmnodeId = empl != null ? empl.mlm_node_id : null;
        }
      }
      if (mlmnodeId != null) {
        Long finalMlmNodeId = mlmnodeId;
        this.mlm_node_id = Optional
          .ofNullable(em.find(MlmNodeEntity.class, finalMlmNodeId))
          .map(MlmNodeEntity::getSite).filter(Objects::nonNull).map(EntityBase::getId).orElse(null);
      }
    }
    Status status = Status.findByIDRO(Status.class, this.status_id);
    if (status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_APPROVED) < 0) {
      this.checkChangeItem = false; //Не проверять изменение ТМЦ в строке до утверждения заявки
    }

    // Проверка актуальности справочных данных
    if (this.copyFrom_id != null) {
      this.insurance_id = checkIfActive(this.insurance_id, InsuranceEntity.class, DictEntityBase::isObsoleted, true, em);
      this.logisticsorder_type_id = checkIfActive(this.logisticsorder_type_id, LogisticsOrderTypeEntity.class, DictEntityBase::isObsoleted, true, em);
      this.hazard_class_id = checkIfActive(this.hazard_class_id, DangerClassesEntity.class, DictEntityBase::isObsoleted, true, em);
      this.analytical_object_id = checkIfActive(this.analytical_object_id, AnalyticalObjectEntity.class, DictEntityBase::isObsoleted, true, em);
      this.cashflowbidgetitem_id = checkIfActive(this.cashflowbidgetitem_id, CashFlowBidgetItemEntity.class, DictEntityBase::isObsoleted, true, em);
      this.costcenter_id = checkIfActive(this.costcenter_id, CostCenterEntity.class, DictEntityBase::isObsoleted, true, em);
      this.funding_source_id = checkIfActive(this.funding_source_id, FundingSourceEntity.class, DictEntityBase::isObsoleted, true, em);
      this.incoterm_id = checkIfActive(this.incoterm_id, IncotermEntity.class, DictEntityBase::isObsoleted, true, em);
      this.delivery_objective_id = checkIfActive(this.delivery_objective_id, DeliveryObjectiveEntity.class, DictEntityBase::isObsoleted, true, em);
      this.goods_owner_id = checkIfActive(this.goods_owner_id, GoodsOwnerEntity.class, DictEntityBase::isObsoleted, true, em);
      this.shipper_id = checkIfActive(this.shipper_id, ContractorEntity.class, ContractorEntity::getActive, false, em);
      this.receiver_id = checkIfActive(this.receiver_id, ContractorEntity.class, ContractorEntity::getActive, false, em);
      this.supplier_id = checkIfActive(this.supplier_id, ContractorEntity.class, ContractorEntity::getActive, false, em);
      this.shipper_contact_id = checkIfActive(this.shipper_contact_id, ContractorContactEntity.class, ContractorContactEntity::isObsoleted, true, em);
      this.receiver_contact_id = checkIfActive(this.receiver_contact_id, ContractorContactEntity.class, ContractorContactEntity::isObsoleted, true, em);
      this.shipper_address_id = checkIfActive(this.shipper_address_id, ContractorAddressEntity.class, ContractorAddressEntity::getActive, false, em);
      this.receiver_address_id = checkIfActive(this.receiver_address_id, ContractorAddressEntity.class, ContractorAddressEntity::getActive, false, em);
      this.programClassification_id = checkIfActive(this.programClassification_id, ClassifierEntity.class, ClassifierEntity::isObsoleted, true, em);
      this.projectClassification_id = checkIfActive(this.projectClassification_id, ClassifierEntity.class, ClassifierEntity::isObsoleted, true, em);
      this.supplier_contract_id = checkIfActive(this.supplier_contract_id, Contract.class, Contract::getIsActual, false);
    }

    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }


  private <T extends EntityBase> Long checkIfActive(Long objectId, Class<T> entityClass,
                                                    Function<T, Boolean> statusCheckFunction, boolean isStatusInverted, EntityManager em) {
    if (objectId != null) {
      Boolean status = Optional.ofNullable(em.find(entityClass, objectId))
        .map(statusCheckFunction)
        .orElse(false);
      boolean isObsolete = isStatusInverted == status;
      if (isObsolete) {
        return null;
      }
    }
    return objectId;
  }

  private <T extends StormEntity> Long checkIfActive(Long objectId, Class<T> clazz,
                                                     Function<T, Boolean> statusCheckFunction, boolean isStatusInverted) {
    if (objectId != null) {
      Boolean status = StormEntity.byIDRO(clazz, objectId)
        .map(statusCheckFunction)
        .orElse(false);
      boolean isObsolete = isStatusInverted == status;
      if (isObsolete) {
        return null;
      }
    }
    return objectId;
  }

  @Override
  public void beforeDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);
    if (this.isFromCRUD && TRUE.equals(this.isArchive)) {
      throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
        ERR_DELETE_ARCHIVE, null));
    }
    if (this.parent_primarydemand_id != null) {
      LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, this.id);
      if (logisticsOrder != null &&
        logisticsOrder.getChildPrimaryDemands() != null && logisticsOrder.getParentPrimaryDemand() != null) {
        List<LogisticsOrderEntity> childList = logisticsOrder.getChildPrimaryDemands();
        List<LogisticsOrderEntity> archChild = childList.stream()
          .filter(LogisticsOrderEntity::getIsArchive).collect(Collectors.toList());
        for (LogisticsOrderEntity lo : archChild) {
          lo.setParentPrimaryDemand(logisticsOrder.getParentPrimaryDemand());
        }
        childList.removeAll(archChild);
        logisticsOrder.setChildPrimaryDemands(childList);
      }
    }
    UniversalReportLine.asList(UniversalReportLine.class, null, "", new Search().eqUnquoted("logisticsorder_id", this.id))
            .forEach(line -> {
              StormResult res = line.delete(usr, true, true, context);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res);
              }
            });
  }

  private void setCustomerOrderId(IDataSource ds) {
    if (this.customerorder_id == null && StringUtils.isNotBlank(this.colList_ids)) {
      List<Long> coIds = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select distinct e.customerorder.id from CustomerOrderLineEntity e " +
          "where e.id in (:ids)", Long.class)
        .setParameter("ids", ScmoTools.StringToIds(this.colList_ids))
        .getResultList(), null);
      if (coIds.size() == 1) {
        this.customerorder_id = coIds.get(0);
      }
    }
  }

  @Override
  public void afterSave(PrimaryDemandEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (this.isJustCreated && ScmoTools.isNotEmptyId(this.copyFrom_id)) {
      List<LogisticsOrderPackages> packageList = StormEntity.asList(LogisticsOrderPackages.class, usr, "",
        new Search().eqUnquoted("logisticsorder_id", this.copyFrom_id));
      for (LogisticsOrderPackages fromPck : packageList) {
        LogisticsOrderPackages toPck = StormEntity.copyEntity(fromPck, new LogisticsOrderPackages(), f -> true);
        toPck.logisticsorder_id = this.id;
        toPck.containerIdentifier = null;
        StormResult res = toPck.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }
    if (!this.isJustCreated) {
      PrimaryDemandService primaryDemandService = appContext.getBean(PrimaryDemandService.class);
      JobComponentService jobComponentService = appContext.getBean(JobComponentService.class);
      if (!Objects.equals(this.item_id, this.old_item_id)) {
        jobComponentService.deleteByPD(this.id); //удалить ПСИ
        primaryDemandService.setQty(entity, this.getQty(), false); //здесь создается компонент 1-го уровня
        em.flush();
      }

      for (JobLeverage leverage : this.lstJobLeverage()) {
        boolean changed = false;
        if (Objects.equals(this.shipper_id, leverage.shipper_id)) {
          leverage.shipperContact_id = this.shipper_contact_id;
          leverage.shipperEmails_ids = this.shipper_email_ids;
          leverage.shipperPhones_ids = this.shipper_phone_ids;
          changed = true;
        }
        if (Objects.equals(this.receiver_id, leverage.receiver_id)) {
          leverage.receiverContact_id = this.receiver_contact_id;
          leverage.receiverEmails_ids = this.receiver_email_ids;
          leverage.receiverPhones_ids = this.receiver_phone_ids;
          changed = true;
        }
        if (changed) {
          leverage.updateDocument = true;
          StormResult res = leverage.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }
    }
    super.afterSave(entity, httpRequest, context, em, appContext, usr);
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
    LogisticsOrderService loService = appContext.getBean(LogisticsOrderService.class);
    return Lists.newArrayList(
      new StormModalAction(
        ROUTE_SELECTION_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ROUTE_SELECTION_ACTION)),
        LogisticsRouteSelectModal.class),

      new StormAction<LogisticsOrder>(
        PLAN_ORDER_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), PLAN_ORDER_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(LogisticsOrder model, UserBase usr) {
          StormResult res = loService.validateRoute(model.id, usr);
          if (!res.wasSuccessful()) {
            return BaseController.internalServerError(res);
          }
          loService.planningLogisticsOrder(model.id, usr);
          return BaseController.ok();
        }
      },

    new StormModalAction(
      CREATE_ROUTE_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_ROUTE_ACTION)),
      StandardRouteCreateModal.class),

      new StormAction<LogisticsOrder>(
        CANCEL_SPLIT_LOGISTICS_ORDER_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CANCEL_SPLIT_LOGISTICS_ORDER_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(LogisticsOrder model, UserBase usr) {
          try {
            loService.cancelSplitLogisticsOrder(model.id, usr);
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      },

      new StormAction<JobLeverage>(
        SPLIT_CHILD_LOGISTICS_ORDER_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), SPLIT_CHILD_LOGISTICS_ORDER_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(JobLeverage model, UserBase usr) {
          try {
            loService.splitChildLogisticsOrder(model.id, usr);
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }

    );
  }

  @Override
  public List<String> getDisabledActions() {
    List<String> disabledActions = new ArrayList<>(super.getDisabledActions());
    if (this.parent_primarydemand_id == null) {
      disabledActions.add(SPLIT_CHILD_LOGISTICS_ORDER_ACTION);
    }
    return disabledActions;
  }

  public List<JobLeverage> lstJobLeverage() {
    return StormEntity.asList(JobLeverage.class, null, "",
      new Search().eqUnquoted("logisticsorder_id", this.id));
  }

  public List<LogisticsOrderInvoice> lstLogisticsOrderInvoice() {
    return StormEntity.asList(LogisticsOrderInvoice.class, null, "",
      new Search().eqUnquoted("logisticsorder_id", this.id));
  }

  public List<LogisticsOrderPackages> lstLogisticsOrderPackage() {
    return StormEntity.asList(LogisticsOrderPackages.class, null, "",
      new Search().eqUnquoted("logisticsorder_id", this.id));
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstLogisticsOrderInvoice()
      .stream()
      .map(invoice -> invoice);
    return Stream.concat(res, lstLogisticsOrderPackage().stream());
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

  @Override
  public Class<? extends PrimaryDemandEntity> getJPAEntityClass() {
    return LogisticsOrderEntity.class;
  }


	@Override
	public Map<Class<? extends StormEntity>, List<StormEntity>> buildLinkedObjectList() {
		Map<Class<? extends StormEntity>, List<StormEntity>> map = new HashMap<>();

		Search search = new Search().eqUnquoted("!logisticsorder_id", this.getId());

		//1. Инвойсы
		List<StormEntity> invList = StormEntity.asStream(LogisticsOrderInvoice.class, null, "", search.clone())
				.collect(Collectors.toList());
		map.put(LogisticsOrderInvoice.class, invList);

		//2. Тарные места
		List<StormEntity> pckList = StormEntity.asStream(LogisticsOrderPackages.class, null, "", search.clone())
				.collect(Collectors.toList());
		map.put(LogisticsOrderPackages.class, pckList);

    //3. ДИ, в т.ч. аннулированные
    IDataSource ds = getDataSource();
    search = new Search()
      .eqUnquoted("!parent_primarydemand_id", this.getId())
      .eqUnquoted("!isArchive", true);
    List<Long> pdIds = StormEntity.asStream(LogisticsOrder.class, null, "", search.clone())
      .map(StormEntity::getId).collect(Collectors.toList());
    pdIds.add(this.getId());
    Map<String, List<StormEntity>> docMap = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select distinct e.document from LeverageDocumentLineEntity e " +
          "join e.jobComponentLogistic jcl " +
          "join jcl.jobcomponent jc " +
          "where e.document is not null and jc.primarydemand.id in (:ids)", LeverageDocumentEntity.class)
        .setParameter("ids", pdIds)
        .getResultStream()
        .map(doc -> ds.entity2Model(doc, LeverageDocument.class, null, null, em))
        .collect(Collectors.groupingBy(doc -> ((LeverageDocument) doc).documentType))
      , null);
    docMap.keySet().forEach(dt -> {
      switch (dt) {
        case LeverageDocument.DOCUMENT_TYPE.CONST.TR:
          map.put(TransportationDocument.class, docMap.get(dt));
          break;
        case LeverageDocument.DOCUMENT_TYPE.CONST.MH:
          map.put(MultipurposeHaulDocument.class, docMap.get(dt));
          break;
        case LeverageDocument.DOCUMENT_TYPE.CONST.ST:
          map.put(StoringDocument.class, docMap.get(dt));
          break;
        case LeverageDocument.DOCUMENT_TYPE.CONST.SH:
          map.put(ShipmentDocument.class, docMap.get(dt));
          break;
      }
    });

    //4. Пакеты
    List<Long> bundleIds = docMap.values().stream()
      .flatMap(Collection::stream)
      .map(doc -> ((LeverageDocument) doc).bundle_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Search bundleSearch = new Search().in("!id", bundleIds);
    List<StormEntity> bundleList = StormEntity.asStream(Bundle.class, null, "", bundleSearch)
      .collect(Collectors.toList());
    map.put(Bundle.class, bundleList);

		return map;
	}

	public Boolean getHasRecordViewAttachments() {
		return true;
	}
	public String getTitleViewAttachments() {
		String ret = String.format("Вложения \"%s\"", this.presentAsSingleStringShort());
		return ret;
	}

  public BigDecimal calculateCostOfGoods(EntityManager entityManager) {
    List<LogisticsOrderInvoiceEntity> invoices = entityManager
            .createQuery("select e from LogisticsOrderInvoiceEntity e " +
                    "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
            .setParameter("id", this.id)
            .getResultList();
    List<Long> currencies = invoices.stream()
            .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
            .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
    BigDecimal cost_of_goods;
    if (currencies.size() == 1) {
      cost_of_goods = invoices.stream().map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    } else {
      cost_of_goods = StormEntity.asList(LogisticsOrderInvoice.class, null, "",
                      new Search().eqUnquoted("logisticsorder_id", this.id)).stream()
              .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    return cost_of_goods;
  }

}
