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

import com.fasterxml.jackson.databind.JsonNode;
import com.google.common.collect.Lists;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.init.InitLogisticData;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrder;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_jm.TransportationLog.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPPER, ru = "Грузоотправитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = RECEIVER, ru = "Грузополучатель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = TRANSPORTATION, ru = "Транспортировка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Информация о грузе/Специальные требования", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = ANALYTICS, ru = "Коды аналитического учета", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = FINANCIAL_ANALYSTS, ru = "Финансовые аналитики", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SERVICES, ru = "Детализация")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Журнал транспортировок", en = "Transportation log")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true,
  defaultOrder = @StormDefaultOrder(column = "str_code", isDesc = true))
@StormSmartPack(depthPackShift = 1, shortPackRef=true)
public class TransportationLog extends StormEntityJPA<TransportationLogViewEntity> { //TODO extends AbstractLeverageLog

  public static final String SHIPPER = "Shipper";
  public static final String RECEIVER = "Receiver";
  public static final String DATES = "Dates";
  public static final String EXECUTOR = "Executor";
  public static final String TRANSPORTATION = "Transportation";
  public static final String ANALYTICS = "Analytics";
  public static final String FINANCIAL_ANALYSTS = "Financial analysts";
  public static final String SHIPMENT_INFORMATION = "Shipment information";
  public static final String SERVICES = "Services";
  public static final String PACKAGES = "Packages";

  public final static String ERR_TRANSPORTATION_ATTRIBUTES = "Transportation details are not specified.";
  public final static String ERR_FOREMAN = "Unspecified responsible Transporter.";
  public final static String ERR_NOTIFICATION = "No transportation documents attached.";
  public final static String ERR_LEVERAGE_STATUS = "Status of the selected leverages is not Approving.";

  public static final String CREATE_DOCUMENTS_ACTION = "createDocuments";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_TRANSPORTATION_ATTRIBUTES, "Реквизиты транспортировки \"ТЭК\", \"Договор\", \"Ответственный\", \"Вид транспорта\" должны быть заполнены.");
    LangRU.put(ERR_FOREMAN, "Не указан ответственный Транспортник.");
    LangRU.put(ERR_NOTIFICATION, "Не приложены документы транспортировки.");
    LangRU.put(ERR_LEVERAGE_STATUS, "Статус выбранных плеч не равен \"Согласование\".");

    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION), "Запустить в работу", "Create documents");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), AbstractLeverageLog.REJECT_ACTION), "Отклонить", "Reject");
  }


  @StormColumn(orderNum = 1, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "№ плеча", en = "#")
  public BigDecimal leverage_num;

  public BigDecimal getLeverage_num() {
    return BigDecimal.valueOf(this.id);
  }

  @StormColumn(orderNum = 10, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("logisticsorder_dateReceive")
  public LocalDateTime dateReceive;

  @StormColumn(orderNum = 20, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormJPA("logisticsorder_code")
  public String str_code;

  @StormColumn(orderNum = 25, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  @StormJPA("logisticsorder_logisticsOrderType_id")
  public Long logisticsOrderType_id;

  @StormColumn(orderNum = 26)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(
  	forceShortPack=true,
  	lazyLinkTo = TransportationDocument.class,
    backFilterJS = "bf()" +
      ".in('!status_id', O.docStatusIds)" +
      ".eqUnq('!shipper_id', O.shipper_id)" +
      ".eqUnq('!shipperAddress_id', O.shipperAddress_id)" +
      ".eqUnq('!receiver_id', O.receiver_id)" +
      ".eqUnq('!receiverAddress_id', O.receiverAddress_id)" +
      ".eqUnq('!transportationType_id', O.transportationType_id)" +
      ".eqUnq('!contractor_id', O.contractor_id)" +
      ".eqUnq('!mainContractId', O.contract_id)" +
      ".endBf")
  public Long document_id;

  @StormColumn(orderNum = 27, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long document_workflowStep_id;

  @StormColumn(orderNum = 30, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("logisticsorder_supplier_id")
  public Long supplier_id;

  @StormColumn(orderNum = 40, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormJPA("logisticsorder_shipmentName")
  public String shipmentName;

  @StormColumn(orderNum = 45, useOnEdit = false)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  @StormJPA("logisticsorder_shipmentAbroad")
  public Boolean shipment_abroad;


  /* Транспортировка */
  @StormColumn(orderNum = 50, refreshFormOnChange = true)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!is_logistic', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 51, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 52)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!obsoleted', false).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(orderNum = 53, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("jobComponentLogistic_contractorContact_email")
  public String contractorEmail;

  @StormColumn(orderNum = 54, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("jobComponentLogistic_contractorContact_phone")
  public String contractorPhone;

  @StormColumn(orderNum = 55, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Подписант ТЭК", en = "Contractor signatory")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("document_contractorsignatory_id")
  public Long contractorsignatory_id;


  @StormColumn(orderNum = 60,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = StatusAllowedJobStepLog.class, backFilterJS = "bf().eqUnq('status_from_id', OO.status_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("firstJobstep_status_id")
  public Long status_id;

  @StormColumn(orderNum = 61, showOnTable = false)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  @StormJPA("jobComponentLogistic_contractorNotification")
  public Boolean contractorNotification;

  @StormColumn(orderNum = 62)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA("jobComponentLogistic_transportationType_id")
  public Long transportationType_id;


  /* Даты */
  @StormColumn(orderNum = 80, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ПД отгрузки", en = "Start date")
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 90, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateStart")
    ))
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  public LocalDateTime dateCalcStart;

  @StormColumn(orderNum = 91)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  @StormJPA("document_dateActualStart")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 92, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 93, useOnEdit = false, showOnTable = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateEnd")
    ))
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "РД доставки", en = "Calc end date")
  public LocalDateTime dateCalcEnd;

  @StormColumn(orderNum = 94, useOnEdit = false)
  @StormLang(ru = "ФД доставки", en = "Actual end date")
  @StormJPA("document_dateActualEnd")
  public LocalDateTime dateActualEnd;

  @StormColumn(orderNum = 95, useOnEdit = false)
  @StormLang(ru = "Дата начала согласования", en = "Approval start date")
  @StormJPA("jobComponentLogistic_dateApprovalStart")
  public LocalDateTime dateApprovalStart;

  @StormColumn(orderNum = 96, useOnEdit = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "Срок исполнения, дней", en = "Execution time, days")
  public Integer executionTime;


  /* Грузоотправитель */
  @StormColumn(orderNum = 140, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  @StormJPA("itemLogistic_shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 141, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("itemLogistic_shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 142,useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "Адрес", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  @StormJPA("itemLogistic_shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 143, showOnTable = false, refreshFormOnChange = true)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("jobComponentLogistic_shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 144, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("jobComponentLogistic_shipperContact_email")
  public String shipperEmail;

  @StormColumn(orderNum = 145, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("jobComponentLogistic_shipperContact_phone")
  public String shipperPhone;


  /* Грузополучатель */
  @StormColumn(orderNum = 150, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormJPA("itemLogistic_receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 151, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("itemLogistic_receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 152, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormLang(ru = "Адрес", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("itemLogistic_receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 153, showOnTable = false, refreshFormOnChange = true)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("jobComponentLogistic_receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 154, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("jobComponentLogistic_receiverContact_email")
  public String receiverEmail;

  @StormColumn(orderNum = 155, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = RECEIVER)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("jobComponentLogistic_receiverContact_phone")
  public String receiverPhone;


  /* Исполнитель */
  @StormColumn(orderNum = 160)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("jobComponentLogistic_foreman_id")
  public Long foreman_id;

  @StormColumn(orderNum = 161, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Подразделение", en = "Department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("jobComponentLogistic_foreman_mlmNode_id")
  public Long foreman_mlmNode_id;

  @StormColumn(orderNum = 162, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "E-mail", en = "E-mail")
  public String foremanEmail;

  @StormColumn(orderNum = 163, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Телефон", en = "Phone")
  public String foremanPhone;

  @StormColumn(orderNum = 164, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Подписант ответственного", en = "Foreman signatory")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("document_foremansignatory_id")
  public Long foremansignatory_id;


  @StormColumn(orderNum = 180, useOnEdit = false, showOnDetail = false,
    widgetParms = @StormWidgetParams(
    colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusPrev")
  ))
  @StormLang(ru = "Статус предыдущего плеча", en = "Status of previous leverage")
  @StormEntityRef(lazyLinkTo = StatusAllowedJobStepLog.class)
  public Long prevStatus_id;

  @StormColumn(orderNum = 196)
  @StormLang(ru = "Документы получены", en = "Documents received")
  @StormJPA("jobComponentLogistic_documentsReceived")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 200, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Заказчик", en = "Customer contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long customerContact_id;

  @StormColumn(orderNum = 201, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "E-mail заказчика", en = "Customer e-mail")
  public String customerContactEmail;

  @StormColumn(orderNum = 202, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Телефон заказчика", en = "Customer phone")
  public String customerContactPhone;

  @StormColumn(orderNum = 210, useOnEdit = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class)
  @StormJPA("logisticsorder_programClassification_id")
  public Long programClassification_id;

  @StormColumn(orderNum = 211, useOnEdit = false)
  @StormLang(ru = "Проект", en = "Project")
  @StormFieldGroup(fieldGroupName = ANALYTICS)
  @StormEntityRef(lazyLinkTo = Classifier.class)
  @StormJPA("logisticsorder_projectClassification_id")
  public Long projectClassification_id;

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
  @StormEntityRef(lazyLinkTo = GovernmentContract.class)
  @StormJPA("logisticsorder_governmentContract_id")
  public Long governmentContract_id;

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

  @StormColumn(orderNum = 230, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Маршрут", en = "Route revision")
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class)
  @StormJPA("logisticsorder_routerevision_id")
  public Long routerevision_id;

  @StormColumn(orderNum = 240, useOnEdit = false)
  @StormLang(ru = "Объем (м3)", en = "Volume (m3)")
  @StormJPA("volumeM3")
  public BigDecimal volume;

  @StormColumn(orderNum = 250, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  public BigDecimal paidWeight;

  @StormColumn(orderNum = 260, useOnEdit = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  @StormJPA(value = "paidWeightVisible", queryField = "paidWeight")
  public BigDecimal paidWeightVisible;

  @StormColumn(orderNum = 270)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA("document_waybill")
  public String waybill;

  @StormColumn(orderNum = 280)
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  @StormJPA("document_dateWaybill")
  public LocalDateTime dateWaybill;

  /* Информация о грузе */
  @StormColumn(orderNum = 300, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Фактурная стоимость", en = "Amount")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal amount;

  @StormColumn(orderNum = 310, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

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

  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = ServiceJobComponent.class,
        backFilterJS = "bf().eqUnq('!parent_jobcomponent_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = SERVICES)
  @StormLang(ru = "Детализация", en = "Details")
  public String services;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(contextGetter = "packagesContext"),
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderPackages.class,
        backFilterJS = "bf().eqUnq('!logisticsorder_id', O.logisticsorder_id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;


  /** Служебные поля */
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("itemLogistic_serviceType_leverageType")
  public String leverageType;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Boolean showInTransportationLog;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Integer bomLevel;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  public Long logisticsorder_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long jobComponentLogistic_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long firstJobstep_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_status_id")
  public Long oldStatus_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_status_isNew")
  public Boolean isNew;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_datePromisedEnd")
  public LocalDateTime datePromisedEnd;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("document_id")
  public Long oldDocument_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  public BigDecimal grossWeight;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Количество мест", en = "Number of units")
  public Integer qtyPackages;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("jobComponentLogistic_extensionType")
  public String extensionType = JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE.name();

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long logisticsorder_status_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("logisticsorder_logisticsOrderType_approvalTime")
  public BigDecimal approvalTime;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean isNotFirstLeverage = false;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String docStatusIds;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long mainContractId;


  public String getColoredStatusDateStart() {
    return this.dateStart != null && this.dateCalcStart != null &&
      this.dateCalcStart.isAfter(this.dateStart) ? ColorClass.base_red.getCode() : "";
  }

  public String getColoredStatusDateEnd() {
    return this.dateDue != null && this.dateCalcEnd != null &&
      this.dateCalcEnd.isAfter(this.dateDue) ? ColorClass.base_red.getCode() : "";
  }

  public String getColoredStatus() {
    Status status = StormEntity.findByIDRO(Status.class, this.status_id);
    if (status != null && Status.APPROVING.equals(status.str_code) && //TODO избавиться от хардкода статуса
      this.approvalTime != null && this.dateApprovalStart != null &&
      LocalDateTime.now().isAfter(this.dateApprovalStart.plusMinutes(this.approvalTime.multiply(BigDecimal.valueOf(60)).longValue()))) {
      return ColorClass.base_red.getCode();
    }
    return AbstractLeverageLog.getColoredStatus(this.status_id);
  }

  public String getColoredStatusPrev() {
    return AbstractLeverageLog.getColoredStatus(this.prevStatus_id);
  }

  public JsonNode getPackagesContext() {
    Long userId = Security.getInstance().getCurrentUserId();
    UserBase usr = UserBase.findByIDInNewTrans(UserBase.class, userId);
    MetaEntityField mef = this.getEntityColumns(usr).stream()
      .filter(m -> m.field_name.equals("packages")).findAny().orElse(null);
    StormWidgetParamsMeta.Contexts context = new StormWidgetParamsMeta.Contexts().assignLookupMef(mef);
    if (this.isNotFirstLeverage) {
      context.assignContext(LogisticsOrderPackages.CONTEXT_MODE, LogisticsOrderPackages.DISABLE_EDIT);
    }
    return JsonHelper.objectToJsonNode(context.getContext());
  }


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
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
        case "document_id":
          if (this.document_id != null) {
            TransportationDocument doc = StormEntity.findByIDRO(TransportationDocument.class, this.document_id);
            Status status = StormEntity.findByIDRO(Status.class, doc.status_id);
            mef.use_on_edit = (status == null || status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) < 0);
          }
          break;
        case "transportationType_id":
          Status status = StormEntity.findByIDRO(Status.class, this.status_id);
          mef.use_on_edit = this.document_id == null &&
            (status == null || status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) < 0);
          mef.is_screen_required = status != null &&
            status.compareToMinInternalFlag(Status.InternalFlags.IS_STOPPED) > 0 &&
            status.compareToMaxInternalFlag(Status.InternalFlags.IS_CLOSED) < 0;
          break;
      }
    });
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    switch (fieldName) {
      case "contractor_id":
        this.contract_id = this.contractorContact_id = null;
        this.contractorEmail = this.contractorPhone = null;
        this.contractorNotification = false;
        break;
      case "shipperContact_id":
        this.shipperEmail = null;
        this.shipperPhone = null;
        break;
      case "receiverContact_id":
        this.receiverEmail = null;
        this.receiverPhone = null;
        break;
    }
    return cols;
  }

  @Override
  public void entity2Model(TransportationLogViewEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.isNotFirstLeverage = em
      .createQuery("select e.id from JobComponentLogisticEntity e " +
        "where e.jobcomponent.parentJobComponent.id = :jcId " +
        "  and e.extensionType = :extType", Long.class)
      .setParameter("jcId", entity.getId())
      .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
      .getResultStream().findAny().isPresent();
    this.paidWeightVisible =  this.paidWeight != null ? this.paidWeight.setScale(2, RoundingMode.HALF_UP) : null;

  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    IEmployeeService empService = Storm.getBean(IEmployeeService.class);

    List<Long> foremanIds = models.stream()
      .map(m -> ((TransportationLog) m).foreman_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    foremanIds.add(StormEntity.EMPTY_ID); //если foremanIds пустой
    Map<Long, UserEntity> foremanUserMap = empService.getUserByEmployeeMap(foremanIds, em);

    List<Long> customerUserIds = entities.stream()
      .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
      .map(EntityBase::getCreatedById).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, EmployeeEntity> customerEmployeeMap = empService.getEmployeeByUserMap(customerUserIds, em);

    Map<Long, UserEntityBase> logisticsorderMap = entities.stream()
      .filter(e -> e.getLogisticsorder() != null && e.getLogisticsorder().getCreatedBy() != null)
      .collect(Collectors.toMap(e -> e.getLogisticsorder().getId(), e -> e.getLogisticsorder().getCreatedBy(), (f, s) -> f));

    List<Long> logisticsOrderIds = entities.stream()
      .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().collect(Collectors.toList());
    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = em
      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
      .setParameter("ids", logisticsOrderIds)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    StatusTransitionService stService = getStatusTransitionService();
    String documentStatusIds = Stream.of(
        stService.getNewStatusId(StatusAllowedTransportationDocument.class, usr),
        stService.getApprovedStatusId(StatusAllowedTransportationDocument.class, usr)
      )
      .filter(Objects::nonNull).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));

    Map<Long, Long> contractMap = models.stream()
      .map(m -> ((TransportationLog) m).contract_id).filter(Objects::nonNull).distinct()
      .map(id -> StormEntity.findByIDRO(Contract.class, id)).filter(Objects::nonNull)
      .collect(Collectors.toMap(
        StormEntity::getId,
        c -> {
          Long topContractId = c.top_contract_id.getVal(c).val;
          return topContractId != null ? topContractId : c.id;
        },
        (f, s) -> f));

    SystemParams systemParams = SystemParams.obtainRO();

    for (StormEntity model : models) {
      TransportationLog m = (TransportationLog) model;
      m.docStatusIds = documentStatusIds;
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
      if (m.logisticsorder_id != null && logisticsorderMap.containsKey(m.logisticsorder_id)) {
        UserEntityBase customerUser = logisticsorderMap.get(m.logisticsorder_id);
        if (customerEmployeeMap.containsKey(customerUser.getId())) {
          EmployeeEntity empl = customerEmployeeMap.get(customerUser.getId());
          m.customerContact_id = empl.getId();
          m.customerContactEmail = customerUser.getEmail();
          m.customerContactPhone = customerUser.getPhone();
        }
      }
      if (invoiceMap.containsKey(m.logisticsorder_id)) {
        List<Long> currs = invoiceMap.get(m.logisticsorder_id).stream()
          .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
          .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          m.currency_id = currs.get(0);
          m.amount = invoiceMap.get(m.logisticsorder_id).stream()
            .map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
          m.currency_id = systemParams.currency_id;
          m.amount = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
              new Search().eqUnquoted("logisticsorder_id", m.logisticsorder_id)).stream()
            .map(i -> i.totalamount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
      }
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }
      if (m.document_id != null) {
        LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, m.document_id);
        if (doc != null && doc.getLines() != null && !doc.getLines().isEmpty()) {
          List<TransportationLogViewEntity> leverages = new ArrayList<>(doc.getLines());
          TransportationLogViewEntity earliestLeverage = LeverageDocument.findEarliestLeverage(leverages);
          if (earliestLeverage != null) {
            LocalDateTime docDateStart = earliestLeverage.getDateStart();
            LocalDateTime docDateCalcStart = earliestLeverage.getDateCalcStart();
            LocalDateTime docDateDue = earliestLeverage.getDateDue();
            LocalDateTime docDateCalcEnd = doc.getDatePromisedEnd();
            if (docDateCalcStart != null && docDateCalcEnd != null) {
              m.executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(docDateCalcStart, docDateCalcEnd) / 60.0 / 24.0);
            } else if (docDateStart != null && docDateDue != null) {
              m.executionTime = (int) Math.ceil(ChronoUnit.MINUTES.between(docDateStart, docDateDue) / 60.0 / 24.0);
            }
          }
        }
      }
    }
  }

  private static StatusTransitionService getStatusTransitionService() {
    return Storm.getBean(StatusTransitionService.class);
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    colSearch
      .eqUnquoted("showInTransportationLog", true)
      .gt("bomLevel", "1")
      .eqUnquoted("leverageType", ServiceType.LEVERAGE_TYPE.TRANSPORT)
      .eqUnquoted("isNew", false)
      .eqQuoted("extensionType", "LEVERAGE");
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
        .in("status_id", lvStatuses);
    }
    return colSearch;
  }

	@Override
	public final void validateBeforeSave(TransportationLogViewEntity entity, Locale locale, Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
		//Поскольку переопределен save,  этот метод не вызывается!
	}

  @Override
  public final StormResult validateBeforeSave(UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
  	//Поскольку переопределен save,  этот метод не вызывается!
  	return StormResult.emptySuccess();
  }

  public void validateBeforeSave(UserBase usr, StormWidgetParamsMeta.Contexts contextWp) {
  	//Этот метод вызван явно из this.save - использовать его вместо привычных сигнатур
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
  	IDataSource ds = Storm.getBean(IDataSource.class);
  	return ds.executeInCommonTransaction((em, l)->{

  		try {
  			this.validateBeforeSave(usr, contextWp);
  		}
  		catch(Exception ex){
  			return StormResult.validationError(usr, isSilent, ex);
  		}

	    StormResult res;
	    boolean needCreateDoc = false; //необходимо создание ДИ
	    if (this.firstJobstep_id != null) {
	      if (this.oldDocument_id != null && this.document_id == null) { // Удаление плеча из документа
	        StatusTransitionService stService = getStatusTransitionService();
	        this.status_id = stService.getApprovingStatusId(StatusAllowedJobStepLog.class, usr);
	      }
	      if (!Objects.equals(this.status_id, this.oldStatus_id)) {
	        Status status = StormEntity.findByIDRO(Status.class, this.status_id);
	        Status oldStatus = StormEntity.findByIDRO(Status.class, this.oldStatus_id);
	        needCreateDoc = (oldStatus == null || oldStatus.is_new) &&
	          status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) <= 0;
	        if (status != null && status.is_approved && (oldStatus == null || oldStatus.is_new || oldStatus.is_approving)) {
	          if (this.contractor_id == null || this.contract_id == null ||
	            this.contractorContact_id == null || this.transportationType_id == null) {
	            return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
	              ERR_TRANSPORTATION_ATTRIBUTES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
	          }
	          if (this.foreman_id == null) {
	            return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
	              ERR_FOREMAN, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
	          }
	        }
	        if (status != null && status.is_completed &&
	          oldStatus != null && InitLogisticData.StatusCodes.ENROUTE.equals(oldStatus.str_code)) {
	          if (!Boolean.TRUE.equals(this.contractorNotification) || !Boolean.TRUE.equals(this.documentsReceived)) {
	            return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
	              ERR_NOTIFICATION, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
	          }
	        }
	      }
	    }
	    // Изменение атрибутов плеча
	    JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.id);
	    jobLeverage.contractor_id = this.contractor_id;
	    jobLeverage.contract_id = this.contract_id;
	    jobLeverage.foreman_id = this.foreman_id;
	    jobLeverage.contractorNotification = this.contractorNotification;
	    jobLeverage.documentsReceived = this.documentsReceived;
	    jobLeverage.shipperContact_id = this.shipperContact_id;
	    jobLeverage.receiverContact_id = this.receiverContact_id;
	    jobLeverage.contractorContact_id = this.contractorContact_id;
	    jobLeverage.transportationType_id = this.transportationType_id;
	    jobLeverage.document_id = this.document_id;
	    jobLeverage.status_id = this.status_id;
      jobLeverage.date_promised_end = this.datePromisedEnd;
	    res = jobLeverage.save(usr, isSilent, disableSec, contextWp);
	    // Создание ДИ
	    if (res.wasSuccessful() && needCreateDoc) {
	      JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
	      try {
	        jobLeverageService.createTransportationDocuments(Arrays.asList(this), usr);
	      } catch (Exception e) {
	        usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
	      }
	    }
	    return res;
  	}, HttpRequestHelper.getCurrentLocale());
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
    return Lists.newArrayList(
      // Запустить в работу
      new StormMultiLineAction<TransportationLog>(
        CREATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(List<TransportationLog> model, UserBase usr) {
          JobLeverageService jobLeverageService = appContext.getBean(JobLeverageService.class);
          try {
            jobLeverageService.createTransportationDocuments(model, usr);
          } catch (Exception e) {
            log.error(e.getLocalizedMessage(), e);
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
          return BaseController.ok();
        }
      },

      new StormModalAction(
        AbstractLeverageLog.REJECT_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), AbstractLeverageLog.REJECT_ACTION)),
        RejectJobLeverageModal.class)
    );
  }

}
