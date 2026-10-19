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
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLineLogisticEntity;
import ru.rightstep.logistic.models.scmo_jm.MessageToTrDocCustomerModal;
import ru.rightstep.logistic.models.scmo_jm.TransportationLogConf;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.TransportationTypeEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherLineEntity;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_jm.TransportationLogConf.OWN_TRANSPORT.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

/** Документы исполнения транспортировки */
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPPER_RECEIVER, ru = "Грузоотправитель&Грузополучатель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = TRANSPORTATION, ru = "Транспортировка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Особые условия", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = ANALYTICS, ru = "Коды аналитического учета", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = FINANCIAL_ANALYSTS, ru = "Финансовые аналитики", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Документы исполнения", en = "Transportation documents")
@StormEntityConfig(disableCreate = true, disableCopy = true,
  defaultOrder = @StormDefaultOrder(column = "str_code", isDesc = true))
@StormSmartPack(shortPackRef = true)
public class TransportationDocument extends LeverageDocument {

  public static final String CONTEXT_MODE = "mode";
  public static final String DISABLE_EDIT = "DisableEdit";

  public static final String SHIPPER_RECEIVER = "Shipper&Receiver";
  public static final String DATES = "Dates";
  public static final String EXECUTOR = "Executor";
  public static final String TRANSPORTATION = "Transportation";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";
  public static final String SHIPMENT_INFORMATION = "Special requirements";
  public static final String ANALYTICS = "Analytics";
  public static final String FINANCIAL_ANALYSTS = "Financial analysts";

  public static final String CONSOLIDATE_DOCUMENTS_ACTION = "consolidateDocuments";
  public static final String COMBINE_INTO_BUNDLE_ACTION = "combineIntoBundle";
  public static final String REMOVE_FROM_BUNDLE_ACTION = "removeFromBundle";
  public static final String CHANGE_STEP_ACTION = "changeStep";
  public static final String MESSAGE_TO_CUSTOMER_ACTION = "messageToCustomer";
  public static final String BUNDLE_MESSAGE_ACTION = "bundleMessageToCustomer";
  public static final String ALLOCATE_SERVICES_AMOUNT_ACTION = "allocateServicesAmount";

  public static final String ERR_EMPTY_DOCUMENT_SERVICES = "The price cannot be confirmed because the Document does not specify the services.";


  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION), "Консолидировать", "Consolidate documents");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), COMBINE_INTO_BUNDLE_ACTION), "Объединить в Пакет", "Combine documents into a Bundle");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), REMOVE_FROM_BUNDLE_ACTION), "Выделить из Пакета", "Combine documents into a Bundle");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CHANGE_STEP_ACTION), "Сменить шаг", "Change Step");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), MESSAGE_TO_CUSTOMER_ACTION), "Уведомление заказчика", "Customer notification");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), BUNDLE_MESSAGE_ACTION), "Выборочные комментарии", "Selected comments");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION), "Расчет стоимости услуг по тарным местам", "Allocate services amount by package");
    LangRU.put(ERR_EMPTY_DOCUMENT_SERVICES, "Ставка не может быть согласована, так как в Документе Исполнения не указаны услуги.");
  }

  @Override
  protected boolean useInLeverageDocumentStreamChildren() {
    return true;
  }

  @StormColumn(orderNum = 171, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма услуг с НДС", en = "Total amount of services")
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  public BigDecimal services_total_amount;

  @StormColumn(orderNum = 172, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Валюта услуг", en = "Currency of services")
  @StormEntityRef(lazyLinkTo = Currency.class)
  @StormFieldGroup(fieldGroupName = TRANSPORTATION)
  public Long services_currency_id;

  @StormColumn(orderNum = 381)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "shippingArea_id", fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"shippingArea_id", "shipperAddress_area_id"}))
  public StormInhV<Long, TransportationDocument> shippingArea_id = StormInhV.useInhV(Long.class, TransportationDocument.class, "shippingArea_id", SHIPPING_AREA_ID);
  private static final Function<TransportationDocument, StormInhVCtnr<Long>> SHIPPING_AREA_ID
    = (o) -> StormInhV.byLink(o.shipperAddress_id, ContractorAddress.class, sf -> sf.area_id);

  @StormColumn(orderNum = 382)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "deliveryArea_id", fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"deliveryArea_id", "receiverAddress_area_id"}))
  public StormInhV<Long, TransportationDocument> deliveryArea_id = StormInhV.useInhV(Long.class, TransportationDocument.class, "deliveryArea_id", DELIVERY_AREA_ID);
  private static final Function<TransportationDocument, StormInhVCtnr<Long>> DELIVERY_AREA_ID
    = (o) -> StormInhV.byLink(o.receiverAddress_id, ContractorAddress.class, sf -> sf.area_id);

  @StormColumn(orderNum = 383)
  @StormLang(ru = "Зона вылета", en = "Departure area")
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormEntityRef(lazyLinkTo = Area.class)
  public Long departureArea_id;

  @StormColumn(orderNum = 384)
  @StormLang(ru = "Зона прилета", en = "Arrival area")
  @StormFieldGroup(fieldGroupName = SHIPPER_RECEIVER)
  @StormEntityRef(lazyLinkTo = Area.class)
  public Long arrivalArea_id;

  @StormColumn(orderNum = 450, useOnEdit = false)
  @StormLang(ru = "Стоимость", en = "Amount")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormJPA("view_invoicesTotalAmount")
  public BigDecimal amount;

  @StormColumn(orderNum = 455, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  @StormJPA("view_servicesTotalAmount")
  public BigDecimal servicesTotalAmount;

  @StormColumn(orderNum = 460, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount of services in basic currency with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!document_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  @StormJPA("view_servicesTotalAmountBasicCurrency")
  public BigDecimal servicesTotalAmountBasicCurrency;

  @StormColumn(orderNum = 470, useOnEdit = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = Currency.class)
  @StormJPA("view_invoicesCurrency_id")
  public Long currency_id;

  /* Особые требования */
  @StormColumn(orderNum = 770)
  @StormLang(ru = "Ставка согласована", en = "Price confirmed")
  public Boolean priceconfirmed = false;

  @StormColumn(orderNum = 780, useOnEdit = false, isPersisted = false, showOnTable = false, widgetType = textArea)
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
  @StormLang(ru = "Консолидация в ДИ", en = "Transportation document lines")
  public String lines;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentPackage.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;


  /** Служебные поля */
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("status_isApproved")
  public Boolean isApproved;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("status_isObsolete")
  public Boolean isObsolete;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Boolean transportationType_selfdelivery;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String transportationType_serviceAllocation;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public LocalDateTime now = LocalDateTime.now();

  /** Обновить данные в связанном Пакете */
  public boolean updateBundle = true;


  public String getColoredStatusLogisticsorderType() {
    return getDataSource().executeInCommonTransaction((em, l) -> {
      LogisticsOrderTypeEntity loType = null;
      if (this.logisticsordertype_id != null) {
        loType = em.find(LogisticsOrderTypeEntity.class, this.logisticsordertype_id);
      }
      return loType != null && LogisticsOrderTypeEntity.Codes.EMERGENCY.equals(loType.getCode()) ? ColorClass.base_red.getCode() : "";
    }, null);
  }

  @Override
  public String getContractorBackFilterJS() {
    if (TRUE.equals(this.transportationType_selfdelivery)) {
      return super.getContractorBackFilterJS();
    } else {
      return "bf().eqUnq('!active', true).eqUnq('!is_logistic', true).endBf";
    }
  }

  @Override
  public String getTransportfleetBackFilterJS() {
    String ret;
    String bf = "bf().eqUnq('!contractor_id', %s).endBf";
    if (this.ownTransport != null && this.ownTransport) {
      // если атрибут ДИ Собственный транспорт = ДА, то № а/м выбирать по Контрагенту = Контрагент Площадки Подразделения отв. исполнителя.
      ret = "O.foreman_mlmNode_site_contractor_id";
    } else {
      // если атрибут ДИ Собственный транспорт = НЕТ, то № а/м выбирать по Контрагенту = ТЭК (исполнитель).
      ret = "O.contractor_id";
    }
    ret = String.format(bf,ret);
    return ret;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "status_id":
      case "prevStatus_id":
      case "contractorNotification":
      case "documentsReceived":
      case "isClosed":
      case "note":
      case "logisticsorder_numbers":
      case "logisticsorder_datereceive":
      case "logisticsorder_shipmentabroad":
      case "logisticsorder_routerevisions":
      case "logisticsorder_shipments":
      case "logisticsorder_packages_volume":
      case "logisticsorder_packages_paid_weight":
      case "logisticsorder_packages_total_gross_weight":
      case "waybill":
      case "dateWaybill":
      case "services_total_amount":
      case "services_currency_id":
      case "documentReceipt":
      case "dateDocumentReceipt":
      case "servicesTotalAmount":
      case "servicesTotalAmountBasicCurrency":
      case "contractorNotificationDate":
      case "currency_id":
      case "amount":
        break;
      case "transportationType_id":
        mef.refreshFormOnChange = true;
        break;
      case "str_code":
      	mef.TBDprefix = "'Т_'";
      	mef.TBDsubkey = "'" + DOCUMENT_TYPE.TR.name() + "'";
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
      case "logisticsordertype_id":
        mef.wdg_pars = new StormWidgetParamsMeta()
          .assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig()
            .assignColorClassCodeGetter("coloredStatusLogisticsorderType"))
          .toJson();
        break;
      case "contractor_id":
      case "contract_id":
      case "mainContract_id":
      case "contractorContact_id":
      case "contractorEmails_ids":
      case "contractorPhones_ids":
      case "contractorsignatory_id":
      case "contractormandate_id":
      case "ownTransport":
//      case "driverFullName":
      case "driverContact_id":
      case "driverPassportSeries":
      case "driverPassportNumber":
      case "driverPassportData":
      case "driverPhones_ids":
      case "vehicleMake":
      case "transportfleet_id":
//      case "vehicleNo":
        mef.group_name = TRANSPORTATION;
        break;
      case "dateStart":
      case "dateCalcStart":
      case "dateDue":
      case "dateCalcEnd":
      case "executionTime":
        mef.group_name = DATES;
        break;
      case "dateActualStart":
        mef.group_name = DATES;
        mef.wdg_pars = new StormWidgetParamsMeta()
          .assignDateDisplayMode(StormWidgetParams.DateDisplayMode.DATETIME)
          .assignInitDate(StormWidgetParams.CastToOption.startOf)
          .toJson();
        break;
      case "dateActualEnd":
        mef.group_name = DATES;
        mef.wdg_pars = new StormWidgetParamsMeta()
          .assignDateDisplayMode(StormWidgetParams.DateDisplayMode.DATETIME)
          .assignInitDate(StormWidgetParams.CastToOption.startOf)
          .toJson();
        mef.screen_validator_js = "function (x,o,oo) { return " +
          "!isNaN(Date.parse(x.dateActualEnd)) && (Date.parse(x.dateActualEnd) > Date.parse(x.now) || !isNaN(Date.parse(x.dateActualStart)) && Date.parse(x.dateActualEnd) < Date.parse(x.dateActualStart))" +
          " ? \"@{The actual end date cannot be earlier than the actual start date and later than the current date_@@_Фактическая дата завершения не может быть ранее фактической даты начала и позднее текущей даты}@\" : true;}";
        break;
      case "shipper_id":
      case "shipperCountry_id":
      case "shipperAddress_id":
      case "shipperContact_id":
      case "shipperEmails_ids":
      case "shipperPhones_ids":
      case "receiver_id":
      case "receiverCountry_id":
      case "receiverAddress_id":
      case "receiverContact_id":
      case "receiverEmails_ids":
      case "receiverPhones_ids":
        mef.group_name = SHIPPER_RECEIVER;
        break;
      case "foreman_id":
      case "foreman_mlmNode_id":
      case "foremanEmail":
      case "foremanPhone":
      case "foremansignatory_id":
      case "foremanmandate_id":
      case "contractorOrderNumber":
        mef.group_name = EXECUTOR;
        break;
      case "programClassification_ids":
      case "projectClassification_ids":
      case "colList_ids":
      case "deliveryObjective_ids":
      case "governmentContract_ids":
        mef.group_name = ANALYTICS;
        break;
      case "fundingSource_ids":
        mef.group_name = FINANCIAL_ANALYSTS;
        break;
      case "fragile":
      case "prone_to_broke":
      case "do_not_tilt":
      case "hazard_class_ids":
      case "number_stacking_tiers":
      case "temperature_min":
      case "temperature_max":
      case "number_of_packages":
        mef.group_name = SHIPMENT_INFORMATION;
        break;
      case "shippingStockNode_id":
      case "storingStockNode_id":
        mef.show_on_table = true;
        break;
      case "bundle_id":
        mef.order_num = 200;
        mef.use_on_table = true;
        break;
      case "bundleStatus_id":
        mef.order_num = 210;
        mef.use_on_table = true;
        break;
      case "bundleSequence":
        mef.order_num = 220;
        mef.use_on_table = true;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    IDataSource ds = getDataSource();
    boolean editBundleFields = true;
    boolean editPriceconfirmed = true;
    List<DOCUMENT_TYPE> docTypes = new ArrayList<>();
    boolean disableEditShipperContact = false;
    boolean disableEditReceiverContact = false;
    if (ScmoTools.isNotEmptyId(entId)) {
      docTypes = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select e.documentType from LeverageDocumentEntity e " +
          "where e.parentDocument.id = :id and e.documentType is not null", DOCUMENT_TYPE.class)
        .setParameter("id", this.id)
        .getResultList(), null);
       disableEditShipperContact = this.shipper_id != null && this.shipperAddress_id != null && this.shipperContact_id == null &&
        ds.executeInCommonTransaction((em, l) -> {
          TransportationDocumentEntity doc = em.find(TransportationDocumentEntity.class, entId);
          return doc != null && doc.getLeverages().stream()
            .map(JobComponentLogisticEntity::getShipperContact).filter(Objects::nonNull)
            .collect(Collectors.toSet()).size() > 1;
        }, null);
       disableEditReceiverContact = this.receiver_id != null && this.receiverAddress_id != null && this.receiverContact_id == null &&
        ds.executeInCommonTransaction((em, l) -> {
          TransportationDocumentEntity doc = em.find(TransportationDocumentEntity.class, entId);
          return doc != null && doc.getLeverages().stream()
            .map(JobComponentLogisticEntity::getReceiverContact).filter(Objects::nonNull)
            .collect(Collectors.toSet()).size() > 1;
        }, null);
      if (ScmoTools.isNotEmptyId(this.bundle_id)) {
        editBundleFields = onlyOneDocumentInBundle();
      }
    }
    for (MetaEntityField col : mefs) {
      switch (col.field_name) {
        case "ownTransport":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = !TRUE.equals(this.transportationType_selfdelivery) && col.use_on_edit;
          }
          break;
        case "waybill":
        case "dateWaybill":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.is_screen_required = !TRUE.equals(this.transportationType_selfdelivery) && col.is_screen_required;
          }
          break;
        case "contract_id":
        case "contractorNotification":
        case "contractorOrderNumber":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = editBundleFields && !TRUE.equals(this.ownTransport) && col.use_on_edit;
            col.is_screen_required = !TRUE.equals(this.transportationType_selfdelivery) && col.is_screen_required;
          }
          break;
        case "contractor_id":
        case "contractorContact_id":
        case "contractorEmails_ids":
        case "contractorPhones_ids":
        case "contractorsignatory_id":
        case "contractormandate_id":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = editBundleFields && !TRUE.equals(this.ownTransport) && col.use_on_edit;
          }
          break;
        case "dateActualStart":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = col.use_on_edit && !docTypes.contains(DOCUMENT_TYPE.SH);
          }
          break;
        case "dateActualEnd":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = col.use_on_edit && !docTypes.contains(DOCUMENT_TYPE.ST);
          }
          break;
        case "shipperContact_id":
        case "shipperEmails_ids":
        case "shipperPhones_ids":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = col.use_on_edit && !disableEditShipperContact;
          }
          break;
        case "receiverContact_id":
        case "receiverEmails_ids":
        case "receiverPhones_ids":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = col.use_on_edit && !disableEditReceiverContact;
          }
          break;
        case "foreman_id":
        case "foremansignatory_id":
        case "foremanmandate_id":
        case "priceconfirmed":
          col.use_on_edit = editBundleFields && col.use_on_edit;
          break;
        case "driverContact_id":
        case "driverPhones_ids":
        case "transportfleet_id":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.use_on_edit = (editBundleFields || TRUE.equals(this.ownTransport)) && col.use_on_edit;
          }
          break;
        case "departureArea_id":
        case "arrivalArea_id":
          if (ScmoTools.isNotEmptyId(entId)) {
            col.is_screen_required = TransportationType.SERVICE_ALLOCATION.PAID_WEIGHT.name().equals(this.transportationType_serviceAllocation);
          }
          break;
      }
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    IDataSource ds = getDataSource();
    if (fieldName.equals("transportationType_id")) {
      boolean isPaidWeight = false;
      if (this.transportationType_id != null) {
        isPaidWeight = ds.executeInCommonTransaction((em, l) -> Optional
          .ofNullable(em.find(TransportationTypeEntity.class, this.transportationType_id))
          .filter(tt -> TransportationType.SERVICE_ALLOCATION.PAID_WEIGHT.equals(tt.getServiceAllocation()))
          .isPresent(), null);
      }
      for (MetaEntityField col : cols) {
        switch (col.field_name) {
          case "departureArea_id":
          case "arrivalArea_id":
            col.is_screen_required = isPaidWeight;
            break;
        }
      }
    }
    return cols;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    boolean disableEdit = contextWp != null && DISABLE_EDIT.equals(contextWp.getString(CONTEXT_MODE));
    if (disableEdit) {
      entityConfigMeta.setDisableCreate(true);
      entityConfigMeta.setDisableEdit(true);
      entityConfigMeta.setDisableSave(true);
      entityConfigMeta.setDisableDelete(true);
      entityConfigMeta.setDisableCopy(true);
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    // Услуги
    Map<Long, List<LeverageDocumentService>> servicesMap = entities.stream()
      .map(LeverageDocumentEntity::getLeverageDocumentServices).filter(Objects::nonNull)
      .flatMap(List::parallelStream).distinct()
      .map(s -> getDataSource().entity2Model(s, LeverageDocumentService.class, null, null, em))
      .collect(Collectors.groupingBy(s -> s.document_id));

//    SystemParams systemParams = SystemParams.obtainRO();

    for (StormEntity model : models) {
      TransportationDocument m = (TransportationDocument) model;
      TransportationDocumentEntity entity = em.find(TransportationDocumentEntity.class, model.id);
      if (!entity.getLines().isEmpty()) {
        List<JobComponentLogisticEntity> leverages = entity.getLeverages();
        List<LogisticsOrderEntity> logisticsOrders = leverages.stream()
                .map(JobComponentLogisticEntity::getLogisticsOrder).filter(Objects::nonNull).collect(Collectors.toList());
        m.fragile = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getFragile()));
        m.prone_to_broke = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getProneToBroke()));
        m.do_not_tilt = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getDoNotTilt()));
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
                .map(LogisticsOrderEntity::getNote).filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(System.lineSeparator()));

        // Если у одной из заявок Транспортировка м/н = Да, то ДА, иначе Нет.
        m.logisticsorder_shipmentabroad = leverages
            .parallelStream()
            .map((e) -> e.getLogisticsOrder().getShipmentAbroad())
            .distinct()
            .max(Boolean::compareTo)
            .orElse(false)
            ;
        // Если несколько заявок, то они перечисляются через ";" (уникальные значения)
        m.logisticsorder_routerevisions = leverages
            .parallelStream()
            .map((e) -> e.getLogisticsOrder().getRouterevision())
            .filter(Objects::nonNull)
            .map((rv) -> rv.getStormSingleString())
            .distinct()
            .collect(Collectors.joining(";"))
            ;
      }

//      if (invoiceMap.containsKey(m.id)) {
//        /**
//         * Если у заявок указана разная валюта, то указывается валюта системных параметров.
//         * Иначе указывается общая валюта. Если валюты нет в одной заявке, то эту заявку не учитывать.
//         * Если нет во всех заявках,то пусто.
//         * Если во всех строках Консолидации в ДИ одинакое значение Валюты,
//         * то на вкладке Общая Стоимость груза с НДС = Сумма по всем строкам Консолидации в ДИ (Стоимость груза с НДС)
//         * и указывается Валюта из любой строки.
//         * Если в строках Консолидации в ДИ разное значение Валюты,
//         * то на вкладке Общая Стоимость груза с НДС = Сумма по всем строкам Консолидации в ДИ (Стоимость груза в рублях с НДС)
//         * и указывается Валюта из системных параметров (RUB).
//         */
//        List<LogisticsOrderInvoiceEntity> listInvoice = invoiceMap.get(m.id);
//        List<Long> currs = listInvoice.stream()
//            .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
//            .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
//          if (currs.size() == 1) {
//            m.currency_id = currs.get(0);
//          } else {
//            m.currency_id = systemParams.currency_id;
//          }
//          if (m.currency_id != null) {
//          	BigDecimal sumAmount = BigDecimal.ZERO;
//            for (LogisticsOrderInvoiceEntity enInvoice : listInvoice) {
//              if (enInvoice.getCurrency() == null) {
//                continue;
//              }
//              Long currencyId = enInvoice.getCurrency().getId();
//              BigDecimal sum = enInvoice.getTotalAmount();
//              if (currs.size() > 1 && !currencyId.equals(systemParams.currency_id)) {
//                ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currencyId, enInvoice.getDateDocument());
//                if (exchangeRate != null) {
//                  BigDecimal ratio = exchangeRate.getRatio() == null ? BigDecimal.ONE : BigDecimal.valueOf(exchangeRate.getRatio());
//                  BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
//                  if (exchangeRateValue != null) {
//                    int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
//                        ? exchangeRate.getCurrencybase().getPlacesStore()
//                        : 2;
//                    sum = sum.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP);
//                  }
//                }
//              }
//              sumAmount = sumAmount.add(sum);
//            }
//            m.amount = sumAmount;
//          }
//      }

      if (servicesMap.containsKey(m.id)) {
        m.services_currency_id = servicesMap.get(m.id).stream()
          .map(s -> s.currency_id).filter(Objects::nonNull).findAny().orElse(null);
        m.services_total_amount = servicesMap.get(m.id).stream()
          .map(s -> s.total_amount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
      }
    }
  }

	@Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    if (colSearch == null) {
      colSearch = new Search();
    }
    SearchElement se = colSearch.deleteSearchElement("!doc_closed_mode");
    if (se != null) {
      String docClosedMode = se.readFilterValFS(TransportationLogConf.class);
      if (TransportationLogConf.DOC_CLOSED_MODE.CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", true);
      } else if (TransportationLogConf.DOC_CLOSED_MODE.NOT_CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", false);
      }
    }
    se = colSearch.deleteSearchElement("!own_transport", Eq.class);
    if (se != null && StringUtils.isNotBlank(se.readFilterUnq())) {
      TransportationLogConf.OWN_TRANSPORT own_transport = valueOf(se.readFilterUnq());
      switch (own_transport) {
        case YES:
          colSearch.eqUnquoted("ownTransport", true);
          break;
        case NO:
          colSearch.eqUnquoted("ownTransport", false);
          break;
      }
    }
    se = colSearch.getSearchElement("!status_mode");
    String statusMode = (se == null) ? TransportationLogConf.STATUS_MODE.ALL.name() : se.readFilterValFS(TransportationLogConf.class);
    if (TransportationLogConf.STATUS_MODE.TO_LAUNCH.name().equals(statusMode)) {
      colSearch.eqUnquoted("isObsolete", false);
    }
    return colSearch;
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    if (colSearch != null) {
      SearchElement se = colSearch.getSearchElement("!status_mode");
      if (se != null && StringUtils.isNotBlank(se.readFilterUnq())) {
        TransportationLogConf.STATUS_MODE statusMode = TransportationLogConf.STATUS_MODE.valueOf(se.readFilterUnq());
        if (TransportationLogConf.STATUS_MODE.TO_LAUNCH.equals(statusMode)) {
          FilterExpression fltExp = FilterExpression.free(
            new FieldExpression(
              "not exists (select 1 from LeverageDocumentLineEntity line " +
                "join line.jobComponentLogistic.jobcomponent jc " +
                "join LogisticsOrderEntity lo on lo.id = jc.primarydemand.id " +
                "where line.document.id = {0} and lo.isArchive = true) ", "id"
            ));
          meta.attachFilterAnd(fltExp);
        }
      }
    }
    return meta;
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    this.documentType = DOCUMENT_TYPE.TR.name();
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    StormResult res;

    if (!this.isJustCreated) {
      if (TRUE.equals(this.priceconfirmed) && !TRUE.equals(entity.getPriceconfirmed())) {
        if (entity.getLeverageDocumentServices() == null || entity.getLeverageDocumentServices().isEmpty()) {
          res = StormResult.validationError(StormResult.Action.SAVE, usr, true,
            ERR_EMPTY_DOCUMENT_SERVICES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
          throw new ApplicationException(res);
        }
      }
      if (!TRUE.equals(this.priceconfirmed) && TRUE.equals(entity.getPriceconfirmed()) &&
        CollectionUtils.isNotEmpty(entity.getVoucherLineLogisticSet())) {
        String voucherCodes = entity.getVoucherLineLogisticSet().stream()
          .map(VoucherLineLogisticEntity::getVoucherLine).filter(Objects::nonNull)
          .map(VoucherLineEntity::getVoucher)
          .filter(v -> v != null &&
            v.getStatus() != null && !v.getStatus().getIsStopped() && !v.getStatus().getIsNew())
          .map(VoucherEntity::getCode)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
        if (StringUtils.isNotBlank(voucherCodes)) {
          res = StormResult.validationError(StormResult.Action.SAVE, usr, true,
            Bundle.ERR_VOUCHERS_STATUSES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString(), voucherCodes);
          throw new ApplicationException(res);
        }
      }
    }

    if (updateBundle) {
      Bundle bundle = StormEntity.findByID(Bundle.class, this.bundle_id);
      if (bundle == null) {
        this.bundleSequence = 1;
        bundle = new Bundle();
      }
      bundle.contractor_id = this.contractor_id;
      bundle.contract_id = this.contract_id;
      bundle.contractorOrderNumber = this.contractorOrderNumber;
      bundle.contractorNotification = this.contractorNotification;
      bundle.contractorContact_id = this.contractorContact_id;
      bundle.contractorPhones_ids = this.contractorPhones_ids;
      bundle.contractorEmails_ids = this.contractorEmails_ids;
      bundle.contractorsignatory_id = this.contractorsignatory_id;
      bundle.contractormandate_id = this.contractormandate_id;
      bundle.driverContact_id = this.driverContact_id;
      bundle.driverPhones_ids = this.driverPhones_ids;
      bundle.transportfleet_id = this.transportfleet_id;
      bundle.foreman_id = this.foreman_id;
      bundle.foremansignatory_id = this.foremansignatory_id;
      bundle.foremanmandate_id = this.foremanmandate_id;
      bundle.documentReceipt = this.documentReceipt;
      bundle.dateDocumentReceipt = this.dateDocumentReceipt;
      bundle.updateDocuments = false;
      bundle.contractorNotificationDate = TRUE.equals(this.ownTransport) ? bundle.contractorNotificationDate : this.contractorNotificationDate;
      bundle.priceconfirmed = this.priceconfirmed;
      res = bundle.save(usr, false, true, context);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      this.bundle_id = bundle.id;
    }
    if (this.bundle_id != null && this.bundleSequence == null) {
      BundleEntity bundle = em.find(BundleEntity.class, this.bundle_id);
      if (bundle != null) {
        this.bundleSequence = 1 + bundle.getDocuments().stream()
          .map(LeverageDocumentEntity::getBundleSequence).filter(Objects::nonNull).max(Integer::compareTo).orElse(0);
      }
    }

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
      this.contractorNotificationDate = null;
    }
    if (!this.isJustCreated) {
      Long oldContractId = entity.getContract() != null ? entity.getContract().getId() : null;
      Long oldContractorId = entity.getContractor() != null ? entity.getContractor().getId() : null;
      if (TRUE.equals(this.ownTransport) ||
        !Objects.equals(oldContractId, this.contract_id) || !Objects.equals(oldContractorId, this.contractor_id)) {
        List<LeverageDocumentService> docServices = this.lstLeverageDocumentService();
        for (LeverageDocumentService service : docServices) {
          res = service.delete(usr, false, false, context);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }
    }
    if (TRUE.equals(this.transportationType_selfdelivery)) {
      this.ownTransport = false;
    }
  }

  @Override
  public void afterSave(LeverageDocumentEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);
    List<TransportationDocumentLine> doclines = lstTransportationDocumentLine();
    List<TransportationDocumentLine> sortedLines = doclines.stream()
            .sorted(Comparator
                    .comparing(m -> ((TransportationDocumentLine) m).logisticsorder_id, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(m -> ((TransportationDocumentLine) m).id, Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.toList());
    int num = 0;
    for (TransportationDocumentLine line : sortedLines) {
      num++;
      boolean lineChanged = !Objects.equals(line.number, num)
        || !Objects.equals(line.contractor_id, this.contractor_id)
        || !Objects.equals(line.contract_id, this.contract_id)
        || !Objects.equals(line.contractorContact_id, this.contractorContact_id);
      if (lineChanged) {
        line.contractor_id = this.contractor_id;
        line.contract_id = this.contract_id;
        line.contractorContact_id = this.contractorContact_id;
        line.number = num;
        StormResult res = line.save(usr, false, true, context); //disableSec=TRUE, т.к. может выполняться из действий WF с ограниченными правами
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }
    if (!this.isJustCreated) {
      if (TRUE.equals(this.priceconfirmed)) {
        Boolean dbPriceconfirmed = StormEntity.byIDInNewTransRO(Bundle.class, this.id)
          .map(bundle -> bundle.priceconfirmed).orElse(false);
        if (!dbPriceconfirmed) {
          getServiceLeverageDocument().allocateServicesAmountByPackage(null, this.id, usr);
        }
      }
      if (entity.getChildDocuments() != null && !entity.getChildDocuments().isEmpty()) {
        TransportationDocument dbDoc = StormEntity.findByIDInNewTransRO(TransportationDocument.class, this.id);
        if (dbDoc != null) {
          Set<Long> driverPhones = new HashSet<>(ScmoTools.StringToIds(this.driverPhones_ids));
          Set<Long> dbDriverPhones = new HashSet<>(ScmoTools.StringToIds(dbDoc.driverPhones_ids));
          if (Objects.equals(this.driverContact_id, dbDoc.driverContact_id) ||
            Objects.equals(this.transportfleet_id, dbDoc.transportfleet_id) ||
            driverPhones.size() != dbDriverPhones.size() || !driverPhones.containsAll(dbDriverPhones)) {
            entity.getChildDocuments().stream()
              .filter(doc -> Arrays.asList(DOCUMENT_TYPE.ST, DOCUMENT_TYPE.SH).contains(doc.getDocumentType()))
              .forEach(doc -> {
                doc.setDriverContact(entity.getDriverContact());
                doc.setTransportfleet(entity.getTransportfleet());
                doc.setDriverPhones(new HashSet<>(entity.getDriverPhones()));
              });
          }
        }
      }
    }
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    BundleService bundleService = getBundleService();
    ServiceLeverageDocument serviceDoc = getServiceLeverageDocument();

    return Lists.newArrayList(
      new StormModalAction(
        CONSOLIDATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION)),
        ConsolidateTransportationDocumentsModal.class
      ),

      new StormModalAction(
        COMBINE_INTO_BUNDLE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), COMBINE_INTO_BUNDLE_ACTION)),
        CombineTransportationDocsIntoBundleModal.class
      ),

      new StormAction<TransportationDocument>(
        REMOVE_FROM_BUNDLE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), REMOVE_FROM_BUNDLE_ACTION))) {
        @Override
        protected void init() {
          super.init();
          this.setNeedConfirm(true);
        }

        @Override
        protected ResponseEntity<?> execute(TransportationDocument model, UserBase usr) {
          try {
            bundleService.removeTransportationDocumentFromBundle(model.id, usr);
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      },

      new StormModalAction(
        CHANGE_STEP_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CHANGE_STEP_ACTION)),
        LeverageDocumentChangeStepModal.class
      ),

      new StormModalAction(
        MESSAGE_TO_CUSTOMER_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), MESSAGE_TO_CUSTOMER_ACTION)),
        MessageToTrDocCustomerModal.class
      ),

      new StormModalAction(
        BUNDLE_MESSAGE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), BUNDLE_MESSAGE_ACTION)),
        BundleMessageModal.class
      ),

      new StormAction<TransportationDocument>(
        ALLOCATE_SERVICES_AMOUNT_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION))) {

        @Override
        protected ResponseEntity<?> execute(TransportationDocument model, UserBase usr) {
          try {
            serviceDoc.allocateServicesAmountByPackageAction(null, model.id, usr);
            return BaseController.ok();
          } catch (Exception ex) {
            log.error(ex.getLocalizedMessage(), ex);
            ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }

//      new StormModalAction(
//        ALLOCATE_SERVICES_AMOUNT_ACTION,
//        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION)),
//        AllocateServicesAmountModal.class) {
//        @Override
//        protected void init() {
//          super.init();
//          this.setNeedSelection(false);
//        }
//      }
    );
  }

  public static List<TransportationDocumentLine> lstTransportationDocumentLine(Long docId) {
    return StormEntity.asList(TransportationDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", docId));
  }

  public List<TransportationDocumentLine> lstTransportationDocumentLine() {
    return lstTransportationDocumentLine(this.id);
  }

  public List<LeverageDocumentPackage> lstLeverageDocumentPackage() {
    return StormEntity.asList(LeverageDocumentPackage.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstTransportationDocumentLine()
      .stream()
      .map(line -> line);
    return Stream.of(res, lstLeverageDocumentPackage().stream(), lstLeverageDocumentService().stream())
      .flatMap(s -> s);
  }

  @Override
  public Class<? extends LeverageDocumentEntity> getJPAEntityClass() {
    return TransportationDocumentEntity.class;
  }

  public static String getStatusAllowed() {
    return StatusAllowed.ENTITY_NAME_TRANSPORTATIONDOCUMENT;
  }

  @JsonIgnore
  private static BundleService getBundleService() {
    return Storm.getBean(BundleService.class);
  }

}
