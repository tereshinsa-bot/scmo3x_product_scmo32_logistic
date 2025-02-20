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
import org.jfree.util.Log;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.ClassFindUtils;
import ru.rightstep.core.utils.DateHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.AbstractLeverageLog;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.JobLeverageOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.ContractorContactLookup;
import ru.rightstep.logistic.models.scmo_mdm.ContractorContactPhoneLookup;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.dm.CustomerOrderLineEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrder;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_mdm.service.PowerOfAttorneyService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityWorkflow;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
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
import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument.SERVICES;
import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = SERVICES, ru = "Детализация")
@StormLang(ru = "Документы исполнения", en = "Documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
@StormSmartPack(shortPackRef = true)
public class LeverageDocument extends StormEntityWorkflow<LeverageDocumentEntity> implements ITreeView, IOverrideMetaEntityRefs {

  public static final String SERVICES = "Services";

  public static final String ERR_DELETE_STATUS = "You cannot delete the document, since it is processed or obsolete.";
  public static final String ERR_DELETE_NEED_OBSOLETE = "You cannot delete the document %s, since it has attachments or comments. Use obsolete.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_DELETE_STATUS, "Удалить Документ исполнения нельзя, так как он Выполняется или Аннулирован.");
    LangRU.put(ERR_DELETE_NEED_OBSOLETE, "Удалить Документ исполнения %s нельзя, так как у него есть Вложения или Комментарии. Используйте аннулирование ДИ.");
  }

  /** Учитывать класс в LeverageDocument::streamChildren */
  protected boolean useInLeverageDocumentStreamChildren() {
    return false;
  }

  private List<Class<? extends LeverageDocument>> getSubClasses() {
    return ClassFindUtils.getInstance().getNonAbstractClasses(LeverageDocument.class).stream()
      .filter(clazz -> {
        try {
          LeverageDocument doc = clazz.getDeclaredConstructor().newInstance();
          return doc.useInLeverageDocumentStreamChildren();
        } catch (Exception e) {
          Log.error(e.getLocalizedMessage(), e);
          throw new ApplicationException(e.getLocalizedMessage(), e);
        }
      })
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
    @StormLang(en = "Storing document", ru = "Документ исполнения поступления на СВХ")
    ST,
    @StormLang(en = "Shipment document", ru = "Документ исполнения отгрузки с СВХ")
    SH;

    public static class CONST {
      public static final String TR = "TR";
      public static final String MH = "MH";
      public static final String ST = "ST";
      public static final String SH = "SH";
    }
  }


  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef()
  @StormJPA("id")
  public Long document_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Тип документа", en = "Document type")
  @StormFixedSelect(enumClass = DOCUMENT_TYPE.class)
  @StormValidator(required = true, screenRequired = true)
  public String documentType;

  @StormColumn(orderNum = 10, useOnEdit = false, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "№ ДИ", en = "#")
  @StormTBD  //см. уточнения в overrideColEach наследников
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 22, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, forceShortPack = true,
    backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  public Long logisticsordertype_id;

  @StormColumn(orderNum = 23, useOnEdit = false,
    widgetParms = @StormWidgetParams(
    contexts = @StormContext(context = @StormContextItem(
      key = JobLeverageOrder.CRUD_LOOKUP_SHOW_COLUMNS,
      value = "logisticsorder_id,status_id,dateReceive,supplier_id," +
        "prevDocument_id,prevDocument_workflowStep_id,nextDocument_id,nextDocument_workflowStep_id,nextStatus_id"))
  ))
  @StormLang(ru = "№ заявки", en = "Order number")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, isMultiple = true, forceShortPack = true)
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = JobLeverageOrder.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Логистические заявки", en = "Logistics orders")
    )
  )
  @StormJPA(value = "logisticsOrders_ids", queryField = "lines_jobComponentLogistic_jcLogView_logisticsorder_ids")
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

  @StormColumn(orderNum = 31, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Площадь хранения (м2)", en = "Storing area (m2)")
  public BigDecimal storingArea;

  /* Транспортировка */
  @StormColumn(orderNum = 32, refreshFormOnChange = true)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true,
  backFilterJSGetter = "contractorBackFilterJS")
  @StormValidator(screenRequired = true)
  public Long contractor_id;

  @StormColumn(orderNum = 40, showOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  public Long contract_id;

  @StormColumn(orderNum = 50, refreshFormOnChange = true)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.contractor_id)" +
      ".eqUnq('!driver', false)" +
      ".eqUnq('!obsoleted', false).endBf")
  @StormValidator(screenRequired = true)
  public Long contractorContact_id;

  @StormColumn(orderNum = 60, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String contractorEmails_ids;

  @StormColumn(orderNum = 70, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String contractorPhones_ids;

//  @StormColumn(orderNum = 80, refreshFormOnChange = true)
//  @StormLang(ru = "Подписант", en = "Signatory")
//  public String contractorSignatory;

  @StormColumn(orderNum = 80, refreshFormOnChange = true)
  @StormLang(ru = "Подписант", en = "Signatory")
  @StormEntityRef(
      lazyLinkTo = ContractorContact.class, forceShortPack = true,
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
      lazyLinkTo = ContractorContactPowerOfAttorney.class, forceShortPack = true,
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
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  public LocalDateTime dateWaybill;

  @StormColumn(orderNum = 100, refreshFormOnChange = true)
  @StormLang(ru = "Собственный транспорт", en = "Own transport")
  public Boolean ownTransport = false;

//  @StormColumn(orderNum = 110)
//  @StormLang(ru = "ФИО водителя", en = "Driver's full name")
//  public String driverFullName;
  @StormColumn(orderNum = 110, refreshFormOnChange = true,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "ФИО водителя", en = "Driver's full name")
  @StormEntityRef(
      lazyLinkTo = ContractorContactLookup.class,
      backFilterJSGetter = "driverContactBackFilterJS",
      forceShortPack = true,
      validateOnChange = "ownTransport"
  )
  public Long driverContact_id;

  @StormColumn(orderNum = 120)
  @StormLang(ru = "Серия паспорта водителя", en = "Driver's passport series")
  public String driverPassportSeries;

  @StormColumn(orderNum = 130)
  @StormLang(ru = "Номер паспорта водителя", en = "Driver's passport number")
  public String driverPassportNumber;

  @StormColumn(orderNum = 140)
  @StormLang(ru = "Данные паспорта водителя", en = "Driver's passport data")
  public String driverPassportData;

  @StormColumn(orderNum = 150,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "Телефон водителя", en = "Driver's phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhoneLookup.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.driverContact_id || 0).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String driverPhones_ids;

  @StormColumn(orderNum = 160)
  @StormLang(ru = "Марка а/м", en = "Vehicle make")
  public String vehicleMake;

  @StormColumn(orderNum = 170,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "№ а/м", en = "Vehicle no.")
  @StormEntityRef(lazyLinkTo = TransportFleet.class,
    backFilterJSGetter = "transportfleetBackFilterJS",
    lookupShowColumns = {"name","stateNumber"}
  )
  @StormJPA("transportfleet_id")
  public Long transportfleet_id;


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
  @StormColumn(orderNum = 210, useOnEdit = false)
  @StormLang(ru = "ПД отгрузки", en = "Start date")
  @StormJPA("view_dateStart")
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 220, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateStart")
    ))
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  @StormJPA("view_dateCalcStart")
  public LocalDateTime dateCalcStart;

  public String getColoredStatusDateStart() {
    return this.dateStart != null && this.dateCalcStart != null &&
      this.dateCalcStart.isAfter(this.dateStart) ? ColorClass.base_red.getCode() : "";
  }

  @StormColumn(orderNum = 230,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(
      initDate = StormWidgetParams.CastToOption.startOf,
      dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME
    ))
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 240, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("view_dateDue")
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 250, useOnEdit = false, showOnTable = false,
    widgetType = StormColumn.widget.datepicker,
    widgetParms = @StormWidgetParams(
      castTo = StormWidgetParams.CastToOption.startOf,
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateEnd")
    ))
  @StormLang(ru = "РД доставки", en = "Calc end date")
  @StormJPA("view_datePromisedEnd")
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
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  @StormValidator(screenRequired = true)
  @StormJPA("shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 280, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна отгрузки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class, forceShortPack = true)
  @StormJPA("shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 290, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес отгрузки", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, forceShortPack = true)
  @StormJPA("shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 300, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузоотправителя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 310, showOnTable = false)
  @StormLang(ru = "E-mail грузоотправителя", en = "Shipper e-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String shipperEmails_ids;

  @StormColumn(orderNum = 320, showOnTable = false)
  @StormLang(ru = "Телефон грузоотправителя", en = "Shipper phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String shipperPhones_ids;


  /* Грузополучатель */
  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormJPA("receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 340, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна доставки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class, forceShortPack = true)
  @StormJPA("receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 350, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 360, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузополучателя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA("receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 370, showOnTable = false)
  @StormLang(ru = "E-mail грузополучателя", en = "Receiver e-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiverContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String receiverEmails_ids;

  @StormColumn(orderNum = 380, showOnTable = false)
  @StormLang(ru = "Телефон грузополучателя", en = "Receiver phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiverContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  public String receiverPhones_ids;


  /* Исполнитель */
  @StormColumn(orderNum = 390, refreshFormOnChange = true)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class, forceShortPack = true)
  public Long foreman_id;

  @StormColumn(orderNum = 400, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Подразделение", en = "Department")
  @StormEntityRef(lazyLinkTo = MlmNode.class, forceShortPack = true)
  @StormJPA("foreman_mlmNode_id")
  public Long foreman_mlmNode_id;

  /** Контрагент площадки */
  @StormColumn(useOnTable = false)
  @StormLang(ru = "Контрагент площадки подразделения ответственного", en = "Contractor foreman site")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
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
      lazyLinkTo = ContractorContact.class, forceShortPack = true,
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
      lazyLinkTo = ContractorContactPowerOfAttorney.class, forceShortPack = true,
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

  @StormColumn(orderNum = 490)
  @StormLang(ru = "Акт приема, №", en = "Receipt document")
  public String documentReceipt;

  @StormColumn(orderNum = 491)
  @StormLang(ru = "Дата Акта приема", en = "Receipt document date")
  public LocalDateTime dateDocumentReceipt;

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
  @StormEntityRef(lazyLinkTo = ContractorLog.class, isMultiple = true, forceShortPack = true)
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
  @StormEntityRef(lazyLinkTo = Contract.class, isMultiple = true, forceShortPack = true)
  public String supplierContract_ids;


  @StormColumn(orderNum = 520, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class, isMultiple = true, forceShortPack = true)
  public String programClassification_ids;

  @StormColumn(orderNum = 530, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Проект", en = "Project")
  @StormEntityRef(lazyLinkTo = Classifier.class, isMultiple = true, forceShortPack = true)
  public String projectClassification_ids;

  @StormColumn(orderNum = 540, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Номер заказа", en = "Customer order")
  @StormEntityRef(lazyLinkTo = CustomerOrder.class, isMultiple = true, forceShortPack = true)
  public String customerorder_ids;

  @StormColumn(orderNum = 550, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class, isMultiple = true, forceShortPack = true)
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

  @StormColumn(orderNum = 705, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 710, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormEntityRef(lazyLinkTo = DangerClasses.class, isMultiple = true, forceShortPack = true, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
  public String hazard_class_ids;

  @StormColumn(orderNum = 740, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 750, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 760, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 770, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Количество мест", en = "Number of packages")
  public Integer number_of_packages;

  @StormColumn(orderNum = 900, useOnEdit = false, showOnTable = false, isPersisted = false, widgetType = textArea)
  @StormLang(ru = "Задание", en = "Description")
  public String description;

  @StormColumn(orderNum = 910)
  @StormLang(ru = "Собственное исполнение", en = "In-house execution")
  public Boolean inHouseExecution = false;

  @StormColumn(orderNum = 920, widgetType = textArea)
  @StormLang(ru = "Отчет о проделанной работе", en = "Report on work done")
  public String reportWorkDone;

  @StormColumn(orderNum = 930, showOnTable = false, useOnEdit = false)
  @StormLang(en = "Warehouse", ru = "Склад")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long stockNode_id;

  @StormColumn(orderNum = 940, showOnTable = false, useOnEdit = false)
  @StormLang(ru = "Склад отгрузки", en = "Shipping warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long shippingStockNode_id;

  @StormColumn(orderNum = 950, showOnTable = false, useOnEdit = false)
  @StormLang(ru = "Склад поставки", en = "Storing warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long storingStockNode_id;

  @StormColumn(orderNum = 960, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormEntityRef(lazyLinkTo = Bundle.class)
  public Long bundle_id;

  @StormColumn(orderNum = 970, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Статус пакета", en = "Bundle status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("bundle_status_id")
  public Long bundleStatus_id;

  @StormColumn(orderNum = 980, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Номер ДИ в пакете", en = "Bundle sequence")
  public Integer bundleSequence;


  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentServiceGenerate.class,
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

  /** Родительский ДИ */
  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long parentDocument_id;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean isSiteContractor = false;

  /** Дата, на которую проверяется срок действия доверенности */
  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public LocalDateTime mandateCheckDate;

  @Deprecated
  @StormColumn(useOnTable = false)
  @StormLang(ru = "Телефон водителя", en = "Driver's phone")
  public String driverPhone;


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
          case "contractormandate_id":
            col.use_on_edit = (col.use_on_edit && this.contractorsignatory_id != null);
            break;
          case "foremanmandate_id":
            col.use_on_edit = (col.use_on_edit && this.foremansignatory_id != null);
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    IDataSource ds = getDataSource();
    switch (fieldName) {
      case "contractorsignatory_id":
        this.contractormandate_id = null;
        break;
      case "foreman_id":
        if (this.foreman_id == null) {
          this.foremanEmail = null;
          this.foremanPhone = null;
          this.foreman_mlmNode_id = null;
        } else {
          IEmployeeService empService = Storm.getBean(IEmployeeService.class);
          Long foremanUserId = empService.getUserByEmployee(this.foreman_id);
          if (foremanUserId != null) {
            UserEntityBase user = ds.executeInCommonTransaction((em, l) -> em.find(UserEntityBase.class, foremanUserId), null);
            this.foremanEmail = user.getEmail();
            this.foremanPhone = user.getPhone();
          }
          this.foreman_mlmNode_id = ds.executeInCommonTransaction((em, l) ->
            Optional.ofNullable(em.find(EmployeeEntity.class, this.foreman_id))
              .map(EmployeeEntity::getMlmNode).filter(Objects::nonNull)
              .map(EntityBase::getId).orElse(null), null);
        }
        break;
      case "foremansignatory_id":
        this.foremanmandate_id = null;
        break;
      case "contractor_id":
        this.contract_id = null;
        this.contractorContact_id = null;
        this.contractorEmails_ids = null;
        this.contractorPhones_ids = null;
        this.contractorsignatory_id = null;
        this.contractormandate_id = null;
        this.ownTransport = false;
//        this.driverFullName = null;
        this.driverContact_id = null;
        this.driverPassportSeries = null;
        this.driverPassportNumber = null;
        this.driverPassportData = null;
        this.driverPhone = null;
        this.driverPhones_ids = STR_EMPTY;
        this.vehicleMake = null;
//        this.vehicleNo = null;
        this.transportfleet_id = null;
        break;
      case "contractorContact_id":
        if (this.contractorContact_id == null) {
          this.contractorEmails_ids = null;
          this.contractorPhones_ids = null;
        } else {
          this.contractorEmails_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.contractorContact_id)).map(Object::toString).orElse(null);
          this.contractorPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.contractorContact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "shipperContact_id":
        if (this.shipperContact_id == null) {
          this.shipperEmails_ids = STR_EMPTY;
          this.shipperPhones_ids = STR_EMPTY;
        } else {
          this.shipperEmails_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.shipperContact_id)).map(Object::toString).orElse(null);
          this.shipperPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.shipperContact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "receiverContact_id":
        if (this.receiverContact_id == null) {
          this.receiverEmails_ids = STR_EMPTY;
          this.receiverPhones_ids = STR_EMPTY;
        } else {
          this.receiverEmails_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.receiverContact_id)).map(Object::toString).orElse(null);
          this.receiverPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.receiverContact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "ownTransport":
        this.driverContact_id = null;
        this.driverPhone = null;
        this.driverPhones_ids = STR_EMPTY;
        this.transportfleet_id = null;
        if (TRUE.equals(this.ownTransport)) {
          this.contractor_id = null;
          this.contract_id = null;
          this.contractorContact_id = null;
          this.contractorsignatory_id = null;
          this.contractormandate_id = null;
          this.contractorOrderNumber = null;
          this.contractorEmails_ids = STR_EMPTY;
          this.contractorPhones_ids = STR_EMPTY;
          this.contractorNotification = false;
        }
        break;
      case "driverContact_id":
        String phone = null;
        String phoneIds = null;
        if (this.driverContact_id != null) {
          ContractorContact mContractorContact = ContractorContact.findByIDRO(ContractorContact.class, this.driverContact_id);
          if (mContractorContact != null) {
            phone = mContractorContact.phone;
            phoneIds = mContractorContact.phones_ids;
          }
        }
        this.driverPhone = phone;
        this.driverPhones_ids = phoneIds;
        break;
    }
    int i = 0;
    int end = 2;
    for (MetaEntityField col : cols) {
      switch (col.field_name) {
        case "contractormandate_id":
          col.use_on_edit = (col.use_on_edit && this.contractorsignatory_id != null);
          i++;
          break;
        case "foremanmandate_id":
          col.use_on_edit = (col.use_on_edit && this.foremansignatory_id != null);
          i++;
          break;
      }
      if (end == i) {
        break;
      }
    }
    return cols;
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends LeverageDocumentEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    int limit = 15000;
    List<Long> ids = entities.stream().limit(limit).map(EntityBase::getId).collect(Collectors.toList());
    if (ids.size() == 0) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    em.createQuery("select e from LeverageDocumentEntity e " +
      " left join fetch e.shipperContact " +
      " left join fetch e.receiverContact " +
      " left join fetch e.contractorContact " +
      " left join fetch e.shipperAddress " +
      " left join fetch e.receiverAddress " +
      " left join fetch e.shipperEmails " +
      " left join fetch e.receiverEmails " +
      " left join fetch e.shipperPhones " +
      " left join fetch e.receiverPhones " +
      " left join fetch e.workflowStep " +
      " left join fetch e.transportationType " +
      " left join fetch e.foreman foreman " +
      " left join fetch foreman.mlmNode mlmNode " +
      " left join fetch mlmNode.view " +
      " left join fetch e.lines lines " +
      " left join fetch lines.jobComponentLogistic leverage " +
      " left join fetch leverage.jobcomponent " +
      " left join fetch leverage.shipperEmails " +
      " left join fetch leverage.receiverEmails " +
      " left join fetch leverage.shipperPhones " +
      " left join fetch leverage.receiverPhones " +
      " left join fetch leverage.documentLines " +
      " left join fetch leverage.jcLogView jcLogView " +
      " left join fetch jcLogView.logisticsorder logisticsorder " +
      " left join fetch jcLogView.firstJobstep " +
      " left join fetch jcLogView.prevStatus " +
      " left join fetch logisticsorder.routerevision " +
      " left join fetch logisticsorder.logOrderInvoiceList logOrderInvoiceList " +
      " left join fetch logisticsorder.logisticsOrderType " +
      " left join fetch logisticsorder.supplier " +
      " left join fetch logisticsorder.supplierContract " +
      " left join fetch logisticsorder.programClassification " +
      " left join fetch logisticsorder.projectClassification " +
      " left join fetch logisticsorder.analytics analytics " +
      " left join fetch logisticsorder.deliveryObjective " +
      " left join fetch logisticsorder.governmentContracts " +
      " left join fetch logisticsorder.costcenter " +
      " left join fetch logisticsorder.analyticalObject " +
      " left join fetch logisticsorder.cashflowbidgetitem " +
      " left join fetch logisticsorder.fundingSource " +
      " left join fetch logOrderInvoiceList.currency " +
      " left join fetch analytics.customerorder " +
      " where e.id in (:ids) ", LeverageDocumentEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from LeverageDocumentEntity e " +
        " left join fetch e.leverageDocumentServices " +
        "where e.id in (:ids)", LeverageDocumentEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from LeverageDocumentEntity e " +
        " left join fetch e.lines lines " +
        " left join fetch lines.jobComponentLogistic leverage " +
        " left join fetch leverage.jcLogView jcLogView " +
        " left join fetch jcLogView.logisticsorder logisticsorder " +
        " left join fetch logisticsorder.colList " +
        " where e.id in (:ids) ", LeverageDocumentEntity.class)
        .setParameter("ids", ids)
        .getResultList();
    em.createQuery("select e from LeverageDocumentEntity e " +
        " left join fetch e.contractorPhones contractorPhones " +
        " left join fetch contractorPhones.contractorContact " +
        " where e.id in (:ids) ", LeverageDocumentEntity.class)
        .setParameter("ids", ids)
        .getResultList();
    em.createQuery("select e from LeverageDocumentEntity e " +
        " left join fetch e.contractorEmails contractorEmails" +
        " left join fetch contractorEmails.contractorContact " +
        " where e.id in (:ids) ", LeverageDocumentEntity.class)
        .setParameter("ids", ids)
        .getResultList();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
    IEmployeeService empService = Storm.getBean(IEmployeeService.class);
    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());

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

    // Суммовые данные по тарным местам
    Map<Long, List<Object[]>> mapPackages = em
      .createQuery("select " +
        "  e.document.id, " +
        "  sum(round(coalesce(e.dimLength,0) * coalesce(e.dimWidth,0) * coalesce(e.dimHeight,0) / 1000000000, 3)), " /* Объем (из мм3 переводим в м3) */ +
        "  sum(coalesce(e.paidWeight,0)), " /* Платный вес (кг) */ +
        "  sum(coalesce(e.grossWeight,0) * coalesce(e.qty,0)), " /* Общий вес БРУТТО (кг) */ +
        "  sum(round(coalesce(e.dimLength,0) * coalesce(e.dimWidth,0) / 1000000, 2)), " /* Площадь хранения (м2) */ +
        "  count(e)" +
        "from LeverageDocumentPackageEntity e " +
        "where e.document.id in (:ids) " +
        "group by e.document.id", Object[].class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy((o) -> (Long) o[0]));

    Set<Long> siteContractors = lstSiteContractors(em);

    Map<Long, BigDecimal> amountMap = invoiceService.getSumAmountBasicCurrencyByDocument(ids, systemParams.currency_id);

    for (StormEntity model : models) {
      LeverageDocument m = (LeverageDocument) model;
      LeverageDocumentEntity entity = em.find(LeverageDocumentEntity.class, model.id);

      m.amount_basic_currency = amountMap.get(model.id);
      m.isSiteContractor = m.contractor_id != null && siteContractors.contains(m.contractor_id);
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }

      m.logisticsorder_packages_volum = BigDecimal.ZERO;
      m.logisticsorder_packages_paid_weight = BigDecimal.ZERO;
      m.logisticsorder_packages_total_gross_weight = BigDecimal.ZERO;
      if (mapPackages.containsKey(m.id)) {
        Object[] packageSum = mapPackages.get(m.id).get(0);
        m.logisticsorder_packages_volum = ((BigDecimal) packageSum[1]).setScale(3, RoundingMode.HALF_UP);
        m.logisticsorder_packages_paid_weight = ((BigDecimal) packageSum[2]).setScale(2, RoundingMode.HALF_UP);
        m.logisticsorder_packages_total_gross_weight = ((BigDecimal) packageSum[3]).setScale(2, RoundingMode.HALF_UP);
        m.storingArea = ((BigDecimal) packageSum[4]).setScale(2, RoundingMode.HALF_UP);
        m.number_of_packages = ((Long) packageSum[5]).intValue();
      }

      if (entity.getLines() != null && !entity.getLines().isEmpty()) {
        m.executionTime = serviceLeverageDocument.calcExecutionTime(model.id);

        LogisticsOrderTypeEntity enMinLogisticsOrderTypePriority = null;
        LocalDateTime maxDateReceive = null;
        Set<String> listLogisticsorderShipments = new HashSet<String>();
        JobComponentLogisticViewEntity enWorstJobComponentLogisticView = null;
        Set<String> listDescription = new HashSet<String>();
        Set<Long> listSupplierIds = new HashSet<Long>();
        Set<Long> listSupplierContractIds = new HashSet<Long>();
        Set<Long> listProgramClassificationIds = new HashSet<Long>();
        Set<Long> listProjectClassificationIds = new HashSet<Long>();
        Set<Long> listCustomerorderIds = new HashSet<Long>();
        Set<Long> listColListIds = new HashSet<Long>();
        Set<Long> listDeliveryObjectiveIds = new HashSet<Long>();
        Set<Long> listGoodsOwnerIds = new HashSet<>();
        Set<Long> setGovernmentContractIds = new HashSet<>();
        Set<Long> listCostcenterIds = new HashSet<Long>();
        Set<Long> listAnalyticalObjectIds = new HashSet<Long>();
        Set<Long> listCashflowbidgetitemIds = new HashSet<Long>();
        Set<Long> listFundingSourceIds = new HashSet<Long>();

        List<JobComponentLogisticEntity> leverages = entity.getLeverages();
        leverages.sort(new Comparator<JobComponentLogisticEntity>() {
          @Override
          public int compare(JobComponentLogisticEntity l, JobComponentLogisticEntity r) {
            return l.getLogisticsOrder().getId().compareTo(r.getLogisticsOrder().getId());
            }
          }
        );
        for (JobComponentLogisticEntity enJobComponentLogistic : leverages) {

//          LogisticsOrderEntity enLogisticsOrder = enJobComponentLogistic.getLogisticsOrder();
          JobComponentLogisticViewEntity enJobComponentLogisticView = enJobComponentLogistic.getJcLogView();
          LogisticsOrderEntity enLogisticsOrder = enJobComponentLogisticView.getLogisticsorder();


          // Если у заявок разные виды, то указывается наименьшее значение по приоритету
          LogisticsOrderTypeEntity enLogisticsOrderTypePriority = enLogisticsOrder.getLogisticsOrderType();
          if (
              enMinLogisticsOrderTypePriority == null
              ||
              enMinLogisticsOrderTypePriority.getPriority().compareTo(enLogisticsOrderTypePriority.getPriority()) > 0
              ) 
          {
            enMinLogisticsOrderTypePriority = enLogisticsOrderTypePriority;
          }

          // Если несколько заявок, то указывается самая поздняя из дат заявок.
          LocalDateTime dateReceive = enLogisticsOrder.getDateReceive();
          if (maxDateReceive == null || dateReceive.isAfter(maxDateReceive)) {
            maxDateReceive = dateReceive;
          }

          String shipmentName = enLogisticsOrder.getShipmentName();
          if (StringUtils.isNotBlank(shipmentName)) {
            listLogisticsorderShipments.add(shipmentName);
          }

          // Самый худщий статус предыдущего плеча для всех плеч в ДИ
          Integer prevStatusRank = enJobComponentLogisticView.getPrevStatusRank();
          if (prevStatusRank == null) {
            prevStatusRank = 0;
          }
          Integer prevStatusRankWorst = (enWorstJobComponentLogisticView == null ? null : enWorstJobComponentLogisticView.getPrevStatusRank());
          if (prevStatusRankWorst == null) {
            prevStatusRankWorst = 0;
          }
          if (
              enWorstJobComponentLogisticView == null 
              || 
              prevStatusRank.compareTo(prevStatusRankWorst) > 0
              ) 
          {
            enWorstJobComponentLogisticView = enJobComponentLogisticView;
          }

          if (StringUtils.isNotBlank(enJobComponentLogistic.getDescription())) {
            String description = enLogisticsOrder.getCode() + ": " + enJobComponentLogistic.getDescription();
            listDescription.add(description);
          }

          if (enLogisticsOrder.getSupplier() != null) {
            listSupplierIds.add(enLogisticsOrder.getSupplier().getId());
          }
          if (enLogisticsOrder.getSupplierContract() != null) {
            listSupplierContractIds.add(enLogisticsOrder.getSupplierContract().getId());
          }
          if (enLogisticsOrder.getProgramClassification() != null) {
            listProgramClassificationIds.add(enLogisticsOrder.getProgramClassification().getId());
          }
          if (enLogisticsOrder.getProjectClassification() != null) {
            listProjectClassificationIds.add(enLogisticsOrder.getProjectClassification().getId());
          }
          if (enLogisticsOrder.getAnalytics() != null && enLogisticsOrder.getAnalytics().getCustomerorder() != null) {
            listCustomerorderIds.add(enLogisticsOrder.getAnalytics().getCustomerorder().getId());
          }
          if (enLogisticsOrder.getColList() != null) {
            for (CustomerOrderLineEntity enCustomerOrderLineEntity : enLogisticsOrder.getColList()) {
              listColListIds.add(enCustomerOrderLineEntity.getId());
            }
          }
          if (enLogisticsOrder.getDeliveryObjective() != null) {
            listDeliveryObjectiveIds.add(enLogisticsOrder.getDeliveryObjective().getId());
          }
          if (enLogisticsOrder.getGovernmentContracts() != null) {
            setGovernmentContractIds.addAll(enLogisticsOrder.getGovernmentContracts().stream().map(EntityBase::getId).collect(Collectors.toList()));
          }
          if (enLogisticsOrder.getCostcenter() != null) {
            listCostcenterIds.add(enLogisticsOrder.getCostcenter().getId());
          }
          if (enLogisticsOrder.getAnalyticalObject() != null) {
            listAnalyticalObjectIds.add(enLogisticsOrder.getAnalyticalObject().getId());
          }
          if (enLogisticsOrder.getCashflowbidgetitem() != null) {
            listCashflowbidgetitemIds.add(enLogisticsOrder.getCashflowbidgetitem().getId());
          }
          if (enLogisticsOrder.getFundingSource() != null) {
            listFundingSourceIds.add(enLogisticsOrder.getFundingSource().getId());
          }
          if (enLogisticsOrder.getGoodsOwner() != null) {
            listGoodsOwnerIds.add(enLogisticsOrder.getGoodsOwner().getId());
          }

        }

        // Если у заявок разные виды, то указывается наименьшее значение по приоритету
        if (enMinLogisticsOrderTypePriority != null) {
          m.logisticsordertype_id = enMinLogisticsOrderTypePriority.getId();
        }
        // Если несколько заявок, то указывается самая поздняя из дат заявок.
        m.logisticsorder_datereceive = maxDateReceive;
        // Если несколько заявок, то они перечисляются через ";" сортировка по возрастанию
        m.logisticsorder_shipments = listLogisticsorderShipments
          .parallelStream()
          .sorted()
          .collect(Collectors.joining(";"))
        ;
        // Самый худщий статус предыдущего плеча для всех плеч в ДИ
        if (enWorstJobComponentLogisticView != null && enWorstJobComponentLogisticView.getPrevStatus() != null) {
          m.prevStatus_id = enWorstJobComponentLogisticView.getPrevStatus().getId();
        }
        // Если несколько заявок, то они перечисляются с новой строки, сортировка по возрастанию № заявки
        m.description = listDescription
          .stream()
          .collect(Collectors.joining(System.lineSeparator()))
        ;

        m.supplier_ids = listSupplierIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.supplierContract_ids = listSupplierContractIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.programClassification_ids = listProgramClassificationIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.projectClassification_ids = listProjectClassificationIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.customerorder_ids = listCustomerorderIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.colList_ids = listColListIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.deliveryObjective_ids = listDeliveryObjectiveIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.goodsOwner_ids = listGoodsOwnerIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.governmentContract_ids = setGovernmentContractIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.costcenter_ids = listCostcenterIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.analyticalObject_ids = listAnalyticalObjectIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.cashflowbidgetitem_ids = listCashflowbidgetitemIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;
        m.fundingSource_ids = listFundingSourceIds
            .parallelStream()
            .map(Object::toString)
            .sorted()
            .collect(Collectors.joining(LINKED_DELIM))
          ;

      }
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
    }

  }

  /** Получить список плеч по документу исполнения */
  protected List<JobComponentLogisticEntity> findLeverages() {
    if (ScmoTools.isEmptyId(this.id)) {
      return new ArrayList<>();
    }
    return getDataSource().executeInCommonTransaction((em, l) -> findLeverages(em), null);
  }

  private List<JobComponentLogisticEntity> findLeverages(EntityManager em) {
    LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, this.id);
    return doc != null ? doc.getLeverages() : new ArrayList<>();
  }

  public List<LogisticsOrderEntity> findLogisticsOrders() {
    return findLeverages().stream()
            .map(jcl -> jcl.getJcLogView().getLogisticsorder())
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
  }

  private static Set<Long> lstSiteContractors(EntityManager em) {
    Set<Long> siteContractors = em
      .createQuery("select distinct e.contractor.id from SiteEntity e " +
        "where e.siteType.siteType = :siteType and e.contractor is not null", Long.class)
      .setParameter("siteType", SiteType.SITE_TYPE.LOGISTIC_SITE)
      .getResultStream().collect(Collectors.toSet());
    return siteContractors;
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

  /** Максимальная РД начала плеча, из консолидируемых в ДИ */
  public LocalDateTime findDateCalcStart() {
    LocalDateTime _dateCalcStart = getDataSource().executeInCommonTransaction((em, l) -> {
      LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, this.id);
      return doc != null ? doc.getDateCalcStart() : null;
    }, null);
    return _dateCalcStart;
  }

  /** Максимальная РД завершения плеча, из консолидируемых в ДИ */
  public LocalDateTime findDateCalcEnd() {
    LocalDateTime _dateCalcEnd = getDataSource().executeInCommonTransaction((em, l) -> {
      LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, this.id);
      return doc != null ? doc.getDateCalcEnd() : null;
    }, null);
    return _dateCalcEnd;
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
            .map(DangerClassesEntity::getStormSingleString)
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
    List<JobComponentLogisticEntity> jcls = findLeverages();
    return jcls.stream()
            .map(jcl -> jcl.getJcLogView().getGrossWeight())
            .filter(Objects::nonNull)
            .reduce(BigDecimal::add)
            .orElse(BigDecimal.ZERO);
  }

  /** Получить суммарное кол-во грузовых мест по всем тарным местам всех заявок документа */

  public Integer findTotalQtyPackages() {
    List<JobComponentLogisticEntity> jcls = findLeverages();
    return jcls.stream()
            .map(jcl -> jcl.getJcLogView().getQtyPackages())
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

  /** Получить строкой номера всех заявок документа через переданный разделитель
   *
   * @param delimiter  - разделитель
   * 	 */
  public String findLogisticOrdersCodes(String delimiter) {
    List<JobComponentLogisticEntity> lines = findLeverages();
    return lines.stream()
            .map(JobComponentLogisticEntity::getLogisticsOrder).filter(Objects::nonNull)
            .map(LogisticsOrderEntity::getCode).filter(Objects::nonNull)
            .collect(Collectors.joining(delimiter));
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
    if (logisticsOrderIds.isEmpty()) {
      return sumAmount;
    }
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
    return foreman != null ? String.format("%s%s%s",
            foreman.getLastName() != null ? foreman.getLastName() : StormEntity.STR_EMPTY,
            foreman.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getFirstName(),
            foreman.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getMiddleName()) : null;
//            foreman.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getFirstName().charAt(0) + Storm.STR_DOT,
//            foreman.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getMiddleName().charAt(0) + Storm.STR_DOT) : null;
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
    return String.format("%s%s%s",
            contact.getLastName() != null ? contact.getLastName() : StormEntity.STR_EMPTY,
            contact.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getFirstName(),
            contact.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getMiddleName());
//            contact.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getFirstName().charAt(0) + Storm.STR_DOT,
//            contact.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getMiddleName().charAt(0) + Storm.STR_DOT);

  }

  public String findRecieverNameAndTaxpayerNumberAndLegalAddress() {
    ContractorEntity receiver = this.receiver_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(ContractorEntity.class, this.receiver_id), null) : null;
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(receiver);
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
      taxpayerNumber = contractor.getTaxpayerNumber() != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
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
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    // У наследников могут быть расширения моделей. При удалении основного класса, расширения не будут найдены, и помешают удалению.
    // Поэтому попытаемся определить класс наследника и удалим ДИ через него.
    if (LeverageDocument.class.equals(this.getClass())) {
      Class<? extends LeverageDocument> c = getDocumentClass();
      if (c != null) {
        LeverageDocument doc = StormEntity.findByID(c, this.id);
        if (doc != null) {
          UserBase usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
          StormResult res = doc.delete(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
          return true; //!!! Означает не вызывать стандартную операцию удаления
        }
      }
    }
    // Удаляем наследника либо не определили его класс, поэтому продолжим стандартное удаление
    return super.insteadOfDelete(model, em, appContext);
  }

  private Class<? extends LeverageDocument> getDocumentClass() {
    //TODO избавиться от хардкода классов наследников
    Class<? extends LeverageDocument> c = null;
    if (DOCUMENT_TYPE.MH.name().equals(this.documentType)) {
      c = MultipurposeHaulDocument.class;
    } else if (DOCUMENT_TYPE.TR.name().equals(this.documentType)) {
      c = TransportationDocument.class;
    } else if (DOCUMENT_TYPE.ST.name().equals(this.documentType)) {
      c = StoringDocument.class;
    } else if (DOCUMENT_TYPE.SH.name().equals(this.documentType)) {
      c = ShipmentDocument.class;
    } //TODO прочие типы ДИ надо тоже добавить, когда будут для них экраны
    return c;
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (TRUE.equals(this.inHouseExecution)) {
      this.contractor_id = null;
      this.contract_id = null;
      this.contractorContact_id = null;
    }
    this.isSiteContractor = this.contractor_id != null && lstSiteContractors(em).contains(this.contractor_id);
    if (entity.getStatus() != null) {
      if (entity.getStatus().getIsCompleted()) {
        if (!TRUE.equals(this.isClosed)) {
          this.isClosed = this.isSiteContractor;
        }
      }
    }

    LocalDateTime checkDate = ScmoTools.coalesce(this.mandateCheckDate, this.created_at);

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

    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

  @Override
  public void afterSave(LeverageDocumentEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (!this.isJustCreated) {
      LeverageDocument dbDoc = StormEntity.findByIDInNewTransRO(LeverageDocument.class, this.id);

      if (dbDoc != null) {
        if (!Objects.equals(this.transportationType_id, dbDoc.transportationType_id) ||
          !Objects.equals(this.foreman_id, dbDoc.foreman_id)) {
          List<JobLeverage> leverages = entity.getLeverages().stream()
            .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
            .map(EntityBase::getId)
            .map(id -> StormEntity.findByID(JobLeverage.class, id)).filter(Objects::nonNull)
            .collect(Collectors.toList());
          for (JobLeverage jl : leverages) {
            jl.transportationType_id = this.transportationType_id;
            jl.foreman_id = this.foreman_id;
            StormResult res = jl.save(usr, true, false, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res);
            }
          }
        }
      }

      Set<Long> loIds = new HashSet<>();
      for (JobComponentLogisticEntity enLeverage : entity.getLeverages()) {
        if (enLeverage.getJobcomponent() == null) {
          continue;
        }
        JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, enLeverage.getJobcomponent().getId());
        boolean leverageChanged = false;
        if (jobLeverage != null) {
          if (!Objects.equals(jobLeverage.logisticsorderShipper_id, jobLeverage.shipper_id)) {
            jobLeverage.shipperContact_id = this.shipperContact_id;
            jobLeverage.shipperEmails_ids = this.shipperEmails_ids;
            jobLeverage.shipperPhones_ids = this.shipperPhones_ids;
            leverageChanged = true;
          }
          if (!Objects.equals(jobLeverage.logisticsorderReceiver_id, jobLeverage.receiver_id)) {
            jobLeverage.receiverContact_id = this.receiverContact_id;
            jobLeverage.receiverEmails_ids = this.receiverEmails_ids;
            jobLeverage.receiverPhones_ids = this.receiverPhones_ids;
            leverageChanged = true;
          }
          if (dbDoc != null && !Objects.equals(this.dateCalcEnd, dbDoc.dateCalcEnd)) {
            jobLeverage.js_date_promised_end = this.dateCalcEnd;
            leverageChanged = true;
            if (jobLeverage.logisticsorder_id != null) {
              loIds.add(jobLeverage.logisticsorder_id);
            }
          }
          /**
           * При вводе ФД начала документа исполнения автоматически проставлять не только ФД начала его плеч, но и ФД начала их заходов (scmo_jm.JobStep).
           * При вводе ФД завершения документа исполнения автоматически проставлять не только ФД завершения его плеч, но и ФД завершения их заходов.
           */
          if (dbDoc != null && !Objects.equals(this.dateActualStart, dbDoc.dateActualStart)) {
            jobLeverage.js_date_actual_start = this.dateActualStart;
            leverageChanged = true;
          }
          if (dbDoc != null && !Objects.equals(this.dateActualEnd, dbDoc.dateActualEnd)) {
            jobLeverage.js_date_actual_end = this.dateActualEnd;
            leverageChanged = true;
          }
          if (leverageChanged) {
            StormResult res = jobLeverage.save(usr, false, false, context);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res.getLastMessage());
            }
          }
        }
      }
      if (!loIds.isEmpty()) { //изменили РД завершения, надо перепланировать заявки
        LogisticsOrderService loService = appContext.getBean(LogisticsOrderService.class);
        for (Long loId : loIds) {
          loService.planningLogisticsOrder(loId, usr);
        }
      }
    }
  }

  @Override
  public void beforeDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);
    UniversalReportLine.asList(UniversalReportLine.class, null, "", new Search().eqUnquoted("document_id", this.id))
            .forEach(line -> {
              StormResult res = line.delete(usr, true, true, context);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res);
              }
            });
    if (this.status_id != null) {
      StatusEntity status = entityManager.find(StatusEntity.class, this.status_id);
      if (status != null && (status.getIsProcessing() || status.getIsCompleted() || status.getIsObsolete())) {
        throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
          ERR_DELETE_STATUS, null));
      }
    }
    if (needObsoleteDocument(this.id, entityManager)) {
      throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
        ERR_DELETE_NEED_OBSOLETE, null, this.presentAsSingleString(),  this.str_code));
    }
  }

  /**
   * Проверка необходимости аннулирования ДИ вместо удаления
   *
   * @param documentId ID документа исполнения
   * @param entityManager
   * @return TRUE - ДИ необходимо аннулировать, FALSE - ДИ можно удалить
   */
  public static boolean needObsoleteDocument(Long documentId, EntityManager entityManager) {
    // Есть сообщения
    boolean toObsolete = entityManager
      .createQuery("select e.id from ObjectMessageEntity e where e.objectId = :objectId", Long.class)
      .setParameter("objectId", documentId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    // Есть вложения
    toObsolete = toObsolete || entityManager
      .createQuery("select e.id from FileToEntityBaseEntity e where e.entityId = :entityId", Long.class)
      .setParameter("entityId", documentId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    return toObsolete;

  }

  protected static PowerOfAttorneyService getPowerOfAttorneyService() {
    return Storm.getBean(PowerOfAttorneyService.class);
    //TODO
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
  
  public String fillVehicleNo() {
    String ret = null;
    if (this.transportfleet_id != null) {
      TransportFleet mTransportFleet = TransportFleet.findByIDRO(TransportFleet.class, this.transportfleet_id);
      if (mTransportFleet != null) {
        ret = mTransportFleet.presentAsSingleString();
      }
    }
    return ret;
  }

  public String getContractorBackFilterJS() {
    return "bf().eqUnq('!active', true).endBf";
  }

  public String getDriverContactBackFilterJS() {
    String ret;
    String bf = "bf().eqUnq('!contractor_id', %s || 0).eqUnq('!driver', true).eqUnq('!obsoleted', false).endBf";
    if (this.ownTransport != null && this.ownTransport) {
      // если атрибут ДИ Собственный транспорт = ДА , то Контактное лицо выбирать у Контрагента = Контрагент Площадки Подразделения отв. исполнителя.
      ret = "O.foreman_mlmNode_site_contractor_id";
    } else {
      // если атрибут ДИ Собственный транспорт = НЕТ , то Контактное лицо выбирать у Контрагента = ТЭК (исполнитель).
      ret = "O.contractor_id";
    }
    ret = String.format(bf,ret);
    return ret;
  }

  public String getTransportfleetBackFilterJS() {
    return STR_EMPTY;
  }

  public String fillDriverContact() {
    String ret = null;
    if (this.driverContact_id != null) {
      ContractorContact mContractorContact = ContractorContact.findByIDRO(ContractorContact.class, this.driverContact_id);
      if (mContractorContact != null) {
        ret = mContractorContact.presentAsSingleString();
      }
    }
    return ret;
  }

	@Override
	public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
		QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
		if (colSearch != null){
			SearchElement se = colSearch.getSearchElement("logisticsorder_routerevisions");
			if (se != null) {
				FieldExpression fldExp = new FieldExpression("lines_jobComponentLogistic_jcLogView_logisticsorder_routerevision_stormSingleString");
				FilterExpression fltExp = se.filterExpression(this.getClass());
				fltExp.setFieldExpression(fldExp);
				meta.attachFilterAnd(fltExp);
			}
      se = colSearch.getSearchElement("logisticsorder_type_id", Eq.class);
      if (se != null) {
        Long loTypeId = Long.parseLong(se.readFilterUnq());
        Integer priority = StormEntity.byIDRO(LogisticsOrderType.class, loTypeId)
          .map(type -> type.priority).orElse(null);
        if (priority != null) {
          meta.attachFilterAnd(
            FilterExpression.free(new FieldExpression("exists (select 1 from LeverageDocumentLineEntity line " +
              "join line.jobComponentLogistic.jobcomponent jc " +
              "join LogisticsOrderEntity lo on lo.id = jc.primarydemand.id " +
              "where line.document.id = {0} and lo.logisticsOrderType.id = :loTypeId) ", "id")));
          meta.putBindingParms("loTypeId", loTypeId);
          meta.attachFilterAnd(
            FilterExpression.free(new FieldExpression("not exists (select 1 from LeverageDocumentLineEntity line " +
              "join line.jobComponentLogistic.jobcomponent jc " +
              "join LogisticsOrderEntity lo on lo.id = jc.primarydemand.id " +
              "where line.document.id = {0} and lo.logisticsOrderType.priority < :priority) ", "id")));
          meta.putBindingParms("priority", priority);
        }
      }
		}
		return meta;
	}

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
      documentService.findAndAddMetaEntityRef(this.document_id, this.documentType, refs);
      return true;
    }
    return false;
  }

  public List<LeverageDocumentPackage> lstLeverageDocumentPackage() {
    return StormEntity.asList(LeverageDocumentPackage.class, null, "",
            new Search().eqUnquoted("document_id", this.id));
  }

  public String findReceiverPhoneNumbersSeparatedByComma() {
    return separatePhoneNumbersByDelimeter(findContractorContactPhoneNumbers(this.receiverContact_id), STR_COMMA_SPACE);
  }

  public String findShipperPhoneNumbersSeparatedByComma() {
    return separatePhoneNumbersByDelimeter(findContractorContactPhoneNumbers(this.shipperContact_id), STR_COMMA_SPACE);
  }

  public String findDriverPhoneNumbersSeparatedByComma() {
    return separatePhoneNumbersByDelimeter(findContractorContactPhoneNumbers(this.driverContact_id), STR_COMMA_SPACE);
  }

  public Collection<ContractorContactPhoneEntity> findContractorContactPhoneNumbers(Long contractorContactId) {
    return contractorContactId != null ? Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) ->
            entityManager.createQuery("select cc from ContractorContactPhoneEntity cc where cc.contractorContact.id =: ccId ", ContractorContactPhoneEntity.class)
            .setParameter("ccId", contractorContactId)
            .getResultList(), null) : null;
  }

  public String separatePhoneNumbersByDelimeter(Collection<ContractorContactPhoneEntity> phones, String delimeter) {
    return phones != null ? phones.stream()
            .map(ContractorContactPhoneEntity::getPhone)
            .collect(Collectors.joining(delimeter)) : null;
  }
}
