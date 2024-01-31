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

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.TransportationLogConf;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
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
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument.*;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.*;

@StormFieldGroupDef(fieldGroupName = SHIPPER_RECEIVER, ru = "Грузоотправитель&Грузополучатель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = TRANSPORTATION, ru = "Транспортировка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Особые требования")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = SERVICES, ru = "Детализация")
@StormLang(ru = "Документы исполнения", en = "Transportation documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
public class TransportationDocument extends StormEntityWorkflow<TransportationDocumentEntity> implements ITreeView {

  public static final String SHIPPER_RECEIVER = "Shipper&Receiver";
  public static final String DATES = "Dates";
  public static final String EXECUTOR = "Executor";
  public static final String TRANSPORTATION = "Transportation";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";
  public static final String SERVICES = "Services";
  public static final String SHIPMENT_INFORMATION = "Special requirements";

  private static final String JS_DRIVERPHONE = "function (x,o,oo) " +
    "{ return o.driverPhone == null || o.driverPhone == undefined || o.driverPhone == '' || /^\\+?[1-9][0-9()-]{7,14}$/.test(o.driverPhone) " +
    "? true : \"@{input format +7(900)111-11-11_@@_формат ввода +7(900)111-11-11}@\";}";

//  public final static String ERR_TRANSPORTATION_ATTRIBUTES = "Transportation details are not specified.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
//    LangRU.put(ERR_TRANSPORTATION_ATTRIBUTES, "Реквизиты транспортировки \"ТЭК\", \"Договор\", \"Ответственный\", \"Вид транспорта\" должны быть заполнены.");
  }


  @StormColumn(orderNum = 10, useOnEdit = false, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "№ ДИ", en = "#")
  @StormJPA("code")
  public String str_code;


  /* Транспортировка */
  @StormColumn(orderNum = 50)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  @StormJPA("contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 51, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 52)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(orderNum = 53, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("contractorContact_email")
  public String contractorEmail;

  @StormColumn(orderNum = 54, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("contractorContact_phone")
  public String contractorPhone;

  @StormColumn(orderNum = 55, refreshFormOnChange = true)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Подписант", en = "Signatory")
  public String contractorSignatory;

  @StormColumn(orderNum = 56)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Доверенность", en = "Mandate")
  public String contractorMandate;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Собственный транспорт", en = "Own transport")
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  public Boolean ownTransport;

  @StormColumn(orderNum = 61)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "ФИО водителя", en = "Driver's full name")
  public String driverFullName;

  @StormColumn(orderNum = 62)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Серия паспорта водителя", en = "Driver's passport series")
  public String driverPassportSeries;

  @StormColumn(orderNum = 63)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Номер паспорта водителя", en = "Driver's passport number")
  public String driverPassportNumber;

  @StormColumn(orderNum = 64)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Данные паспорта водителя", en = "Driver's passport data")
  public String driverPassportData;

  @StormColumn(orderNum = 65)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Телефон водителя", en = "Driver's phone")
  @StormValidator(js = JS_DRIVERPHONE)
  public String driverPhone;

  @StormColumn(orderNum = 66)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "Марка а/м", en = "Vehicle make")
  public String vehicleMake;

  @StormColumn(orderNum = 67)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  @StormLang(ru = "№ а/м", en = "Vehicle no.")
  public String vehicleNo;


  @StormColumn(orderNum = 70, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormValidator(screenRequired = true)
  public Long status_id;

  @StormColumn(orderNum = 71, showOnTable = false)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  @StormJPA("contractorNotification")
  public Boolean contractorNotification;

  @StormColumn(orderNum = 72, useOnEdit = false)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA("transportationType_id")
  public Long transportationType_id;


  /* Даты */
  @StormColumn(orderNum = 90, useOnEdit = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ПД отгрузки", en = "Start date")
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 91, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDate")
    ))
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  public LocalDateTime dateCalcStart;

  @StormColumn(orderNum = 92)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 93, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 94, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "РД доставки", en = "Calc end date")
  public LocalDateTime dateCalcEnd;

  @StormColumn(orderNum = 95)
  @StormFieldGroup(fieldGroupName = DATES)
  @StormLang(ru = "ФД доставки", en = "Actual end date")
  public LocalDateTime dateActualEnd;


  /* Грузоотправитель */
  @StormColumn(orderNum = 140, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
  @StormJPA("shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 141, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Страна отгрузки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 142, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Адрес отгрузки", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  @StormJPA("shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 143, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Контакт грузоотправителя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).endBf")
  @StormJPA("shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 144, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "E-mail грузоотправителя", en = "E-mail")
  @StormJPA("shipperContact_email")
  public String shipperEmail;

  @StormColumn(orderNum = 145, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Телефон грузоотправителя", en = "Phone")
  @StormJPA("shipperContact_phone")
  public String shipperPhone;


  /* Грузополучатель */
  @StormColumn(orderNum = 150, useOnEdit = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormJPA("receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 151, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Страна доставки", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 152, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 153, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Контакт грузополучателя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).endBf")
  @StormJPA("receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 154, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "E-mail грузополучателя", en = "E-mail")
  @StormJPA("receiverContact_email")
  public String receiverEmail;

  @StormColumn(orderNum = 155, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormLang(ru = "Телефон грузополучателя", en = "Phone")
  @StormJPA("receiverContact_phone")
  public String receiverPhone;


  /* Исполнитель */
  @StormColumn(orderNum = 160)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(orderNum = 161, useOnEdit = false, showOnTable = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Подразделение", en = "Department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("foreman_mlmNode_id")
  public Long foreman_mlmNode_id;

  @StormColumn(orderNum = 162, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "E-mail", en = "E-mail")
  public String foremanEmail;

  @StormColumn(orderNum = 163, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Телефон", en = "Phone")
  public String foremanPhone;

  @StormColumn(orderNum = 164, refreshFormOnChange = true)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Подписант", en = "Signatory")
  public String foremanSignatory;

  @StormColumn(orderNum = 165)
  @StormFieldGroup(fieldGroupName = EXECUTOR)
  @StormLang(ru = "Доверенность", en = "Mandate")
  public String foremanMandate;


  @StormColumn(orderNum = 190, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Фактурная стоимость", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 195, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 196)
  @StormLang(ru = "Документы получены", en = "Documents received")
  @StormJPA("documentsReceived")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 197)
  @StormLang(ru = "Закрыто", en = "Is closed")
  public Boolean isClosed = false;

  @StormColumn(orderNum = 230, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  public BigDecimal paidWeight;


  /* Особые требования */
  @StormColumn(orderNum = 700, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean fragile;

  @StormColumn(orderNum = 710, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = DangerClasses.class, isMultiple = true)
  public String hazard_class_ids;

  @StormColumn(orderNum = 740, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 750, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 760, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 770, useOnEdit = false, isPersisted = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public String note;


  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = {
        @StormEntityRef(
          lazyLinkTo = TransportationDocumentLine.class,
          backFilterJS = "bf().eqUnq('!document_id', O.id).endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = LINES)
  @StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
  public String lines;

  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = TransportationDocumentService.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = SERVICES)
  @StormLang(ru = "Детализация", en = "Services")
  public String services;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(contextGetter = "packagesContext"),
      links = @StormEntityRef(
        lazyLinkTo = TransportationDocumentPackage.class,
        backFilterJS = "bf().in('!logisticsorder_id', O.logisticsOrders_ids).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;


  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, isMultiple = true)
  public String logisticsOrders_ids;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long mainContractId;


//  public String getColoredStatusDate() {
//    return this.dateStart != null && this.dateCalcStart != null &&
//      this.dateCalcStart.isAfter(this.dateStart) ? ColorClass.base_red.getCode() : "";
//  }
//
//  public String getColoredStatus() {
//    return getColoredStatus(this.status_id);
//  }
//
//  public String getColoredStatusPrev() {
//    return getColoredStatus(this.prevStatus_id);
//  }
//
//  public static String getColoredStatus(Long statusId) {
//    if (statusId == null) {
//      return "";
//    }
//    Status status = StormEntity.findByIDRO(Status.class, statusId);
//    if (status == null) {
//      return "";
//    }
//    switch (status.str_code) {
//      case DELIVERED:
//        return ColorClass.base_green.getCode();
//      case WAITING:
//      case STORING:
//        return ColorClass.base_yellow.getCode();
//      case UNREADY:
//      case HALTED:
//        return ColorClass.base_red.getCode();
//      default:
//        return "";
//    }
//  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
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
          case "contractorNotification":
            if (TRUE.equals(this.contractorNotification) && isSiteContractor()) {
              col.use_on_edit = false;
            }
            break;
          case "contractorMandate":
            col.use_on_edit = (col.use_on_edit && this.contractorSignatory != null);
            break;
          case "foremanMandate":
            col.use_on_edit = (col.use_on_edit && this.foremanSignatory != null);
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
      case "contractorSignatory":
        this.contractorMandate = null;
        break;
      case "foremanSignatory":
        this.foremanMandate = null;
        break;
    }
    cols.forEach(col -> {
      switch (col.field_name) {
        case "contractorMandate":
          col.use_on_edit = (col.use_on_edit && this.contractorSignatory != null);
          break;
        case "foremanMandate":
          col.use_on_edit = (col.use_on_edit && this.foremanSignatory != null);
          break;
      }
    });
    return cols;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }
    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<TransportationLogViewEntity>> leverageMap = em
      .createQuery("select e from TransportationLogViewEntity e where e.document.id in (:ids)", TransportationLogViewEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(l -> l.getDocument().getId()));

    List<Long> foremanIds = models.stream()
      .map(m -> ((TransportationDocument) m).foreman_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    foremanIds.add(EMPTY_ID);
    Map<Long, UserEntity> foremanUserMap = em // Для сотрудника берем первого попавшегося пользователя, связанного с ним
      .createQuery("select e from UserEntity e " +
        "join fetch e.employee empl " +
        "where empl.id in (:ids)", UserEntity.class)
      .setParameter("ids", foremanIds)
      .getResultStream()
      .collect(Collectors.toMap(u -> u.getEmployee().getId(), Function.identity(), (f, s) -> f));

    Map<Long, Long> contractMap = models.stream()
      .map(m -> ((TransportationDocument) m).contract_id).filter(Objects::nonNull).distinct()
      .map(id -> StormEntity.findByIDRO(Contract.class, id)).filter(Objects::nonNull)
      .collect(Collectors.toMap(
        StormEntity::getId,
        c -> {
          Long topContractId = c.top_contract_id.getVal(c).val;
          return topContractId != null ? topContractId : c.id;
        },
        (f, s) -> f));

//    List<Long> customerUserIds = entities.stream()
//      .map(m -> m.getLogisticsorder()).filter(Objects::nonNull)
//      .map(EntityBase::getCreatedById).filter(Objects::nonNull)
//      .distinct().collect(Collectors.toList());
//    Map<Long, EmployeeEntity> customerEmployeeMap = em
//      .createQuery("select e from UserEntity e " +
//        "join fetch e.employee empl " +
//        "where e.id in (:ids)", UserEntity.class)
//      .setParameter("ids", customerUserIds)
//      .getResultStream()
//      .collect(Collectors.toMap(EntityBase::getId, UserEntity::getEmployee, (f, s) -> f.getId() > s.getId() ? f : s));
//    Map<Long, Long> logisticsorderMap = entities.stream()
//      .filter(e -> e.getLogisticsorder() != null && e.getLogisticsorder().getCreatedById() != null)
//      .collect(Collectors.toMap(e -> e.getLogisticsorder().getId(), e -> e.getLogisticsorder().getCreatedById(), (f, s) -> f));
//
//    List<Long> logisticsOrderIds = entities.stream()
//      .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
//      .map(EntityBase::getId).distinct().collect(Collectors.toList());
//    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = em
//      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
//        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
//      .setParameter("ids", logisticsOrderIds)
//      .getResultStream()
//      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    for (StormEntity model : models) {
      TransportationDocument m = (TransportationDocument) model;
      if (leverageMap.containsKey(m.id)) {
        List<TransportationLogViewEntity> leverages = leverageMap.get(m.id);
        TransportationLogViewEntity earliestLeverage = leverages.stream()
                .sorted(Comparator.comparing(TransportationLogViewEntity::getDateStart))
                .findAny().orElse(null);
        if (earliestLeverage != null) {
          m.dateStart = earliestLeverage.getDateStart();
          m.dateCalcStart = earliestLeverage.getDateCalcStart();
          m.dateDue = earliestLeverage.getDateDue();
          m.dateCalcEnd = earliestLeverage.getDateCalcEnd();
        }
        List<LogisticsOrderEntity> logisticsOrders = leverages.stream()
                .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull).collect(Collectors.toList());
        m.fragile = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getFragile()));
        m.prone_to_broke = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getProneToBroke()));
        m.do_not_tilt = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getDoNotTilt()));
        m.hazard_class_ids = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getHazardClass).filter(Objects::nonNull)
                .map(hc -> hc.getId().toString()).distinct().collect(Collectors.joining(STR_COMMA));
        m.number_stacking_tiers = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getNumberStackingTiers).filter(Objects::nonNull)
                .min(Integer::compareTo).orElse(null);
        m.temperature_max = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getTemperatureMax).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(null);
        m.temperature_min = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getTemperatureMin).filter(Objects::nonNull)
                .max(BigDecimal::compareTo).orElse(null);
        m.note = logisticsOrders.stream()
                .map(lo -> lo.getNote()).filter(n -> StringUtils.isNotBlank(n))
                .collect(Collectors.joining(System.lineSeparator()));
      }
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }
//      if (m.logisticsorder_id != null && logisticsorderMap.containsKey(m.logisticsorder_id)) {
//        Long customerUserId = logisticsorderMap.get(m.logisticsorder_id);
//        if (customerEmployeeMap.containsKey(customerUserId)) {
//          EmployeeEntity empl = customerEmployeeMap.get(customerUserId);
//          m.customerContact_id = empl.getId();
//        }
//      }
//      if (invoiceMap.containsKey(m.logisticsorder_id)) {
//        List<Long> currs = invoiceMap.get(m.logisticsorder_id).stream()
//          .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
//          .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
//        if (currs.size() == 1) {
//          m.currency_id = currs.get(0);
//          m.amount = invoiceMap.get(m.logisticsorder_id).stream()
//            .map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
//        } else {
//          SystemParams systemParams = SystemParams.obtainRO();
//          User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
//          m.currency_id = systemParams.currency_id;
//          m.amount = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
//              new Search().eqUnquoted("logisticsorder_id", m.logisticsorder_id)).stream()
//            .map(i -> i.amount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
//        }
//      }
    }
  }

  private List<TransportationLogViewEntity> findLeverages() {
    return getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery(
            "select e from TransportationLogViewEntity e where e.document.id =:id", TransportationLogViewEntity.class)
            .setParameter("id", this.id)
            .getResultList(), null);
  }

  private TransportationLogViewEntity findEarliestLeverage(List<TransportationLogViewEntity> leverages) {
    return leverages.stream()
            .sorted(Comparator.comparing(TransportationLogViewEntity::getDateStart))
            .findAny().orElse(null);
  }

  public List<LogisticsOrderEntity> findLogisticsOrders() {
    return findLeverages().stream()
            .map(TransportationLogViewEntity::getLogisticsorder)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
  }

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

    List<LogisticsOrderInvoiceEntity> invoices = getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery(
            "select e from LogisticsOrderInvoiceEntity e " + "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
            .setParameter("ids", logisticsOrderIds)
            .getResultList(), null);
    StringBuilder invoicesNames = new StringBuilder();
    for (LogisticsOrderInvoiceEntity invoice : invoices) {
      String documentsName = invoice.getDocumentType().getName() + " № " + invoice.getNumber();
      invoicesNames.append(documentsName).append(STR_COMMA_SPACE);
    }
    String result = invoicesNames.toString();
    if (result.contains(STR_COMMA)) {
      result = result.substring(0, invoicesNames.lastIndexOf(STR_COMMA));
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
            .collect(Collectors.joining(System.lineSeparator()));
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

  /** Получить строкой наименования грузов всех заявок документа через переданный разделитель
   *
   * @param delimiter  - разделитель
   * 	 */

  public String findShipmentNames(String delimiter) {
    List<TransportationLogViewEntity> lines = findLeverages();
    return lines.stream()
            .map(TransportationLogViewEntity::getLogisticsorder)
            .filter(Objects::nonNull)
            .map(LogisticsOrderEntity::getShipmentName)
            .filter(Objects::nonNull)
            .collect(Collectors.joining(delimiter));
  }

  /** Получить строкой номера всех заявок документа через переданный разделитель
   *
   * @param delimiter  - разделитель
   * 	 */

  public String findLogisticOrdersCodes(String delimiter) {
    List<TransportationLogViewEntity> lines = findLeverages();
    return lines.stream()
            .map(TransportationLogViewEntity::getLogisticsorder)
            .filter(Objects::nonNull)
            .map(LogisticsOrderEntity::getCode)
            .filter(Objects::nonNull)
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

  public BigDecimal findAmountByInsurance(Boolean isForInsurance) {
    List<TransportationDocumentLine> lines = TransportationDocumentLine.asList(TransportationDocumentLine.class, null, "",
            new Search().eqUnquoted("document_id", this.id));
    BigDecimal amount = BigDecimal.ZERO;
    CurrencyEntity finalCurrency = findFinalCurrency();
    SystemParams systemParams = SystemParams.obtainRO();
    Boolean isNotBaseCurrency = !systemParams.currency_id.equals(finalCurrency.getId());
    for (TransportationDocumentLine line : lines) {
      LogisticsOrderEntity lo = getDataSource().executeInCommonTransaction( (entityManager, locale) -> entityManager.find(LogisticsOrderEntity.class, line.logisticsorder_id), null);
      if (isForInsurance) {
        if (lo != null && lo.getInsurance() != null) {
          amount = amount.add(findAmountByCurrency(line, isNotBaseCurrency));
        }
      } else {
        if (lo != null && lo.getInsurance() == null) {
          amount = amount.add(findAmountByCurrency(line, isNotBaseCurrency));
        }
      }
    }
    return amount;
  }

  public BigDecimal findTotalAmount() {
    return findAmountByInsurance(true).add(findAmountByInsurance(false));
  }

  private BigDecimal findAmountByCurrency(TransportationDocumentLine line, Boolean isNotBaseCurrency) {
    SystemParams systemParams = SystemParams.obtainRO();
    Long currency_id = line.currency_id;
    if (currency_id == null || currency_id.equals(systemParams.currency_id)){
      return line.amount != null ? line.amount : BigDecimal.ZERO;
    } else {
      BigDecimal amountNotBaseCurrancy = line.amount != null ? line.amount : BigDecimal.ZERO;
      if (isNotBaseCurrency) {
        return amountNotBaseCurrancy;
      }
      ExchangeRatesService exchRatesService = Storm.getBean(ExchangeRatesService.class);
      LocalDateTime dateCalcEnd = findDateCalcEnd();
      ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currency_id, dateCalcEnd);
      if (exchangeRate != null) {
        BigDecimal ratio = exchangeRate.getRatio() != null ? BigDecimal.valueOf(exchangeRate.getRatio()) : BigDecimal.ONE;
        BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
        int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null ? exchangeRate.getCurrencybase().getPlacesStore() : 2;
        return exchangeRateValue != null ? amountNotBaseCurrancy.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP) : null;
      }
      else {
        throw new ApplicationException("На дату отгрузки отсутствует обменный курс валюты");
      }
    }
  }

  public String findShipmentInformation(String delimiter) {
    List<LogisticsOrderEntity> logisticsOrders = findLogisticsOrders();
    String isFragile = isFragile(logisticsOrders) != null ? (isFragile(logisticsOrders) ? "Хрупкий - Да": "Хрупкий - Нет") : null;
    String isProneToBroke = isProneToBroke(logisticsOrders) != null ? (isProneToBroke(logisticsOrders) ? "Подвержен бою - Да": "Подвержен бою - Нет") : null;
    String isDoNotTilt = isDoNotTilt(logisticsOrders) != null ? (isDoNotTilt(logisticsOrders) ? "Не кантовать - Да": "Запрещено кантовать - Нет") : null;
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
            foreman.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getFirstName().charAt(0) + Storm.STR_DOT,
            foreman.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + foreman.getMiddleName().charAt(0) + Storm.STR_DOT) : null;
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


  private String findContactShortFullName(ContractorContactEntity contact) {
    return String.format("%s%s%s",
            contact.getLastName() != null ? contact.getLastName() : StormEntity.STR_EMPTY,
            contact.getFirstName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getFirstName().charAt(0) + Storm.STR_DOT,
            contact.getMiddleName() == null ? StormEntity.STR_EMPTY : StormEntity.STR_SPACE + contact.getMiddleName().charAt(0) + Storm.STR_DOT);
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

  public String findForemanNameAndTaxpayerNumber() {
    EmployeeEntity foreman = this.foreman_id != null ? getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.find(EmployeeEntity.class, this.foreman_id), null) : null;

    ContractorEntity contractor = foreman != null
            && foreman.getMlmNode() != null
            && foreman.getMlmNode().getSite() != null ? foreman.getMlmNode().getSite().getContractor() : null;
    return findNameAndTaxpayerNumberByContractor(contractor);
  }

  private String findNameAndTaxpayerNumberByContractor(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = contractor != null ? String.format("\"%s\"", contractor.getName()) : null;
    String taxpayerNumber = contractor != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    if (name != null) {
      builder.append(name).append(", ");
    }
    if (taxpayerNumber != null) {
      builder.append(taxpayerNumber);
    }
    return builder.toString();
  }

  public String findContainerPlaceTypeQtyPackages() {
    List<TransportationLogViewEntity> lines = findLeverages();
    Map<String, Integer> containerPlaceTypeQtyPackages = new HashMap<>();
    for (TransportationLogViewEntity line : lines) {
      Integer qtyPackages = line.getQtyPackages() != null ? line.getQtyPackages() : 0;
      LogisticsOrderEntity lo = line.getLogisticsorder();
      List<LogisticsOrderPackagesEntity> packages = getDataSource().executeInCommonTransaction((entityManager, locale) ->
              entityManager.createQuery("select p from LogisticsOrderPackagesEntity p " +
                      "where p.logisticsOrder.id =:loId", LogisticsOrderPackagesEntity.class)
              .setParameter("loId", lo.getId())
              .getResultList(), null);

      for (LogisticsOrderPackagesEntity pack : packages) {
        Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
        Container container = Container.findByID(Container.class, containerId);

        if (container != null) {
          if (containerPlaceTypeQtyPackages.containsKey(container.сontainerPlaceType)) {
            containerPlaceTypeQtyPackages.put(container.сontainerPlaceType, containerPlaceTypeQtyPackages.get(container.сontainerPlaceType) + qtyPackages);
          } else {
            containerPlaceTypeQtyPackages.put(container.сontainerPlaceType, qtyPackages);
          }
        }
      }
    }
    return containerPlaceTypeQtyPackages.entrySet().stream()
            .map(pair -> pair.getKey() + " - " + pair.getValue())
            .collect(Collectors.joining(", "));
  }


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = colSearch == null ? new Search() : colSearch;
    List<Long> serviceTypes = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
        .createQuery("select e.id from ServiceTypeEntity e " +
          "where e.code in (:codes)", Long.class)
        .setParameter("codes", Arrays.asList(ServiceTypeEntity.Codes.RF_TRANSPORTATION, ServiceTypeEntity.Codes.INTERNATIONAL_TRANSPORTATION))
        .getResultList()
      , null);
    colSearch
      .eqUnquoted("showInTransportationLog", true)
      .gt("bomLevel", "1")
      .in("serviceType_id", serviceTypes);
    SearchElement seDocClosedMode = colSearch.deleteSearchElement("!doc_closed_mode");
    if (seDocClosedMode != null) {
      String docClosedMode = seDocClosedMode.readFilterValFS(TransportationLogConf.class);
      if (TransportationLogConf.DOC_CLOSED_MODE.CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", true);
      } else if (TransportationLogConf.DOC_CLOSED_MODE.NOT_CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", false);
      }
    }
    return colSearch;
  }


	@Override
	public void validateBeforeSave(TransportationDocumentEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (this.str_code == null) {
      this.str_code = LastFieldKey.createLastFieldKey(usr, TransportationDocument.class, "str_code", "", STR_EMPTY);
    }
    if (!TRUE.equals(this.contractorNotification)) {
      this.contractorNotification = isSiteContractor();
    }
    Status status = StormEntity.findByIDRO(Status.class, this.status_id);
    if (status != null && status.is_completed) {
      if (this.dateActualEnd == null) {
        this.dateActualEnd = LocalDateTime.now();
      }
      if (!TRUE.equals(this.isClosed)) {
        this.isClosed = isSiteContractor();

      }
    }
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
  public StormResult checkSave(UserBase usr, boolean isSilent) {
    if (!this.isJustCreated) {
      TransportationDocument dbDoc = StormEntity.findByIDInNewTransRO(TransportationDocument.class, this.id);
      if (!Objects.equals(this.transportationType_id, dbDoc.transportationType_id)) {
        List<JobLeverage> leverages = StormEntity.asList(JobLeverage.class, usr, "",
          new Search().eqUnquoted("document_id", this.id));
        for (JobLeverage jl : leverages) {
          jl.transportationType_id = this.transportationType_id;
          StormResult res = jl.save(usr, isSilent, false, null);
          if (!res.wasSuccessful()) {
            return res;
          }
        }
      }
    }
    return super.checkSave(usr, isSilent);
  }

  public List<TransportationDocumentLine> lstTransportationDocumentLine() {
    return StormEntity.asList(TransportationDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstTransportationDocumentLine()
      .stream()
      .map(line -> line);
    return res; //TODO Stream.conmcat(res, <прочие подколлекции>)
  }

  @Override
  public boolean getParentContext() {
    return false;
  }
}
