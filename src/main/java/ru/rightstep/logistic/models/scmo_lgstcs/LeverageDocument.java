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
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.ClassFindUtils;
import ru.rightstep.core.utils.DateHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.AbstractLeverageLog;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.JobLeverageOrder;
import ru.rightstep.logistic.models.scmo_jm.JobStepLog;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.Analytics;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrder;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_mdm.service.PowerOfAttorneyService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityWorkflow;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument.SERVICES;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = SERVICES, ru = "Детализация")
@StormLang(ru = "Документы исполнения", en = "Documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
@StormSmartPack(depthPackShift = 1)
public class LeverageDocument extends StormEntityWorkflow<LeverageDocumentEntity> implements ITreeView {

  public static final String SERVICES = "Services";

  public static List<Class<? extends LeverageDocument>> getSubClasses() {
    return ClassFindUtils.getInstance().getNonAbstractClasses(LeverageDocument.class).stream()
      .filter(c -> !c.equals(LeverageDocument.class))
      .collect(Collectors.toList());
  }

  public List<LeverageDocumentService> lstLeverageDocumentService() {
    return StormEntity.asList(LeverageDocumentService.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return getSubClasses().stream()
      .map(clazz -> StormEntity.findByID(clazz, this.id)).filter(Objects::nonNull)
      .flatMap(LeverageDocument::streamChildren);
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

  public enum DOCUMENT_TYPE {
    @StormLang(en = "Transportation document", ru = "Документы исполнения транспортировки")
    TR,
    @StormLang(en = "Multipurpose haul document", ru = "Документ исполнения универсального плеча")
    MH,
    @StormLang(en = "Storing document", ru = "Документ исполнения хранения")
    ST;

    public static class CONST {
      public static final String TR = "TR";
      public static final String MH = "MH";
      public static final String ST = "ST";
    }
  }

  private static final String JS_DRIVERPHONE = "function (x,o,oo) " +
    "{ return o.driverPhone == null || o.driverPhone == undefined || o.driverPhone == '' || /^\\+?[1-9][0-9()-]{7,14}$/.test(o.driverPhone) " +
    "? true : \"@{input format +7(900)111-11-11_@@_формат ввода +7(900)111-11-11}@\";}";


  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Тип документа", en = "Document type")
  @StormFixedSelect(enumClass = DOCUMENT_TYPE.class)
  @StormValidator(required = true, screenRequired = true)
  public String documentType;

  @StormColumn(orderNum = 10, useOnEdit = false, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "№ ДИ", en = "#")
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 22, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  public Long logisticsordertype_id;

  @StormColumn(orderNum = 23, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
    contexts = @StormContext(context = @StormContextItem(
      key = JobLeverageOrder.CRUD_LOOKUP_SHOW_COLUMNS,
      value = "logisticsorder_id,status_id,dateReceive"))
  ))
  @StormLang(ru = "№ заявки", en = "Order number")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageOrder.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Логистические заявки", en = "Logistics orders")
    )
  )
  public String logisticsorder_numbers;

  @StormColumn(orderNum = 24, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  public LocalDateTime logisticsorder_datereceive;

  @StormColumn(orderNum = 25, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(context = @StormContextItem(
        key = JobLeverageOrder.CRUD_LOOKUP_SHOW_COLUMNS,
        value = "logisticsorder_id,shipmentName"))
    ))
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageOrder.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Груз", en = "Shipment")
    )
  )
  public String logisticsorder_shipments;

  @StormColumn(orderNum = 26, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  public Boolean logisticsorder_shipmentabroad = false;

  @StormColumn(orderNum = 27, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Маршрут", en = "Route revision")
  public String logisticsorder_routerevisions;

  @StormColumn(orderNum = 28, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Объем (м3)", en = "Volume (m3)")
  public BigDecimal logisticsorder_packages_volum = BigDecimal.ZERO;

  @StormColumn(orderNum = 29, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  public BigDecimal logisticsorder_packages_paid_weight;

  @StormColumn(orderNum = 30, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Общий вес БРУТТО (кг)", en = "Total gross weight (kg)")
  public BigDecimal logisticsorder_packages_total_gross_weight;

  /* Транспортировка */
  @StormColumn(orderNum = 31, refreshFormOnChange = true)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  @StormJPA("contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 40, showOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!obsoleted', false).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(orderNum = 60, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("contractorContact_email")
  public String contractorEmail;

  @StormColumn(orderNum = 70, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("contractorContact_phone")
  public String contractorPhone;

//  @StormColumn(orderNum = 80, refreshFormOnChange = true)
//  @StormLang(ru = "Подписант", en = "Signatory")
//  public String contractorSignatory;

  @StormColumn(orderNum = 80, refreshFormOnChange = true)
  @StormLang(ru = "Подписант", en = "Signatory")
  @StormEntityRef(
      lazyLinkTo = ContractorContact.class,
      backFilterJS = "bf()"
          + ".eqUnq('!contractor_id', O.contractor_id)"
          + ".eqUnq('!authorized_person', true)"
          + ".endBf"
      )
  public Long contractorsignatory_id;
//
//  @StormColumn(orderNum = 90)
//  @StormLang(ru = "Доверенность", en = "Mandate")
//  public String contractorMandate;

  @StormColumn(orderNum = 90)
  @StormLang(ru = "Доверенность", en = "Mandate")
  @StormEntityRef(
      lazyLinkTo = ContractorContactPowerOfAttorney.class,
      backFilterJS = "bf()"
          + ".eqUnq('!contractorcontact_id', O.contractorsignatory_id)"
          + ".endBf",
       validateOnChange = "contractorsignatory_id"
      )
  public Long contractormandate_id;

  @StormColumn(orderNum = 95)
  @StormLang(ru = "Номер поручения экспедитора", en = "Contractor order number")
  public String contractorOrderNumber;

  @StormColumn(orderNum = 96)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  public String waybill;

  @StormColumn(orderNum = 97,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.StartOfDate))
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  public LocalDateTime dateWaybill;

  @StormColumn(orderNum = 100)
  @StormLang(ru = "Собственный транспорт", en = "Own transport")
  public Boolean ownTransport = false;

  @StormColumn(orderNum = 110)
  @StormLang(ru = "ФИО водителя", en = "Driver's full name")
  public String driverFullName;

  @StormColumn(orderNum = 120)
  @StormLang(ru = "Серия паспорта водителя", en = "Driver's passport series")
  public String driverPassportSeries;

  @StormColumn(orderNum = 130)
  @StormLang(ru = "Номер паспорта водителя", en = "Driver's passport number")
  public String driverPassportNumber;

  @StormColumn(orderNum = 140)
  @StormLang(ru = "Данные паспорта водителя", en = "Driver's passport data")
  public String driverPassportData;

  @StormColumn(orderNum = 150)
  @StormLang(ru = "Телефон водителя", en = "Driver's phone")
  @StormValidator(js = JS_DRIVERPHONE)
  public String driverPhone;

  @StormColumn(orderNum = 160)
  @StormLang(ru = "Марка а/м", en = "Vehicle make")
  public String vehicleMake;

  @StormColumn(orderNum = 170)
  @StormLang(ru = "№ а/м", en = "Vehicle no.")
  public String vehicleNo;


  @StormColumn(orderNum = 180, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormValidator(screenRequired = true)
  public Long status_id;

  @StormColumn(orderNum = 185, useOnEdit = false, showOnTable = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusPrev")
    ))
  @StormLang(ru = "Статус предыдущего плеча", en = "Status of previous leverage")
  @StormEntityRef(lazyLinkTo = Status.class)
  public Long prevStatus_id;

  public String getColoredStatusPrev() {
    return AbstractLeverageLog.getColoredStatus(this.prevStatus_id);
  }

  @StormColumn(orderNum = 190, showOnTable = false)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  @StormJPA("contractorNotification")
  public Boolean contractorNotification;

  @StormColumn(orderNum = 200, useOnEdit = false)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA("transportationType_id")
  public Long transportationType_id;


  /* Даты */
  @StormColumn(orderNum = 210, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "ПД отгрузки", en = "Start date")
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 220, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateStart")
    ))
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  public LocalDateTime dateCalcStart;

  public String getColoredStatusDateStart() {
    return this.dateStart != null && this.dateCalcStart != null &&
      this.dateCalcStart.isAfter(this.dateStart) ? ColorClass.base_red.getCode() : "";
  }

  @StormColumn(orderNum = 230,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(
      castTo = StormWidgetParams.CastToOption.StartOfDate,
      dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME
    ))
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 240, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 250, useOnEdit = false, showOnTable = false,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(
      castTo = StormWidgetParams.CastToOption.StartOfDate,
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateEnd")
    ))
  @StormLang(ru = "РД доставки", en = "Calc end date")
  @StormJPA(value = "datePromisedEnd", fieldExpression = @StormJPAFunction(
    expression = "(select max(coalesce(lv.firstJobstep.datePromisedEnd, lv.dateCalcEnd)) from TransportationLogViewEntity lv where lv.document.id = {0})",
    fields = "id"))
  public LocalDateTime dateCalcEnd;

  public String getColoredStatusDateEnd() {
    return this.dateDue != null && this.dateCalcEnd != null &&
      this.dateCalcEnd.isAfter(this.dateDue) ? ColorClass.base_red.getCode() : "";
  }

  @StormColumn(orderNum = 260, widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "ФД доставки", en = "Actual end date")
  @StormValidator(js = "function (x,o,oo) { return " +
    "isNaN(Date.parse(x.dateActualStart)) || isNaN(Date.parse(x.dateActualEnd)) || Date.parse(x.dateActualEnd) >= Date.parse(x.dateActualStart) ? true : " +
    "\"@{The actual end date cannot be earlier than the actual start date_@@_Фактическая дата завершения не может быть ранее фактической даты начала}@\";}")
  public LocalDateTime dateActualEnd;

  @StormColumn(orderNum = 265, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Execution time, days")
  public Integer executionTime;


  /* Грузоотправитель */
  @StormColumn(orderNum = 270, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  @StormJPA("shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 280, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна отгрузки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 290, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес отгрузки", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  @StormJPA("shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 300, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузоотправителя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 310, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail грузоотправителя", en = "E-mail")
  @StormJPA("shipperContact_email")
  public String shipperEmail;

  @StormColumn(orderNum = 320, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон грузоотправителя", en = "Phone")
  @StormJPA("shipperContact_phone")
  public String shipperPhone;


  /* Грузополучатель */
  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormJPA("receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 340, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна доставки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 350, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 360, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузополучателя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 370, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail грузополучателя", en = "E-mail")
  @StormJPA("receiverContact_email")
  public String receiverEmail;

  @StormColumn(orderNum = 380, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон грузополучателя", en = "Phone")
  @StormJPA("receiverContact_phone")
  public String receiverPhone;


  /* Исполнитель */
  @StormColumn(orderNum = 390)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(orderNum = 400, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Подразделение", en = "Department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("foreman_mlmNode_id")
  public Long foreman_mlmNode_id;

  /** Контрагент площадки */
  @StormColumn(useOnTable = false)
  @StormLang(ru = "Контрагент площадки подразделения ответственного", en = "Contractor foreman site")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("foreman_mlmNode_view_site_contractor_id")
  public Long foreman_mlmNode_site_contractor_id;

  @StormColumn(orderNum = 410, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  public String foremanEmail;

  @StormColumn(orderNum = 420, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Phone")
  public String foremanPhone;

//  @StormColumn(orderNum = 430, refreshFormOnChange = true)
//  @StormLang(ru = "Подписант", en = "Signatory")
//  public String foremanSignatory;

  @StormColumn(orderNum = 430, refreshFormOnChange = true)
  @StormLang(ru = "Подписант", en = "Signatory")
  @StormEntityRef(
      lazyLinkTo = ContractorContact.class,
      backFilterJS = "bf()"
          + ".eqUnq('!contractor_id', O.foreman_mlmNode_site_contractor_id)"
          + ".eqUnq('!authorized_person', true)"
          + ".eqUnq('!obsoleted', false)"
          + ".endBf"
      )
  public Long foremansignatory_id;

//  @StormColumn(orderNum = 440)
//  @StormLang(ru = "Доверенность", en = "Mandate")
//  public String foremanMandate;

  @StormColumn(orderNum = 440)
  @StormLang(ru = "Доверенность", en = "Mandate")
  @StormEntityRef(
      lazyLinkTo = ContractorContactPowerOfAttorney.class,
      backFilterJS = "bf()"
          + ".eqUnq('!contractorcontact_id', O.foremansignatory_id)"
          + ".endBf",
       validateOnChange = "foremansignatory_id"
      )
  public Long foremanmandate_id;


  @StormColumn(orderNum = 450, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Фактурная стоимость", en = "Amount basic currency")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 450, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 460, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 470)
  @StormLang(ru = "Документы получены", en = "Documents received")
  @StormJPA("documentsReceived")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 480)
  @StormLang(ru = "Закрыто", en = "Is closed")
  public Boolean isClosed = false;

  @StormColumn(orderNum = 500, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(context = @StormContextItem(
        key = JobLeverageOrder.CRUD_LOOKUP_SHOW_COLUMNS,
        value = "logisticsorder_id,supplier_id"))
    ))
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageOrder.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Логистические заявки", en = "Logistics orders")
    )
  )
  @StormEntityRef(lazyLinkTo = ContractorLog.class, isMultiple = true)
  public String supplier_ids;

  @StormColumn(orderNum = 510, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(context = @StormContextItem(
        key = JobLeverageOrder.CRUD_LOOKUP_SHOW_COLUMNS,
        value = "logisticsorder_id,supplier_id,supplierContract_id"))
    ))
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageOrder.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Логистические заявки", en = "Logistics orders")
    )
  )
  @StormEntityRef(lazyLinkTo = Contract.class, isMultiple = true)
  public String supplierContract_ids;


  @StormColumn(orderNum = 520, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class, isMultiple = true)
  public String programClassification_ids;

  @StormColumn(orderNum = 530, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Проект", en = "Project")
  @StormEntityRef(lazyLinkTo = Classifier.class, isMultiple = true)
  public String projectClassification_ids;

  @StormColumn(orderNum = 540, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Номер заказа", en = "Customer order")
  @StormEntityRef(lazyLinkTo = CustomerOrder.class, isMultiple = true)
  public String customerorder_ids;

  @StormColumn(orderNum = 550, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class, isMultiple = true)
  public String colList_ids;

  @StormColumn(orderNum = 560, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Тип потребности", en = "Type of need")
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class, isMultiple = true)
  public String deliveryObjective_ids;

  @StormColumn(orderNum = 570, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormEntityRef(lazyLinkTo = GoodsOwner.class, isMultiple = true)
  public String goodsOwner_ids;

  @StormColumn(orderNum = 580, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Идентификатор ГОЗ/ГОС", en = "Government contract")
  @StormEntityRef(lazyLinkTo = GovernmentContract.class, isMultiple = true)
  public String governmentContract_ids;

  @StormColumn(orderNum = 590, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "МВЗ", en = "Cost center")
  @StormEntityRef(lazyLinkTo = CostCenter.class, isMultiple = true)
  public String costcenter_ids;

  @StormColumn(orderNum = 600, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class, isMultiple = true)
  public String analyticalObject_ids;

  @StormColumn(orderNum = 610, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Статья БДДС", en = "Cash flow bidget item")
  @StormEntityRef(lazyLinkTo = CashFlowBidgetItem.class, isMultiple = true)
  public String cashflowbidgetitem_ids;

  @StormColumn(orderNum = 620, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormEntityRef(lazyLinkTo = FundingSource.class, isMultiple = true)
  @StormJPA("logisticsorder_fundingSource_id")
  public String fundingSource_ids;

  @StormColumn(orderNum = 900, useOnEdit = false, showOnTable = false, isPersisted = false, widgetType = textArea)
  @StormLang(ru = "Задание", en = "Description")
  public String description;

  @StormColumn(orderNum = 910)
  @StormLang(ru = "Собственное исполнение", en = "In-house execution")
  public Boolean inHouseExecution = false;

  @StormColumn(orderNum = 920, widgetType = textArea)
  @StormLang(ru = "Отчет о проделанной работе", en = "Report on work done")
  public String reportWorkDone;


  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentService.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = SERVICES)
  @StormLang(ru = "Детализация", en = "Services")
  public String services;


  @StormColumn(useOnTable = false, useOnEdit = false)  // вот зачем тут референс у поля что нет и не будет на экране?!!!
//  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, isMultiple = true, forceShortPack = true)
  public String logisticsOrders_ids;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long mainContractId;

  /** График авансовых платежей создан */
  @StormColumn(useOnTable = false, useOnEdit = false, showOnDetail = false)
  @StormJPA("createdPrepayment")
  public Boolean created_prepayment = false;

  /** График постоплат создан */
  @StormColumn(useOnTable = false, useOnEdit = false, showOnDetail = false)
  @StormJPA("createdPostpayment")
  public Boolean created_postpayment = false;

  /** Заполнять реквизиты авто */
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("transportationType_requiredAutoData")
  public Boolean requiredAutoData = false;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
        break;
      case "workflowStep_id":
        mef.show_on_detail = false;
        break;
      case "created_at":
        mef.order_num = 20;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.columnNameRU = "Дата ДИ";
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isNotEmptyId(entId)) {
      mefs.forEach(col -> {
        switch (col.field_name) {
          case "contractor_id":
          case "contract_id":
          case "contractorContact_id":
            if (ScmoTools.isNotEmptyId(entId) && TRUE.equals(this.inHouseExecution)) {
              col.use_on_edit = false;
            }
            break;
          case "contractorNotification":
            if (TRUE.equals(this.contractorNotification) && isSiteContractor()) {
              col.use_on_edit = false;
            }
            break;
          case "contractormandate_id":
            col.use_on_edit = (col.use_on_edit && this.contractorsignatory_id != null);
            break;
          case "foremanmandate_id":
            col.use_on_edit = (col.use_on_edit && this.foremansignatory_id != null);
            break;
          case "driverFullName":
          case "driverPhone":
          case "vehicleNo":
              col.pseudoScreenRequired = TRUE.equals(this.requiredAutoData);
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    switch (fieldName) {
      case "contractorsignatory_id":
        this.contractormandate_id = null;
        break;
      case "foremansignatory_id":
        this.foremanmandate_id = null;
        break;
      case "contractor_id":
        this.contract_id = null;
        this.contractorContact_id = null;
        this.contractorEmail = null;
        this.contractorPhone = null;
        this.contractorsignatory_id = null;
        this.contractormandate_id = null;
        this.ownTransport = false;
        this.driverFullName = null;
        this.driverPassportSeries = null;
        this.driverPassportNumber = null;
        this.driverPassportData = null;
        this.driverPhone = null;
        this.vehicleMake = null;
        this.vehicleNo = null;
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
    cols.forEach(col -> {
      switch (col.field_name) {
        case "contractormandate_id":
          col.use_on_edit = (col.use_on_edit && this.contractorsignatory_id != null);
          break;
        case "foremanmandate_id":
          col.use_on_edit = (col.use_on_edit && this.foremansignatory_id != null);
          break;
      }
    });
    return cols;
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends LeverageDocumentEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    List<Long> ids = entities.stream().map(e -> e.getId()).collect(Collectors.toList());
    if (ids.size() == 0) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    int limit = 15000;
    em.createQuery("select e from LeverageDocumentEntity e " +
      " left join fetch e.shipperContact " +
      " left join fetch e.receiverContact " +
      " left join fetch e.contractorContact " +
      " left join fetch e.shipperAddress " +
      " left join fetch e.receiverAddress " +
      " left join fetch e.workflowStep " +
      " left join fetch e.foreman foreman " +
      " left join fetch foreman.mlmNode mlmNode " +
      " left join fetch mlmNode.view " +
      " left join fetch e.lines lines " +
      " left join fetch lines.jobComponentLogistic " +
      " left join fetch lines.logisticsorder logisticsorder " +
      " left join fetch lines.firstJobstep " +
      " left join fetch logisticsorder.routerevision " +
      "  where e.id in (:ids) ", LeverageDocumentEntity.class)
      .setParameter("ids", ids)
      .getResultList();

  }

  @Override
  public void entity2Model(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
    IEmployeeService empService = Storm.getBean(IEmployeeService.class);

    List<Long> foremanIds = models.stream()
      .map(m -> ((LeverageDocument) m).foreman_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    foremanIds.add(EMPTY_ID);
    Map<Long, UserEntity> foremanUserMap = empService.getUserByEmployeeMap(foremanIds, em);

    Map<Long, Long> contractMap = models.stream()
      .map(m -> ((LeverageDocument) m).contract_id).filter(Objects::nonNull).distinct()
      .map(id -> StormEntity.findByIDRO(Contract.class, id)).filter(Objects::nonNull)
      .collect(Collectors.toMap(
        StormEntity::getId,
        c -> {
          Long topContractId = c.top_contract_id.getVal(c).val;
          return topContractId != null ? topContractId : c.id;
        },
        (f, s) -> f));

    for (StormEntity model : models) {
      LeverageDocument m = (LeverageDocument) model;
      LeverageDocumentEntity entity = em.find(LeverageDocumentEntity.class, model.id);
      if (entity.getLines() != null && !entity.getLines().isEmpty()) {
        m.executionTime = serviceLeverageDocument.calcExecutionTime(model.id);

        List<TransportationLogViewEntity> leverages = new ArrayList<>(entity.getLines());
        TransportationLogViewEntity earliestLeverage = findEarliestLeverage(leverages);
        if (earliestLeverage != null) {
          m.dateStart = earliestLeverage.getDateStart();
          m.dateCalcStart = earliestLeverage.getDateCalcStart();
          m.dateDue = earliestLeverage.getDateDue();
        }
        // Если у заявок разные виды, то указывается наименьшее значение по приоритету
        LogisticsOrderTypeEntity enLogisticsOrderTypePriority = leverages
          .parallelStream()
          .map((e) -> e.getLogisticsorder().getLogisticsOrderType())
          .distinct()
          .min(new Comparator<LogisticsOrderTypeEntity>() {
            @Override
            public int compare(LogisticsOrderTypeEntity l, LogisticsOrderTypeEntity r) {
              return l.getPriority().compareTo(r.getPriority());
            }
          })
          .orElse(null)
          ;
        if (enLogisticsOrderTypePriority != null) {
          m.logisticsordertype_id = enLogisticsOrderTypePriority.getId();
        }
        // Если несколько заявок, то они перечисляются через ";" сортировка по возрастанию
        m.logisticsorder_numbers = leverages
          .parallelStream()
          .map((e) -> e.getLogisticsorder().getCode())
          .distinct()
          .sorted()
          .collect(Collectors.joining(";"))
        ;
        // Если несколько заявок, то указывается самая поздняя из дат заявок.
        m.logisticsorder_datereceive = leverages
          .parallelStream()
          .map((e) -> e.getLogisticsorder().getDateReceive())
          .distinct()
          .max(LocalDateTime::compareTo)
          .orElse(null)
        ;
        // Если несколько заявок, то они перечисляются через ";" сортировка по возрастанию
        m.logisticsorder_shipments = leverages
          .parallelStream()
          .map((e) -> e.getLogisticsorder().getShipmentName())
          .distinct()
          .sorted()
          .collect(Collectors.joining(";"))
        ;
        // Самый худщий статус предыдущего плеча для всех плеч в ДИ
        m.prevStatus_id = leverages
          .parallelStream()
          .filter((e) -> e.getPrevStatusRank() != null)
          .sorted(Comparator.comparing(TransportationLogViewEntity::getPrevStatusRank).reversed())
          .map(TransportationLogViewEntity::getPrevStatus).filter(Objects::nonNull)
          .map(EntityBase::getId)
          .findFirst().orElse(null)
        ;
        // Если несколько заявок, то они перечисляются с новой строки, сортировка по возрастанию № заявки
        m.description = leverages
          .parallelStream()
          .filter((e) -> e.getJobComponentLogistic() != null && StringUtils.isNotBlank(e.getJobComponentLogistic().getDescription()))
          .sorted(Comparator.comparing((e) -> e.getLogisticsorder().getId()))
          .map((e) -> e.getLogisticsorder().getCode() + ": " + e.getJobComponentLogistic().getDescription())
          .collect(Collectors.joining(System.lineSeparator()))
        ;
        List<LogisticsOrderEntity> orders = leverages.parallelStream()
          .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
          .collect(Collectors.toList());
        m.supplier_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getSupplier).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.supplierContract_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getSupplierContract).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.programClassification_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getProgramClassification).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.projectClassification_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getProjectClassification).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.customerorder_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getAnalytics).filter(Objects::nonNull)
          .map(Analytics::getCustomerorder).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.colList_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getColList).filter(Objects::nonNull)
          .flatMap(Set::stream)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.deliveryObjective_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getDeliveryObjective).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.goodsOwner_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getGoodsOwner).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.governmentContract_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getGovernmentContract).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.costcenter_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getCostcenter).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.analyticalObject_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getAnalyticalObject).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.cashflowbidgetitem_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getCashflowbidgetitem).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
        m.fundingSource_ids = orders.parallelStream()
          .map(LogisticsOrderEntity::getFundingSource).filter(Objects::nonNull)
          .map(EntityBase::getId).map(Object::toString)
          .distinct().sorted()
          .collect(Collectors.joining(LINKED_DELIM))
        ;
      }
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }
    }

  }

  /** Получить список плеч по документу исполнения */
  protected List<TransportationLogViewEntity> findLeverages() {
    if (ScmoTools.isEmptyId(this.id)) {
      return new ArrayList<>();
    }
    return getDataSource().executeInCommonTransaction((em, l) -> {
      LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, this.id);
      return doc.getLines().stream()
        .map(m -> m).collect(Collectors.toList());
    }, null);
  }

  /** Получить самое раннее плечо */
  public static TransportationLogViewEntity findEarliestLeverage(List<TransportationLogViewEntity> leverages) {
    return leverages.stream().min(Comparator.comparing(TransportationLogViewEntity::getDateStart)).orElse(null);
  }

  public List<LogisticsOrderEntity> findLogisticsOrders() {
    return findLeverages().stream()
            .map(TransportationLogViewEntity::getLogisticsorder)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
  }

  /** РД завершения самого раннего по ПД начала плеча, из консолидируемых в ДИ */
  public LocalDateTime getDateCalcEndEarliestLeverage() {
    TransportationLogViewEntity earliestLeverage = this.findEarliestLeverage(this.findLeverages());
    if (earliestLeverage != null) {
      return earliestLeverage.getDateCalcEnd();
    }
    return null;
  }

  public LocalDateTime getDateStartEarliestLeverage() {
    TransportationLogViewEntity earliestLeverage = this.findEarliestLeverage(this.findLeverages());
    if (earliestLeverage != null) {
      return earliestLeverage.getDateStart();
    }
    return null;
  }

  public LocalDateTime getDateDueEarliestLeverage() {
    TransportationLogViewEntity earliestLeverage = this.findEarliestLeverage(this.findLeverages());
    if (earliestLeverage != null) {
      return earliestLeverage.getDateDue();
    }
    return null;
  }

  @JsonIgnore
  public String getGovernmentContractNames() {
    List<LogisticsOrderEntity> logisticsOrders = findLogisticsOrders();
    StringBuilder governmentContractNames = new StringBuilder();
    for (LogisticsOrderEntity logisticsOrder : logisticsOrders) {
      ContractEntity supplierContract = logisticsOrder.getSupplierContract();
      if (supplierContract == null) {
        continue;
      }
      GovernmentContractEntity governmentContract = supplierContract.getGovernmentContract();
      if (governmentContract == null) {
        continue;
      }
      governmentContractNames.append(governmentContract.getName()).append(STR_COMMA_SPACE);
    }
    String result = governmentContractNames.toString();
    if (result.contains(STR_COMMA)) {
      result = result.substring(0, result.lastIndexOf(STR_COMMA));
    }
    return result;
  }

  public String findInvoicesNames() {
    List<Long> logisticsOrderIds = findLogisticsOrders().stream()
            .map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<String> listInvoicesNames = new ArrayList<String>();
    String result = null;
    if (!logisticsOrderIds.isEmpty()) {
      List<LogisticsOrderInvoiceEntity> invoices = getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery(
                      "select e from LogisticsOrderInvoiceEntity e where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
              .setParameter("ids", logisticsOrderIds)
              .getResultList(), null);
      for (LogisticsOrderInvoiceEntity invoice : invoices) {
        ClassifierEntity classifier = invoice.getClassifier();
        String classifierName = classifier != null ? classifier.getName() : "";
        String documentsName = classifierName != null && invoice.getDocumentNumber() != null ? classifierName + " № " + invoice.getDocumentNumber() : null;
        if (documentsName != null) {
          listInvoicesNames.add(documentsName);
        }
      }
      if (!listInvoicesNames.isEmpty()) {
        result = String.join(STR_COMMA_SPACE, listInvoicesNames);
      }
    }

    return result;
  }

  public LocalDateTime findDateCalcStart() {
    TransportationLogViewEntity earliestLeverage = findEarliestLeverage(findLeverages());
    return earliestLeverage != null ? earliestLeverage.getDateCalcStart() : null;
  }

  public LocalDateTime findDateCalcEnd() {
    TransportationLogViewEntity earliestLeverage = findEarliestLeverage(findLeverages());
    return earliestLeverage != null ? earliestLeverage.getDateCalcEnd() : null;
  }

  public String findNote() {
    return findLogisticsOrders().stream()
            .map(LogisticsOrderEntity::getNote)
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.joining(STR_COMMA_SPACE));
  }

  public Boolean hasInsurance() {
    return findLogisticsOrders().stream()
            .anyMatch(lo -> lo.getInsurance() != null);
  }

  public Boolean isFragile(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getFragile()));
  }

  public Boolean isProneToBroke(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getProneToBroke()));
  }

  public Boolean isDoNotTilt(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getDoNotTilt()));
  }

  public String findHazardClassNames(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream()
            .map(LogisticsOrderEntity::getHazardClass)
            .filter(Objects::nonNull)
            .map(DangerClassesEntity::getUnNumber)
            .distinct()
            .collect(Collectors.joining(STR_COMMA_SPACE));
  }

  public Integer findNumberStackingTiers(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream()
            .map(LogisticsOrderEntity::getNumberStackingTiers).filter(Objects::nonNull)
            .min(Integer::compareTo).orElse(null);
  }

  public BigDecimal findTemperatureMax(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream()
            .map(LogisticsOrderEntity::getTemperatureMax).filter(Objects::nonNull)
            .min(BigDecimal::compareTo).orElse(null);
  }

  public BigDecimal findTemperatureMin(List<LogisticsOrderEntity> logisticsOrders) {
    return logisticsOrders.stream()
            .map(LogisticsOrderEntity::getTemperatureMin).filter(Objects::nonNull)
            .max(BigDecimal::compareTo).orElse(null);
  }

  /** Получить суммарный вес БРУТТО (кг) по всем заявкам документа */

  public BigDecimal findTotalGrossWeight() {
    List<TransportationLogViewEntity> lines = findLeverages();
    return lines.stream()
            .map(TransportationLogViewEntity::getGrossWeight)
            .filter(Objects::nonNull)
            .reduce(BigDecimal::add)
            .orElse(BigDecimal.ZERO);
  }

  /** Получить суммарное кол-во грузовых мест по всем тарным местам всех заявок документа */

  public Integer findTotalQtyPackages() {
    List<TransportationLogViewEntity> lines = findLeverages();
    return lines.stream()
            .map(TransportationLogViewEntity::getQtyPackages)
            .filter(Objects::nonNull)
            .reduce(Integer::sum)
            .orElse(0);
  }

  /** Получить строкой наименования грузов всех заявок документа с номером строки документа по порядку
   *
   * 	 */
  public String findShipmentNames() {
    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(this.id);
    Map<Integer, TransportationDocumentLine> linesWithNumber = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));
    Map<Integer, String> shipmentNames = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        LogisticsOrderEntity logisticsOrder = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
                entityManager.find(LogisticsOrderEntity.class, pair.getValue().logisticsorder_id), null);
        String shipmentName = findShipmentNameAndGovernmentContract(logisticsOrder);
        shipmentNames.put(pair.getKey(), shipmentName);
      }
    }
    return mapToStringWithCount(shipmentNames, "\n");
  }

  private String findShipmentNameAndGovernmentContract(LogisticsOrderEntity logisticsOrderEntity) {
    String result = "";
    if (logisticsOrderEntity != null) {
      String shipmentName = logisticsOrderEntity.getShipmentName();
      String governmentContract = logisticsOrderEntity.getSupplierContract() != null && logisticsOrderEntity.getSupplierContract().getGovernmentContract()  != null
              ? logisticsOrderEntity.getSupplierContract().getGovernmentContract().getStormSingleString() : null;
      if (shipmentName != null) {
        result += shipmentName;
      }
      if (governmentContract != null) {
        result += (", ГОЗ/ГОС " +  governmentContract);
      }
    }
    return result.equals("") ? null : result;
  }

  /** Получить строкой номера всех заявок документа с номером строки документа по порядку
   *
   * 	 */
  public String findLogisticOrdersCodes() {
    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(this.id);
    Map<Integer, TransportationDocumentLine> linesWithNumber = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));

    Map<Integer, String> logisticsOrdersCodes = new HashMap<>();
    for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
      if (pair.getValue().logisticsorder_id != null) {
        LogisticsOrderEntity logisticsOrder = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((entityManager, locale) -> entityManager.find(LogisticsOrderEntity.class, pair.getValue().logisticsorder_id), null);
        logisticsOrdersCodes.put(pair.getKey(), logisticsOrder.getCode());
      }
    }

    return mapToStringWithCount(logisticsOrdersCodes, ", ");
  }

  public CurrencyEntity findFinalCurrency() {
    List<Long> lineIds = findLeverages().stream()
            .map(EntityBase::getId)
            .distinct()
            .collect(Collectors.toList());

    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().in("id", lineIds));

    Long currency_id = null;
    for (TransportationDocumentLine line : lines) {
      if (currency_id == null) {
        currency_id = line.currency_id;
      } else if (!currency_id.equals(line.currency_id)) {
        currency_id = null;
        break;
      }
    }
    return findCurrency(currency_id);
  }

  private CurrencyEntity findCurrency(Long currency_id) {
    SystemParams systemParams = SystemParams.obtainRO();
    currency_id = currency_id == null ? systemParams.currency_id : currency_id;
    Long finalCurrency_id = currency_id;
    return getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.find(CurrencyEntity.class, finalCurrency_id), null);
  }

  public BigDecimal findTotalAmount() {

    BigDecimal sumAmount = BigDecimal.ZERO;

    List<Long> logisticsOrderIds = findLogisticsOrders().stream()
            .map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<LogisticsOrderInvoiceEntity> listInvoice = getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery(
                    "select e from LogisticsOrderInvoiceEntity e where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
            .setParameter("ids", logisticsOrderIds)
            .getResultList(), null);
    List<Long> currs = listInvoice.stream()
            .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
            .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
    SystemParams systemParams = SystemParams.obtainRO();
    ExchangeRatesService exchRatesService = Storm.getBean(ExchangeRatesService.class);

    for (LogisticsOrderInvoiceEntity enInvoice : listInvoice) {
      if (enInvoice.getCurrency() == null) {
        continue;
      }
      Long currencyId = enInvoice.getCurrency().getId();
      BigDecimal sum = enInvoice.getTotalAmount();
      if (currs.size() > 1 && !currencyId.equals(systemParams.currency_id)) {
        ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currencyId, enInvoice.getDateDocument());
        if (exchangeRate != null) {
          BigDecimal ratio = exchangeRate.getRatio() == null ? BigDecimal.ONE : BigDecimal.valueOf(exchangeRate.getRatio());
          BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
          if (exchangeRateValue != null) {
            int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
                    ? exchangeRate.getCurrencybase().getPlacesStore()
                    : 2;
            sum = sum.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP);
          }
        }
      }
      sumAmount = sumAmount.add(sum);
    }
    return sumAmount;
  }

  public String findShipmentInformation(String delimiter) {
    List<LogisticsOrderEntity> logisticsOrders = findLogisticsOrders();
    String isFragile = isFragile(logisticsOrders)  ? "Хрупкий" : null;
    String isProneToBroke = isProneToBroke(logisticsOrders) ? "Подвержен бою" : null;
    String isDoNotTilt = isDoNotTilt(logisticsOrders) ? "Не кантовать" : null;
    String hazardClassNames = findHazardClassNames(logisticsOrders) != null && !findHazardClassNames(logisticsOrders).equals("") ? "Класс опасности - " + findHazardClassNames(logisticsOrders) : null;
    String numberStackingTiers = findNumberStackingTiers(logisticsOrders) != null ? "Кол-во ярусов штабелирования - " + findNumberStackingTiers(logisticsOrders) : null;
    String temperatureMin = findTemperatureMin(logisticsOrders) != null ? "Минимальная t, °C: " + findTemperatureMin(logisticsOrders).toPlainString() : null;
    String temperatureMax = findTemperatureMax(logisticsOrders) != null ? "Максимальная t, °C: " + findTemperatureMax(logisticsOrders).toPlainString() : null;
    StringBuilder stringBuilder = new StringBuilder();
    if (isFragile != null) {
      stringBuilder.append(isFragile).append(delimiter);
    }
    if (isProneToBroke != null) {
      stringBuilder.append(isProneToBroke).append(delimiter);
    }
    if (isDoNotTilt != null) {
      stringBuilder.append(isDoNotTilt).append(delimiter);
    }
    if (hazardClassNames != null) {
      stringBuilder.append(hazardClassNames).append(delimiter);
    }
    if (numberStackingTiers != null) {
      stringBuilder.append(numberStackingTiers).append(delimiter);
    }
    if (temperatureMin != null) {
      stringBuilder.append(temperatureMin).append(delimiter);
    }
    if (temperatureMax != null) {
      stringBuilder.append(temperatureMax).append(delimiter);
    }
    String shipmentInformation = stringBuilder.toString();
    if (shipmentInformation.contains(STR_COMMA)) {
      return shipmentInformation.substring(0, shipmentInformation.lastIndexOf(STR_COMMA));
    }
    return shipmentInformation;
  }

  public String findEmployeeShortFullName() {
    EmployeeEntity foreman = this.foreman_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(EmployeeEntity.class, this.foreman_id), null) : null;
    return foreman != null ? foreman.getShortFullName() : null;
  }

  public String findShipperContactShortFullName() {
    ContractorContactEntity shipperContact = this.shipperContact_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorContactEntity.class, this.shipperContact_id), null) : null;
    return shipperContact != null ? findContactShortFullName(shipperContact) : null;
  }

  public String findReceiverContactShortFullName() {
    ContractorContactEntity receiverContact = this.receiverContact_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorContactEntity.class, this.receiverContact_id), null) : null;
    return receiverContact != null ? findContactShortFullName(receiverContact) : null;
  }

  public String findContractorContactShortFullName() {
    ContractorContactEntity contractorContact = this.contractorContact_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorContactEntity.class, this.contractorContact_id), null) : null;
    return contractorContact != null ? findContactShortFullName(contractorContact) : null;
  }


  private String findContactShortFullName(ContractorContactEntity contact) {
    return contact.getShortFullName();
  }

  public String findRecieverNameAndTaxpayerNumberAndLegalAddress() {
    ContractorEntity receiver = this.receiver_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.receiver_id), null) : null;
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(receiver);
  }

  public String findReceiverNameAndTaxpayerNumberAndLegalAddressFromLines() {
    Map<Integer, ContractorEntity> recievers = findShippers();
    Map<Integer, String> requisitesWithNumber = new HashMap<>();
    for (Map.Entry<Integer, ContractorEntity> pair : recievers.entrySet()) {
      requisitesWithNumber.put(pair.getKey(), findNameAndTaxpayerNumberAndLegalAddressByContractor(pair.getValue()));
    }
    return mapToStringWithCount(requisitesWithNumber, "\n");
  }

  public String findRecieverNameAndTaxpayerNumber() {
    ContractorEntity receiver = this.receiver_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.receiver_id), null) : null;
    return findNameAndTaxpayerNumberByContractor(receiver);
  }

  public String findShipperNameAndTaxpayerNumber() {
    ContractorEntity shipper = this.shipper_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.shipper_id), null) : null;
    return findNameAndTaxpayerNumberByContractor(shipper);
  }

  public String findShipperNameAndTaxpayerNumberAndLegalAddress() {
    ContractorEntity shipper = this.shipper_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.shipper_id), null) : null;
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(shipper);
  }

  public String findShipperNameAndTaxpayerNumberAndLegalAddressFromLines() {
    Map<Integer, ContractorEntity> shippers = findShippers();
    Map<Integer, String> requisitesWithNumber = new HashMap<>();
    for (Map.Entry<Integer, ContractorEntity> pair : shippers.entrySet()) {
      requisitesWithNumber.put(pair.getKey(), findNameAndTaxpayerNumberAndLegalAddressByContractor(pair.getValue()));
    }
    return mapToStringWithCount(requisitesWithNumber, "\n");
  }

  private String mapToStringWithCount(Map<Integer, String> map, String delimiter) {
    if (map.isEmpty()) {
      return null;
    }
    if (map.size() > 1) {
      StringBuilder sb = new StringBuilder();
      for (Map.Entry<Integer, String> pair : map.entrySet()) {
        sb.append(pair.getKey()).append(". ").append(pair.getValue()).append(delimiter);
      }
      return sb.deleteCharAt(sb.lastIndexOf(delimiter)).toString();
    } else {
      return String.format("%s", map.values().stream().findAny().orElse(""));
    }
  }

  public String findForemanNameAndTaxpayerNumberAndLegalAddress() {
    EmployeeEntity foreman = this.foreman_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(EmployeeEntity.class, this.foreman_id), null) : null;

    ContractorEntity contractor = foreman != null
            && foreman.getMlmNode() != null
            && foreman.getMlmNode().getSite() != null ? foreman.getMlmNode().getSite().getContractor() : null;
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(contractor);
  }

  public String findContractorNameAndTaxpayerNumberAndLegalAddress() {
    ContractorEntity contractor = this.contractor_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.contractor_id), null) : null;
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(contractor);
  }

  private String findNameAndTaxpayerNumberAndLegalAddressByContractor(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String nameAndTaxpayerNumber = findNameAndTaxpayerNumberByContractor(contractor);
    String legalAddress = null;
    if (contractor != null) {
      ContractorAddressEntity address = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery("select e from ContractorAddressEntity e " +
                      "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
              .setParameter("cId", contractor.getId())
              .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
              .getResultStream().findAny().orElse(null), null);
      legalAddress = address != null ? address.getFullAddress() : null;
    }
    if (!nameAndTaxpayerNumber.equals("")) {
      builder.append(nameAndTaxpayerNumber);
    }
    if (legalAddress != null) {
      builder.append(", ").append(legalAddress);
    }
    return builder.toString();
  }

  private String findNameAndTaxpayerNumberByContractor(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = null;
    String taxpayerNumber = null;
    if (contractor != null) {
      name = String.format("\"%s\"", contractor.getName());
      taxpayerNumber = "ИНН № " + contractor.getTaxpayerNumber();
    }
    if (name != null) {
      builder.append(name);
    }
    if (taxpayerNumber != null) {
      builder.append(", ").append(taxpayerNumber);
    }
    return builder.toString();
  }

  public String findContainerPlaceTypeQtyPackages() {
    Map<String, Integer> containerPlaceTypeQtyPackages = new HashMap<>();
    List<LeverageDocumentPackageEntity> packages = getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                            "where p.document.id =:docId", LeverageDocumentPackageEntity.class)
                    .setParameter("docId", this.id)
                    .getResultList(), null);
    for (LeverageDocumentPackageEntity pack : packages) {
      Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
      Container container = Container.findByID(Container.class, containerId);
      String key = null;
      Integer qty = pack.getQty() != null ? pack.getQty() : 0;
      if (container != null) {
        key = container.сontainerPlaceType;
      }
      if (containerPlaceTypeQtyPackages.containsKey(key)) {
        containerPlaceTypeQtyPackages.put(key, containerPlaceTypeQtyPackages.get(key) + qty);
      } else {
        containerPlaceTypeQtyPackages.put(key, qty);
      }
    }
    return containerPlaceTypeQtyPackages.entrySet().stream()
            .map(pair -> pair.getKey() + " - " + pair.getValue())
            .collect(Collectors.joining(", "));
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (this.str_code == null) {
      String prefix;
      String subkey = this.documentType;
      if (DOCUMENT_TYPE.MH.name().equals(this.documentType)) {
        prefix = "У_";
      } else if (DOCUMENT_TYPE.TR.name().equals(this.documentType)) {
        prefix = "Т_";
      } else if (DOCUMENT_TYPE.ST.name().equals(this.documentType)) {
        prefix = "Х_";
      } else {
        subkey = prefix = STR_EMPTY;
      }
      this.str_code = LastFieldKey.createLastFieldKey(usr, this.getClass(), "str_code", subkey, prefix);
    }
    if (TRUE.equals(this.inHouseExecution)) {
      this.contractor_id = null;
      this.contract_id = null;
      this.contractorContact_id = null;
    }
    if (!TRUE.equals(this.contractorNotification)) {
      this.contractorNotification = isSiteContractor();
    }
    if (entity.getStatus() != null) {
      if (entity.getStatus().getIsCompleted()) {
        if (!TRUE.equals(this.isClosed)) {
          this.isClosed = isSiteContractor();
        }
      }
    }

    // Если dateCalcEnd==NULL значит сбросили ОД и надо взять РД
    LocalDateTime checkDate = ScmoTools.coalesce(this.dateCalcEnd, this.getDateCalcEndEarliestLeverage());

    if (this.contractorsignatory_id == null) {
      this.contractormandate_id = null;
    }
    if (this.contractormandate_id != null && (entity.getContractormandate() == null || !Objects.equals(this.contractormandate_id, entity.getContractormandate().getId()))) {
      PowerOfAttorneyService poaService = getPowerOfAttorneyService();
      Boolean checkOk = poaService.checkPowerOfAttorney(this.contractormandate_id, checkDate);
      if (!checkOk) {
        String msg = String.format("На дату %s срок действия доверенности исполнителя истекает.", DateHelper.dateToString(checkDate, DateHelper.DATETIME_FORMAT_DD_MM_YYYY));
        throw new ApplicationException(msg);
      }
    }

    if (this.foremansignatory_id == null) {
      this.foremanmandate_id = null;
    }
    if (this.foremanmandate_id != null && (entity.getForemanmandate() == null || !Objects.equals(this.foremanmandate_id, entity.getForemanmandate().getId()))) {
      PowerOfAttorneyService poaService = getPowerOfAttorneyService();
      Boolean checkOk = poaService.checkPowerOfAttorney(this.foremanmandate_id, checkDate);
      if (!checkOk) {
        String msg = String.format("На дату %s срок действия доверенности заказчика истекает.", DateHelper.dateToString(checkDate, DateHelper.DATETIME_FORMAT_DD_MM_YYYY));
        throw new ApplicationException(msg);
      }
    }

    if (this.dateActualStart == null && this.dateActualEnd != null) {
      throw new ApplicationException("Не введена фактическая дата начала.");
    }
    if (this.dateActualStart != null && this.dateActualEnd != null && this.dateActualStart.isAfter(this.dateActualEnd)) {
      throw new ApplicationException("Фактическая дата начала не может быть позже фактической даты завершения.");
    }
    /**
     * При вводе ФД начала документа исполнения автоматически проставлять не только ФД начала его плеч, но и ФД начала их заходов (scmo_jm.JobStep).
     * При вводе ФД завершения документа исполнения автоматически проставлять не только ФД завершения его плеч, но и ФД завершения их заходов.
     */
    if (!Objects.equals(this.dateActualStart, entity.getDateActualStart()) || !Objects.equals(this.dateActualEnd, entity.getDateActualEnd())) {
      List<JobStepEntity> listJobStepEntity = em
          .createQuery(""
              + "select"
                + " e.firstJobstep"
              + " from TransportationLogViewEntity e"
              + " where e.document.id = :pDocId"
              , JobStepEntity.class)
          .setParameter("pDocId", this.getId())
          .getResultList()
          ;
      if (!listJobStepEntity.isEmpty()) {
        for (JobStepEntity enJobStep : listJobStepEntity) {
          JobStepLog mJobStepLog = StormEntity.findByID(JobStepLog.class, enJobStep.getId());
          if (!Objects.equals(this.dateActualStart, entity.getDateActualStart())) {
            mJobStepLog.date_actual_start = this.dateActualStart;
          }
          if (!Objects.equals(this.dateActualEnd, entity.getDateActualEnd())) {
            mJobStepLog.date_actual_end = this.dateActualEnd;
          }
          StormResult res = mJobStepLog.save(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
    }

    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

	private boolean isSiteContractor() {
    if (this.contractor_id == null) {
      return false;
    }
    return StormEntity.asList(Site.class, null, "", new Search()
        .eqUnquoted("contractor_id", this.contractor_id)
        .eqQuoted("site_type", SiteType.SITE_TYPE.LOGISTIC_SITE.name()))
      .stream().findAny().isPresent();
  }

  @Override
  public void afterSave(LeverageDocumentEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (!this.isJustCreated) {
      LeverageDocument dbDoc = StormEntity.findByIDInNewTransRO(LeverageDocument.class, this.id);
      if (dbDoc != null) {
        if (!Objects.equals(this.transportationType_id, dbDoc.transportationType_id)) {
          List<JobLeverage> leverages = StormEntity.asList(JobLeverage.class, usr, "",
                  new Search().eqUnquoted("document_id", this.id));
          for (JobLeverage jl : leverages) {
            jl.transportationType_id = this.transportationType_id;
            StormResult res = jl.save(usr, true, false, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res);
            }
          }
        }
      }
    }

    if (!this.getIsJustCreated()) {
      // Изменили РД завершения
      if (!Objects.equals(this.dateCalcEnd, entity.getDatePromisedEnd())) {
        Set<TransportationLogViewEntity> list = entity.getLines();
        if (list != null && !list.isEmpty()) {
          for (TransportationLogViewEntity enLeverage : list) {
            JobStepEntity enJs = enLeverage.getFirstJobstep();
            if (enJs != null) {
              enJs.setDatePromisedEnd(this.dateCalcEnd);
            }
          }
        }
      }
    }
  }

  protected static PowerOfAttorneyService getPowerOfAttorneyService() {
    return Storm.getBean(PowerOfAttorneyService.class);
  }

  public String fillForemanContact() {
  	IEmployeeService empService = Storm.getBean(IEmployeeService.class);
    String name = this.findEmployeeShortFullName();

    User foremanUser = null;
    Long usrId = empService.getUserByEmployee(this.foreman_id);
    if (usrId!=null) {
    	foremanUser = StormEntity.findByID(User.class, usrId);
    }

    StringBuilder builder = new StringBuilder();
    if (name != null) {
      builder.append(name);
    }
    if (name != null && foremanUser != null && foremanUser.phone != null) {
      builder.append(", тел. ");
    }
    if (foremanUser != null && foremanUser.phone != null) {
      builder.append(foremanUser.phone);
    }
    return builder.toString();
  }

  public String findRoute() {
    String shipperAddress = findFullAddress(this.shipperAddress_id) != null ? findFullAddress(this.shipperAddress_id) : null;
    String receiverAddress = findFullAddress(this.receiverAddress_id) != null ? findFullAddress(this.receiverAddress_id) : null;
    return shipperAddress != null && receiverAddress != null ? shipperAddress + " - \n" + receiverAddress : "";
  }

  public String findFullAddress(Long address_id) {
    if (address_id == null) {
      return null;
    }
    ContractorAddressEntity address = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorAddressEntity.class, address_id), null);
    return address != null ? address.getFullAddress() : null;
  }

  public Map<Integer, ContractorEntity> findShippers() {
    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(this.id);
    Map<Integer, TransportationDocumentLine> linesWithNumber = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));
    Map<Integer, ContractorEntity> shippers = new HashMap<>();

    if (this.shipper_id == null) {
      shippers = findShippersFromLines(linesWithNumber);
      for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
        if (pair.getValue().shipper_id != null) {
          ContractorEntity shipperEnt = Storm.getBean(IDataSource.class)
                  .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorEntity.class, pair.getValue().shipper_id), null);
          shippers.put(pair.getKey(), shipperEnt);
        }
      }
    } else {
      ContractorEntity shipper = Storm.getBean(IDataSource.class)
              .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorEntity.class, this.shipper_id), null);
      shippers.put(0, shipper);
    }
    return shippers;
  }

  private Map<Integer, ContractorEntity> findShippersFromLines(Map<Integer, TransportationDocumentLine> linesWithNumber) {
    Map<Integer, ContractorEntity> shippersWithLineNumber = new HashMap<>();

    for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
      if (pair.getValue().shipper_id != null) {
        ContractorEntity shipperEnt = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((em, locale) -> em.find(ContractorEntity.class, pair.getValue().shipper_id), null) ;
        shippersWithLineNumber.put(pair.getKey(), shipperEnt);
      }
    }
    return shippersWithLineNumber;
  }

  public String findShippersAddresses() {
    Map<Integer, ContractorAddressEntity> shippersAddresses = findShippersAddressesFromLines();
    return findAddress(shippersAddresses);
  }

  public String findReceiversAddresses() {
    Map<Integer, ContractorAddressEntity> receiversAddresses = findReceiversAddressesFromLines();
    return findAddress(receiversAddresses);
  }

  private String findAddress(Map<Integer, ContractorAddressEntity> addresses) {

    Map<Integer, String> fullAddresses = new HashMap<>();
    for (Map.Entry<Integer, ContractorAddressEntity> pair : addresses.entrySet()) {
      String fullAddress = pair.getValue().getFullAddress();
      fullAddresses.put(pair.getKey(), fullAddress);
    }
    return mapToStringWithCount(fullAddresses, "\n");
  }

  private Map<Integer, ContractorAddressEntity> findShippersAddressesFromLines() {
    Map<Integer, ContractorAddressEntity> shippersAddresses = new HashMap<>();
    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(this.id);
    Map<Integer, TransportationDocumentLine> linesWithNumber = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));

    if (shipper_id == null) {
      for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
        if (pair.getValue().shipperAddress_id != null) {
          ContractorAddressEntity address = Storm.getBean(IDataSource.class)
                  .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, pair.getValue().shipperAddress_id), null);
          shippersAddresses.put(pair.getKey(), address);
        }
      }
    } else {
      if (this.shipperAddress_id != null) {
        ContractorAddressEntity address = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, this.shipperAddress_id), null);
        shippersAddresses.put(0, address);
      }
    }
    return shippersAddresses;
  }

  private Map<Integer, ContractorAddressEntity> findReceiversAddressesFromLines() {
    Map<Integer, ContractorAddressEntity> receiversAddresses = new HashMap<>();
    List<TransportationDocumentLine> lines = TransportationDocument.lstTransportationDocumentLine(this.id);
    Map<Integer, TransportationDocumentLine> linesWithNumber = lines.stream().collect(Collectors.toMap(line -> lines.indexOf(line) + 1, obj -> obj));

    if (receiver_id == null) {
      for (Map.Entry<Integer, TransportationDocumentLine> pair : linesWithNumber.entrySet()) {
        if (pair.getValue().receiverAddress_id != null) {
          ContractorAddressEntity address = Storm.getBean(IDataSource.class)
                  .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, pair.getValue().receiverAddress_id), null);
          receiversAddresses.put(pair.getKey(), address);
        }
      }
    } else {
      if (this.receiverAddress_id != null) {
        ContractorAddressEntity address = Storm.getBean(IDataSource.class)
                .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, this.receiverAddress_id), null);
        receiversAddresses.put(0, address);
      }
    }
    return receiversAddresses;
  }
}
