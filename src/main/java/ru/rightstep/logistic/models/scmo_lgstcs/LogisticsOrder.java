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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.FundingSourceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_dm.service.PrimaryDemandService;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_jm.service.JobComponentService;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.scmo.models.scmo_pln.service.IJobBomBuilder;
import ru.rightstep.scmo.models.scmo_ppm.PurchasePlanConf;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.ICopyable;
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

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity.Codes.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = CONTRACTORS, ru = "Контрагенты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CUSTOMER, ru = "Заказчик", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, collapsable = false)
@StormFieldGroupDef(fieldGroupName = PLANNER, ru = "Ответственный за планирование", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION_AND_ANALYTICS, ru = "Информация о грузе + Коды аналитического учета")
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Информация о грузе/Специальные требования", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, parent = SHIPMENT_INFORMATION_AND_ANALYTICS, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = ANALYTICS, ru = "Коды аналитического учета", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, parent = SHIPMENT_INFORMATION_AND_ANALYTICS, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = INVOICES, ru = "Товарные накладные/инвойсы")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = ADDITIONAL_ORDERS, ru = "Дополнительные заявки")
@StormFieldGroupDef(fieldGroupName = ROUTE, ru = "Маршрут")
@StormFieldGroupDef(fieldGroupName = ATTACHMENTS, ru = "Вложения")
@StormFieldGroupDef(fieldGroupName = COMMENTS, ru = "Комментарии")
@StormLang(ru = "Логистическая заявка", en = "Logistics order")
@StormEntityConfig(openDetailOnCreate = true, defaultOrder = {@StormDefaultOrder(column = "str_code")})
public class LogisticsOrder extends PrimaryDemand implements ICopyable, ITreeView {

  public static final String JS_VALIDATOR_SHIPMENT = "function(x,o,oo){" +
    "return o.shipment_RF || o.shipment_abroad" +
    " ? true" +
    " : \"@{Shipment RF or shipment abroad must be filled_@@_Необходимо выбрать один из атрибутов - либо Транспортировка РФ, либо Транспортировка м/н}@\"; }";
  private final static String JS_VALIDATOR_TEMPERATURE = "function (x,o,oo) {" +
    "return !x.temperature_max || !x.temperature_min || (x.temperature_max - x.temperature_min > 0)" +
    " ? true" +
    " : \"@{The minimum temperature must be less than the maximum temperature_@@_\"Минимальная температура должна быть меньше максимальной}@\";}";

  public static final String CONTRACTORS = "Supplier";
  public static final String CUSTOMER = "Customer";
  public static final String PLANNER = "Planner";
  public static final String SHIPMENT_INFORMATION_AND_ANALYTICS = "Shipment information + Analytics";
  public static final String SHIPMENT_INFORMATION = "Shipment information";
  public static final String ANALYTICS = "Analytics";
  public static final String INVOICES = "Invoices";
  public static final String PACKAGES = "Packages";
  public static final String ADDITIONAL_ORDERS = "Additional orders";
  public static final String ROUTE = "Route";
  public static final String ATTACHMENTS = "Attachments";
  public static final String COMMENTS = "Comments";

  public static final String ROUTE_SELECTION_ACTION = "routeSelection";
  public static final String PLAN_ORDER_ACTION = "planLogisticsOrder";

  //Условие-предикат для определения полей для создания объектов на основе донора
  public final static Predicate<MetaEntityField> COPY_FILTER_WITHOUT_USEONCOPY_CONDITION = mef -> {
    if (mef == null ||
      Stream.of("workflowStep_id", "status_id", "mdm_code", "is_fixed_release", "asSingleString", "str_code", "routerevision_id")
        .anyMatch(s -> s.equalsIgnoreCase(mef.getColumnName()))) {
      return false;
    } else {
      return !mef.useOnCopy() && mef.isPersisted();
    }
  };

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ROUTE_SELECTION_ACTION), "Выбор маршрута", "Route selection");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), PLAN_ORDER_ACTION), "Планировать заявку", "Plan logistics order");
  }


  @StormColumn(orderNum = 10, useOnLookup = true, useOnEdit = false, useInSingleString = true)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode, screenRequired = true)
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("dateReceive")
  public LocalDateTime date_receive; //Дата перевода заявки в статус «Обработка»

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Дата готовности груза", en = "Ready to ship date")
  @StormJPA("dateReadyToShip")
  @StormValidator(screenRequired = true,
    js = "function (x,o,oo) { " +
      "var currDate = new Date(); " +
      "var dateReady = new Date(x.date_ready_to_ship); " +
      "var dateRequested = new Date(x.requested_date); " +
      "var currDateWoTime = (new Date(currDate.getFullYear(), currDate.getMonth(), currDate.getDate())).getTime(); " +
      "var dateReadyWoTime = (new Date(dateReady.getFullYear(), dateReady.getMonth(), dateReady.getDate())).getTime(); " +
      "var dateRequestedWoTime = (new Date(dateRequested.getFullYear(), dateRequested.getMonth(), dateRequested.getDate())).getTime(); " +
      "return " +
      "Date.parse(oo.date_ready_to_ship) === Date.parse(x.date_ready_to_ship) || (dateReadyWoTime >= currDateWoTime && dateReadyWoTime < dateRequestedWoTime) ? true : " +
      "\"@{Ready to ship date must be greater than or equal to the current date and less than due date_@@_Дата готовности груза не может быть меньше текущей даты и больше требуемой дата доставки}@\";}")
  public LocalDateTime date_ready_to_ship;

  @StormColumn(orderNum = 35, refreshFormOnChange = true)
  @StormLang(ru = "Требуемая дата доставки", en = "Requested date")
  @StormJPA("requestedDate")
  @StormValidator(screenRequired = true,
    js = "function (x,o,oo) { " +
      "var currDate = new Date(); " +
      "var dateReady = new Date(x.date_ready_to_ship); " +
      "var dateRequested = new Date(x.requested_date); " +
      "var currDateWoTime = (new Date(currDate.getFullYear(), currDate.getMonth(), currDate.getDate())).getTime(); " +
      "var dateReadyWoTime = (new Date(dateReady.getFullYear(), dateReady.getMonth(), dateReady.getDate())).getTime(); " +
      "var dateRequestedWoTime = (new Date(dateRequested.getFullYear(), dateRequested.getMonth(), dateRequested.getDate())).getTime(); " +
      "return " +
      "Date.parse(oo.requested_date) === Date.parse(x.requested_date) || (dateRequestedWoTime > currDateWoTime && (isNaN(Date.parse(x.date_ready_to_ship)) || dateRequestedWoTime > dateReadyWoTime)) ? true : " +
      "\"@{Due date must be greater than current date and ready to ship date_@@_Требуемая дата доставки должна быть больше текущей даты и даты готовности груза}@\";}")
  public LocalDateTime requested_date;

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormLang(ru = "Связанная заявка", en = "Parent logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("parentPrimaryDemand_id")
  public Long parent_primarydemand_id;

  @StormColumn(orderNum = 80, useOnCreate = true)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class)
  @StormJPA("logisticsOrderType_id")
  @StormValidator(screenRequired = true)
  public Long logisticsorder_type_id;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Расчетная дата доставки", en = "Calc Delivery Date")
  @StormJPA("view_dateCalcEnd")
  public LocalDateTime date_calc_end;

  @StormColumn(orderNum = 100, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Заявка скорректирована", en = "Is changed")
//  @StormJPA("isChanged") //TODO решить isPersisted = false или true, в первом случае кандидат на перенос в LogisticsOrderVisible
  public Boolean is_changed = false;  // Указатель, корректировалась ли заявка после того, как маршрут был сформирован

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
  @StormLang(ru = "Страхование", en = "Insurance")
  @StormEntityRef(lazyLinkTo = Insurance.class)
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
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  public Long supplier_id;

  @StormColumn(orderNum = 210, refreshFormOnChange = true)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eq('!contractor_id', O.supplier_id).endBf")
  @StormJPA("supplierContract_id")
  @StormValidator(screenRequired = true)
  public Long supplier_contract_id;

  @StormColumn(useOnTable = false)
  @StormJPA("supplierContract_topContract_id")
  public Long supplier_topContract_id;

  @StormColumn(orderNum = 220)
  @StormLang(ru = "Условия поставки", en = "Delivery terms")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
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
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  public Long shipper_id;

  @StormColumn(orderNum = 310, widgetParms=@StormWidgetParams(create=true))
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormJPA("shipperAddress_id")
  @StormValidator(screenRequired = true)
  public Long shipper_address_id;

  @StormColumn(orderNum = 320, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузоотправителя", en = "Shipper contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).endBf")
  @StormJPA("shipperContact_id")
  public Long shipper_contact_id;

  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormLang(ru = "E-mail грузоотправителя", en = "Shipper e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("shipperContact_email")
  @StormValidator(js = Contractor.JS_EMAIL)
  public String shipper_email;

  @StormColumn(orderNum = 340, useOnEdit = false)
  @StormLang(ru = "Телефон грузоотправителя", en = "Shipper phone")
  @StormJPA("shipperContact_phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  public String shipper_phone;


  /* Грузополучатель */
  @StormColumn(orderNum = 400, refreshFormOnChange = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  public Long receiver_id;

  @StormColumn(orderNum = 410, widgetParms=@StormWidgetParams(create=true))
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormJPA("receiverAddress_id")
  @StormValidator(screenRequired = true)
  public Long receiver_address_id;

  @StormColumn(orderNum = 420, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузополучателя", en = "Receiver contact")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).endBf")
  @StormJPA("receiverContact_id")
  public Long receiver_contact_id;

  @StormColumn(orderNum = 430, useOnEdit = false)
  @StormLang(ru = "E-mail грузополучателя", en = "Receiver e-mail")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("receiverContact_email")
  @StormValidator(js = Contractor.JS_EMAIL)
  public String receiver_email;

  @StormColumn(orderNum = 440, useOnEdit = false)
  @StormLang(ru = "Телефон грузополучателя", en = "Receiver phone")
  @StormFieldGroup(fieldGroupName = CONTRACTORS)
  @StormJPA("receiverContact_phone")
  public String receiver_phone;


  /* Заказчик */
  @StormColumn(orderNum = 510, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подразделение", en = "Customer department")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long customer_mlmnode_id;

  @StormColumn(orderNum = 520, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Контакт", en = "Customer contact")
  @StormFieldGroup(fieldGroupName = CUSTOMER)
  @StormEntityRef(lazyLinkTo = Employee.class)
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
  public Boolean fragile;

  @StormColumn(orderNum = 710)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, refreshFormOnChange = true)
  @StormLang(ru = "Опасный", en = "Hazardous")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean hazardous;

  @StormColumn(orderNum = 740)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = DangerClasses.class)
  @StormJPA("hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 750, refreshFormOnChange = true)
  @StormLang(ru = "Контроль штабелирования", en = "Stacking control")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("stackingControl")
  public Boolean stacking_control;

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
  public Boolean temperature_control;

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
  @StormLang(ru = "Стоимость груза без НДС", en = "Cost of goods without VAT")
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
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntity.Codes.PR_CL + "').endBf")
  @StormValidator(screenRequired = true)
  public Long programClassification_id;

  @StormColumn(orderNum = 860, refreshFormOnChange = true, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Проект", en = "Project")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf()" +
      ".eqUnq('!top_id', O.programClassification_id)" +
      ".eq('!root_code', '" + ClassifierEntity.Codes.PR_CL + "')" +
      ".endBf")
  @StormValidator(screenRequired = true)
  public Long projectClassification_id;

  @StormColumn(orderNum = 875, refreshFormOnChange = true)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class,
    lookupShowColumns = {"co_id", "number", "item_id", "sn"},
    backFilterJS = "bf().eqUnq('!co_id', O.customerorder_id).endBf",
    isMultiple = true)
  public String colList_ids;

  @StormColumn(orderNum = 878)
  @StormLang(ru = "Тип потребности", en = "Type of need")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class)
  @StormJPA("deliveryObjective_id")
  @StormValidator(screenRequired = true)
  public Long delivery_objective_id;

  @StormColumn(orderNum = 900)
  @StormLang(ru = "Компания", en = "Company")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = CompanyCodes.class)
  @StormJPA("companyCode_id")
//  @StormValidator(screenRequired = true)
  public Long company_code_id;

  @StormColumn(orderNum = 920)
  @StormLang(ru = "МВЗ", en = "MVZ")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = MVZ.class)
  @StormValidator(screenRequired = true)
  public Long mvz_id;

  @StormColumn(orderNum = 940)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class)
  @StormJPA("analyticalObject_id")
  @StormValidator(screenRequired = true)
  public Long analytical_object_id;

  @StormColumn(orderNum = 950)
  @StormLang(ru = "Статья БДДС", en = "Section BDDS")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = SectionBDDS.class)
//  @StormValidator(screenRequired = true)
  public Long sectionBDDS_id;

  @StormColumn(orderNum = 970, refreshFormOnChange = true)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = FundingSource.class)
  @StormJPA("fundingSource_id")
  @StormValidator(screenRequired = true)
  public Long funding_source_id;

  @StormColumn(orderNum = 975)
  @StormLang(ru = "Иной источник финансирования", en = "Other funding source")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormJPA("fundingSourceOther")
  public String funding_source_other;

  @StormColumn(orderNum = 980, useOnEdit = false)
  @StormLang(ru = "Идентификатор ГОЗ/ГОС", en = "Government contract")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = GovernmentContract.class)
  @StormJPA(value = "supplier_governmentContract_id",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {"supplierContract_governmentContract_id", "supplierContract_topContract_governmentContract_id"}))
  public StormInhV<Long, LogisticsOrder> supplier_governmentContract_id = StormInhV.useInhV(Long.class, LogisticsOrder.class, Arrays.asList(
    (o) -> StormInhV.byLinkInhV(o.supplier_contract_id, Contract.class, sf -> sf.government_contract_id),
    (o) -> StormInhV.byLink(o.supplier_topContract_id, Contract.class, sf -> sf.government_contract_id.getValLocal())
  ));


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

//  @StormColumn(orderNum = 2060, showOnTable = false, isPersisted = false, useOnEdit = false,
//    widgetType = extTable
////TODO
////    , widgetParms = @StormWidgetParams(
////      links = @StormEntityRef(
////        lazyLinkTo = .class,
////        backFilterJS = "bf().eqUnq('!parent_primarydemand_id', O.id).endBf"
////      )
////    )
//  )
//  @StormFieldGroup(fieldGroupName = ATTACHMENTS)
//  @StormLang(ru = "Вложения", en = "Attachments")
//  public String attachments;

  @StormColumn(orderNum = 2070, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
  		blockDetailedView = false,
  		links = @StormEntityRef(
        lazyLinkTo = ObjectMessage.class,
        backFilterJS = "bf()"
        		+ ".eqUnq('!objectId', O.id)"
        		+ ".eqUnq('!me_id', O.metaentity_id)"
        		+ ".endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = COMMENTS)
  @StormLang(ru = "Комментарии", en = "Comments")
  public String comments;


  @StormColumn(orderNum = 3000, isPersisted = false, useOnTable = false, useOnCopy = true)
  @StormLang(ru = "Копировать строку", en = "Copy line")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormValidator(screenRequired = true)
  public Long copyFrom_id;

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

  private Long old_item_id;

  public boolean hasCost = false; //TRUE если стоимость груза без НДС > 0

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
        mef.is_screen_required = true;
        mef.columnNameRU = "Утвержденная дата доставки";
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

    if (ScmoTools.isNotEmptyId(entId)) {
      mefs.forEach(mef -> {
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
            mef.use_on_edit = (mef.use_on_edit && this.hasCost);
            break;
//          case "customerorder_id":
//            mef.use_on_edit = (mef.use_on_edit && (StringUtils.isBlank(this.colList_ids) || this.customerorder_id != null));
//            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    switch (fieldName) {
      case "planner_contact_id":
        if (this.planner_contact_id != null) {
          UserEntity userEn = ds.executeInCommonTransaction((em, l) -> em
            .createQuery("select e from UserEntity e " +
              "join fetch e.employee empl " +
              "where empl.id = :id " +
              "order by e.id desc", UserEntity.class)
            .setParameter("id", planner_contact_id)
            .setMaxResults(1).getResultStream().findAny().orElse(null), null);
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
        if (this.supplier_id == null && this.supplier_contract_id != null) {
          this.supplier_id = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ContractEntity.class, this.supplier_contract_id))
            .map(ContractEntity::getContractor).filter(Objects::nonNull)
            .map(EntityBase::getId).orElse(null), null);
        }
        break;
      case "shipper_id":
        this.shipper_contact_id = null;
        this.shipper_address_id = null;
        this.shipper_email = null;
        this.shipper_phone = null;
        break;
      case "shipper_contact_id":
        if (this.shipper_contact_id == null) {
          this.shipper_email = null;
          this.shipper_phone = null;
        } else {
          ContractorContact contact = StormEntity.findByIDRO(ContractorContact.class, this.shipper_contact_id);
          if (contact != null) {
            this.shipper_email = contact.email;
            this.shipper_phone = contact.phone;
          }
        }
        break;
      case "receiver_id":
        this.receiver_contact_id = null;
        this.receiver_address_id = null;
        this.receiver_email = null;
        this.receiver_phone = null;
        break;
      case "receiver_contact_id":
        if (this.receiver_contact_id == null) {
          this.receiver_email = null;
          this.receiver_phone = null;
        } else {
          ContractorContact contact = StormEntity.findByIDRO(ContractorContact.class, this.receiver_contact_id);
          if (contact != null) {
            this.receiver_email = contact.email;
            this.receiver_phone = contact.phone;
          }
        }
        break;
      case "shipment_RF":
        if (Boolean.TRUE.equals(this.shipment_RF)) {
          this.shipment_abroad = false;
        }
        break;
      case "shipment_abroad":
        if (Boolean.TRUE.equals(this.shipment_abroad)) {
          this.shipment_RF = null;
        }
        break;
      case "customerorder_id":
        this.colList_ids = null;
        break;
      case "colList_ids":
        setCustomerOrderId(ds);
        break;
    }

    cols.forEach(col -> {
      switch (col.field_name) {
        case "requested_date":
          if (this.requested_date != null) {
            this.date_due = this.requested_date;
          }
          break;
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
          if (!col.use_on_edit) {
            this.hazard_class_id = null;
          }
          break;
        case "number_stacking_tiers":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && this.stacking_control != null && this.stacking_control);
          if (!col.use_on_edit) {
            this.number_stacking_tiers = null;
          }
          break;
        case "temperature_min":
        case "temperature_max":
          col.use_on_edit = col.is_screen_required = (col.use_on_edit && this.temperature_control != null && this.temperature_control);
          if (!col.use_on_edit) {
            this.temperature_min = this.temperature_max = null;
          }
          break;
//        case "customerorder_id":
//          col.use_on_edit = (col.use_on_edit && (StringUtils.isBlank(this.colList_ids) || this.customerorder_id != null));
//          break;
      }
    });
    return cols;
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
          Employee employee = ((User)usr).findEmployee();
          colSearch.eqUnquoted("!isMyDivision", true);
          break;
      }
    }
    return colSearch;
  }

  @Override
  public void entity2Model(PrimaryDemandEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.hasCost = em //TODO если будет сильно тормозить, то возможно стоит сделать персистентным cost_of_goods
      .createQuery("select e.id from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id = :id and e.amount > 0", Long.class)
      .setParameter("id", entity.getId())
      .setMaxResults(1).getResultStream().findAny().isPresent();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends PrimaryDemandEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }
    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    Long userMlmNodeId = null;
    if (usr != null && usr.findEmployee() != null) {
      userMlmNodeId = usr.findEmployee().mlm_node_id;
    }

    List<Long> customerUserIds = entities.stream().map(EntityBase::getCreatedById).distinct().collect(Collectors.toList());
    Map<Long, EmployeeEntity> customerEmployeeMap = em
      .createQuery("select e from UserEntity e " +
        "join fetch e.employee empl " +
        "where e.id in (:ids)", UserEntity.class)
      .setParameter("ids", customerUserIds)
      .getResultStream()
      .collect(Collectors.toMap(EntityBase::getId, UserEntity::getEmployee, (f, s) -> f.getId() > s.getId() ? f : s));
    Map<Long, UserEntityBase> customerUserMap = entities.stream()
      .map(EntityBase::getCreatedBy).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, Function.identity(), (f, s) -> f));

    List<Long> plannerIds = models.stream().map(m -> ((LogisticsOrder) m).planner_contact_id).distinct().collect(Collectors.toList());
    // Для сотрудника берем первого попавшегося пользователя, связанного с ним
    Map<Long, UserEntity> plannerUserMap = em
      .createQuery("select e from UserEntity e " +
        "join fetch e.employee empl " +
        "where empl.id in (:ids)", UserEntity.class)
      .setParameter("ids", plannerIds)
      .getResultStream()
      .collect(Collectors.toMap(u -> u.getEmployee().getId(), Function.identity(), (f, s) -> f));
    Map<Long, EmployeeEntity> plannerMap = entities.stream()
      .map(e -> ((LogisticsOrderEntity)e).getPlannerContact()).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, Function.identity(), (f, s) -> f));

    SystemParams systemParams = SystemParams.obtainRO();
    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = em
      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    for (StormEntity model : models) {
      LogisticsOrder m = (LogisticsOrder) model;
      if (m.created_by != null && customerUserMap.containsKey(m.created_by)) {
        UserEntityBase user = customerUserMap.get(m.created_by);
        m.customer_email = user.getEmail();
        m.customer_phone = user.getPhone();
      }
      if (m.created_by != null && customerEmployeeMap.containsKey(m.created_by)) {
        EmployeeEntity empl = customerEmployeeMap.get(m.created_by);
        m.customer_contact_id = empl.getId();
        m.customer_mlmnode_id = empl.getMlmNode() != null ? empl.getMlmNode().getId() : null;
      }
      if (m.planner_contact_id != null && plannerUserMap.containsKey(m.planner_contact_id)) {
        UserEntityBase user = plannerUserMap.get(m.planner_contact_id);
        m.planner_email = user.getEmail();
        m.planner_phone = user.getPhone();
      }
      if (m.planner_contact_id != null && plannerMap.containsKey(m.planner_contact_id)) {
        EmployeeEntity empl = plannerMap.get(m.planner_contact_id);
      }
      m.isMyDivision = m.customer_mlmnode_id == userMlmNodeId || m.planner_mlmnode_id == userMlmNodeId;
      if (invoiceMap.containsKey(m.id)) {
        List<Long> currs = invoiceMap.get(m.id).stream()
          .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
          .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          m.currency_id = currs.get(0);
          m.cost_of_goods = invoiceMap.get(m.id).stream()
            .map(LogisticsOrderInvoiceEntity::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
          m.currency_id = systemParams.currency_id;
          m.cost_of_goods = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
            new Search().eqUnquoted("logisticsorder_id", m.id)).stream()
            .map(i -> i.amount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
      }
    }
  }

  @Override
  public StormResult validateBeforeSave(UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
    IDataSource ds = Storm.getBean(IDataSource.class);

    if (ScmoTools.isNotEmptyId(this.copyFrom_id)) {
      this.date_receive = null;
    }
    if (this.isJustCreated) {
      if (this.demand_type == null) {
        this.demand_type = DEMAND_TYPE.LOG.name();
      }
    }
    if (this.str_code == null) {
      this.str_code = LastFieldKey.createLastFieldKey(usr, LogisticsOrder.class, "str_code", "", STR_EMPTY);
    }
    if (this.routerevision_id != null) {
      RouteRevisionLog revision = StormEntity.findByIDRO(RouteRevisionLog.class, this.routerevision_id);
      if (revision != null) {
        this.item_id = revision.item_id;
      }
    }
    if (this.item_id == null) {
      this.item_id = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from ItemEntity e where e.code = :code", Long.class)
        .setParameter("code", ItemTypeEntity.Codes.STANDARD_ROUTES)
        .setMaxResults(1).getResultStream().findAny().orElse(null), null);
    }
    if (this.customerorder_id != null && StringUtils.isNotBlank(this.colList_ids)) {
      Boolean mismatch = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from CustomerOrderLineEntity e " +
          "where e.customerorder.id != :coId " +
          "  and e.id in (:ids)", Long.class)
        .setParameter("coId", this.customerorder_id)
        .setParameter("ids", ScmoTools.StringToIds(this.colList_ids))
        .getResultStream().findAny().isPresent(), null);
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
        this.mlm_node_id = ds.executeInCommonTransaction((em, l) -> Optional
          .ofNullable(em.find(MlmNodeEntity.class, finalMlmNodeId))
          .map(MlmNodeEntity::getSite).filter(Objects::nonNull).map(EntityBase::getId).orElse(null), null);
      }
    }
    Status status = Status.findByIDRO(Status.class, this.status_id);
    if (status.compareToMaxInternalFlag(Status.InternalFlags.IS_APPROVED) < 0) {
      this.checkChangeItem = false; //Не проверять изменение ТМЦ в строке до утверждения заявки
    }
    return super.validateBeforeSave(usr, isSilent, contextWp);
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
  public void validateBeforeSave(PrimaryDemandEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (!this.isJustCreated) {
      this.old_item_id = entity.getItem().getId();
    }
    if (this.getQty() == null) {
      this.setQty(BigDecimal.ONE);
    }
  }

  @Override
  public void afterSave(PrimaryDemandEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (!this.isJustCreated) {
      PrimaryDemandService primaryDemandService = appContext.getBean(PrimaryDemandService.class);
      JobComponentService jobComponentService = appContext.getBean(JobComponentService.class);
      if (!Objects.equals(this.item_id, this.old_item_id)) {
        jobComponentService.deleteByPD(this.id); //удалить ПСИ
        primaryDemandService.setQty(entity, this.getQty(), false); //здесь создается компонент 1-го уровня
        em.flush();
      }
    }

    super.afterSave(entity, httpRequest, context, em, appContext, usr);
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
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
          StormResult res = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
            List<String> transportationTypes = Arrays.asList(RF_TRANSPORTATION, INTERNATIONAL_TRANSPORTATION);
            List<String> otherTypes = Arrays.asList(CUSTOMS_CLEARANCE, STORING, INSURANCE);
            Integer maxLevel = em
              .createQuery("select coalesce(max(e.jobcomponent.bomLevel), 0) from JobComponentLogisticEntity e " +
                "where e.jobcomponent.primarydemand.id = :pdId and e.extensionType = :type", Integer.class)
              .setParameter("pdId", model.id)
              .setParameter("type", LEVERAGE)
              .getSingleResult();
            TransportationLogViewEntity wrongLeverage = em
              .createQuery("select e from TransportationLogViewEntity e " +
                "join e.itemLogistic il " +
                "join ItemLogisticEntity pil on pil.item = e.parentJobComponent.item " +
                "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
                "  and e.jobComponentLogistic.extensionType = :type " +
                "  and (e.bomLevel = :maxLevel and (il.shipper.id != :shipperId or il.shipperAddress.id != :shipperAddressId) " +
                "    or e.bomLevel = 2 and (il.receiver.id != :receiverId or il.receiverAddress.id != :receiverAddressId) " +
                "    or e.bomLevel > 2 and (il.receiver != pil.shipper or il.receiverAddress != pil.shipperAddress) " +
                "    or il.serviceType.code in (:otherTypes) and (il.receiver != il.shipper or il.receiverAddress != il.shipperAddress) " +
                "    or il.serviceType.code in (:transportationTypes) and il.receiver = il.shipper and il.receiverAddress = il.shipperAddress) " +
                "order by e.bomLevel desc", TransportationLogViewEntity.class)
              .setParameter("pdId", model.id)
              .setParameter("type", LEVERAGE)
              .setParameter("maxLevel", maxLevel)
              .setParameter("shipperId", model.shipper_id)
              .setParameter("shipperAddressId", model.shipper_address_id)
              .setParameter("receiverId", model.receiver_id)
              .setParameter("receiverAddressId", model.receiver_address_id)
              .setParameter("transportationTypes", transportationTypes)
              .setParameter("otherTypes", otherTypes)
              .getResultStream().findFirst().orElse(null);
            if (wrongLeverage != null) {
              String msg = "Не соблюдается правило:";
              ItemLogisticEntity itemLogistic = wrongLeverage.getItemLogistic();
              Long wlShipperId = itemLogistic.getShipper().getId();
              Long wlShipperAddressId = itemLogistic.getShipperAddress().getId();
              Long wlReceiverId = itemLogistic.getReceiver().getId();
              Long wlReceiverAddressId = itemLogistic.getReceiverAddress().getId();
              Integer number = maxLevel - wrongLeverage.getBomLevel() + 1;
              if (wrongLeverage.getBomLevel() == maxLevel &&
                (!Objects.equals(wlShipperId, model.shipper_id) || !Objects.equals(wlShipperAddressId, model.shipper_address_id))) {
                return StormResult.processError(StormResult.Action.EXEC, usr, false,
                  String.format(
                    "%s Грузоотправитель и его адрес в плече с номером 1 не равны Грузоотправителю и его адресу в заявке.",
                    msg));
              } else if (wrongLeverage.getBomLevel() == 2 &&
                (!Objects.equals(wlReceiverId, model.receiver_id) || !Objects.equals(wlReceiverAddressId, model.receiver_address_id))) {
                return StormResult.processError(StormResult.Action.EXEC, usr, false,
                  String.format(
                    "%s Грузополучатель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в заявке.",
                    msg, number));
              } else if (otherTypes.contains(itemLogistic.getServiceType().getCode()) && (!Objects.equals(wlReceiverId, wlShipperId) || !Objects.equals(wlReceiverAddressId, wlShipperAddressId))) {
                return StormResult.processError(StormResult.Action.EXEC, usr, false,
                  String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес не равны Грузополучателю и его адресу.",
                    msg, number, itemLogistic.getServiceType().getStormSingleString()));
              } else if (transportationTypes.contains(itemLogistic.getServiceType().getCode()) && Objects.equals(wlReceiverId, wlShipperId) && Objects.equals(wlReceiverAddressId, wlShipperAddressId)) {
                return StormResult.processError(StormResult.Action.EXEC, usr, false,
                  String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес равны Грузополучателю и его адресу.",
                    msg, number, itemLogistic.getServiceType().getStormSingleString()));
              } else {
                return StormResult.processError(StormResult.Action.EXEC, usr, false,
                  String.format(
                    "%s Грузоотправитель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в плече с номером %s.",
                    msg, number + 1, number));
              }
            }
            return StormResult.emptySuccess();
          }, null);
          if (!res.wasSuccessful()) {
            return BaseController.internalServerError(res);
          }
          IJobBomBuilder jobBomBuilder = appContext.getBean(IJobBomBuilder.class);
          StormCache.remove(PrimaryDemand.class, model.id);
          PrimaryDemand pd = StormEntity.findByIDInNewTrans(PrimaryDemand.class, model.id);
          if (pd != null) {
            jobBomBuilder.runPlanningASync(usr, false, pd, 1);
          }
          return BaseController.ok();
        }
      }
    );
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
  public Class<? extends StatusAllowed> getStatusAllowedClass() {
    return super.getStatusAllowedClass(); //TODO
  }
}
