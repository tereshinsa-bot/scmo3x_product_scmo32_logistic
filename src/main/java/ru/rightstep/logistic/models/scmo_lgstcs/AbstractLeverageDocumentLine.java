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

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.JobStepLog;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.interfaces.IStormStatusModel;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.StockNode;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

/**
 * Абстрактный класс с общими атрибутами для строк документа исполнения
 */
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true)
@StormSmartPack(shortPackRef = true)
public abstract class AbstractLeverageDocumentLine extends StormEntityJPA<LeverageDocumentLineEntity> implements IOverrideMetaEntityRefs, IStormStatusModel {

  public static final String ERR_DELETE_NEED_DOC_OBSOLETE = "You cannot delete the only line from the document with comments. Use obsolete of the document.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_DELETE_NEED_DOC_OBSOLETE, "Удалить единственное плечо из Документа исполнения с комментариями нельзя. Используйте аннулирование ДИ.");
  }

  @StormColumn(orderNum = 10, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "№ плеча", en = "#")
  public BigDecimal leverage_num;

  public BigDecimal getLeverage_num() {
    return BigDecimal.valueOf(this.id);
  }

  @StormColumn(orderNum = 20, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_dateReceive")
  public LocalDateTime dateReceive;

  @StormColumn(orderNum = 30, useOnEdit = false)
  @StormLang(ru = "Заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 40, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_logisticsOrderType_id")
  public Long logisticsOrderType_id;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Документ исполнения", en = "Document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 60, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения", en = "Document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long document_workflowStep_id;

  @StormColumn(orderNum = 70, useOnEdit = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_supplier_id")
  public Long supplier_id;

  @StormColumn(orderNum = 75, useOnEdit = false)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eq('!contractor_id', O.supplier_id).endBf")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_supplierContract_id")
  public Long supplierContract_id;

  @StormColumn(orderNum = 80, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipmentName")
  public String shipmentName;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipmentAbroad")
  public Boolean shipment_abroad;


  /* Транспортировка */
  @StormColumn(orderNum = 100, refreshFormOnChange = true)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!is_logistic', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 110, showOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 120)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eq('!obsoleted', 'false').endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(orderNum = 130, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormJPA("jobComponentLogistic_contractorContact_email")
  public String contractorEmail;

  @StormColumn(orderNum = 140, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormJPA("jobComponentLogistic_contractorContact_phone")
  public String contractorPhone;


  @StormColumn(orderNum = 150,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = StatusAllowed.class)
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_jcLogView_firstJobstep_status_id")
  public Long status_id;

  @StormColumn(orderNum = 160, showOnTable = false, useOnEdit = false)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  @StormJPA("jobComponentLogistic_contractorNotification")
  public Boolean contractorNotification;

  @StormColumn(orderNum = 170)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA("jobComponentLogistic_transportationType_id")
  public Long transportationType_id;


  /* Даты */
  @StormColumn(orderNum = 180, useOnEdit = false)
  @StormLang(ru = "ПД отгрузки", en = "Start date")
  @StormJPA("jobComponentLogistic_jobcomponent_dateStart")
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 190, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateStart")
    ))
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  @StormJPA("jobComponentLogistic_jobcomponent_dateCalcStart")
  public LocalDateTime dateCalcStart;

  @StormColumn(orderNum = 200)
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  @StormJPA("document_dateActualStart")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 210, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormJPA("jobComponentLogistic_jobcomponent_dateDue")
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 220, useOnEdit = false, showOnTable = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateEnd")
    ))
  @StormLang(ru = "РД доставки", en = "Calc end date")
  @StormJPA("jobComponentLogistic_jobcomponent_dateCalcEnd")
  public LocalDateTime dateCalcEnd;

  @StormColumn(orderNum = 230, useOnEdit = false)
  @StormLang(ru = "ФД доставки", en = "Actual end date")
  @StormJPA("document_dateActualEnd")
  public LocalDateTime dateActualEnd;

  @StormColumn(orderNum = 235, useOnEdit = false)
  @StormLang(ru = "Дата начала согласования", en = "Approval start date")
  @StormJPA("jobComponentLogistic_dateApprovalStart")
  public LocalDateTime dateApprovalStart;


  /* Грузоотправитель */
  @StormColumn(orderNum = 240, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormValidator(screenRequired = true)
//          @StormJPA("jobComponentLogistic_itemLogistic_shipper_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 250, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
//          @StormJPA("jobComponentLogistic_itemLogistic_shipperAddress_country_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 260, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
//          @StormJPA("jobComponentLogistic_itemLogistic_shipperAddress_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 270, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!obsoleted', 'false').endBf")
  @StormJPA("jobComponentLogistic_shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 280, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_shipperEmails_ids")
  public String shipperEmails_ids;

  @StormColumn(orderNum = 290, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_shipperPhones_ids")
  public String shipperPhones_ids;


  /* Грузополучатель */
  @StormColumn(orderNum = 300, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
//          @StormJPA("jobComponentLogistic_itemLogistic_receiver_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 310, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
//          @StormJPA("jobComponentLogistic_itemLogistic_receiverAddress_country_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 320, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER)
//          @StormJPA("jobComponentLogistic_itemLogistic_receiverAddress_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 330, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!obsoleted', 'false').endBf")
  @StormJPA("jobComponentLogistic_receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 350, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiverContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_receiverEmails_ids")
  public String receiverEmails_ids;

  @StormColumn(orderNum = 360, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.receiverContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_receiverPhones_ids")
  public String receiverPhones_ids;


  /* Исполнитель */
  @StormColumn(orderNum = 370)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("jobComponentLogistic_foreman_id")
  public Long foreman_id;

  @StormColumn(orderNum = 380, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Подразделение", en = "Department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("jobComponentLogistic_foreman_mlmNode_id")
  public Long foreman_mlmNode_id;

  @StormColumn(orderNum = 390, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  public String foremanEmail;

  @StormColumn(orderNum = 400, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Телефон", en = "Phone")
  public String foremanPhone;


  @StormColumn(orderNum = 410, useOnEdit = false, showOnDetail = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusPrev")
    ))
  @StormLang(ru = "Статус предыдущего плеча", en = "Status of previous leverage")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("jobComponentLogistic_jcLogView_prevStatus_id")
  public Long prevStatus_id;

  @StormColumn(orderNum = 420, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Фактурная стоимость", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 430, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 435, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза в рублях с НДС", en = "Amount in basic currency with tax")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 440, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!document_id', O.document_id).eqUnq('!logisticsorder_id', O.logisticsorder_id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmountBasicCurrency;

  @StormColumn(orderNum = 450)
  @StormLang(ru = "Документы получены", en = "Documents received")
  @StormJPA("jobComponentLogistic_documentsReceived")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 460, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Заказчик", en = "Customer contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_customerContact_id")
  public Long customerContact_id;

  @StormColumn(orderNum = 465, useOnEdit = false)
  @StormLang(ru = "Подразделение заказчика", en = "Customer department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_customerContact_mlmNode_id")
  public Long customer_mlmnode_id;

  @StormColumn(orderNum = 466, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail заказчика", en = "Customer e-mail")
  public String customerEmail;

  @StormColumn(orderNum = 467, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон заказчика", en = "Customer phone")
  public String customerPhone;

  @StormColumn(orderNum = 470, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_programClassification_id")
  public Long programClassification_id;

  @StormColumn(orderNum = 480, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Маршрут", en = "Route revision")
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_routerevision_id")
  public Long routerevision_id;

  @StormColumn(orderNum = 490, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  @StormJPA("jobComponentLogistic_jcLogView_paidWeight")
  public BigDecimal paidWeight;

  @StormColumn(orderNum = 500)
  @StormLang(ru = "Акт приема, №", en = "Receipt document")
  @StormJPA("jobComponentLogistic_documentReceipt")
  public String documentReceipt;

  @StormColumn(orderNum = 510)
  @StormLang(ru = "Дата Акта приема", en = "Receipt document date")
  @StormJPA("jobComponentLogistic_dateDocumentReceipt")
  public LocalDateTime dateDocumentReceipt;

  @StormColumn(orderNum = 520)
  @StormLang(ru = "Акт выдачи, №", en = "Issue document")
  @StormJPA("jobComponentLogistic_documentIssue")
  public String documentIssue;

  @StormColumn(orderNum = 530)
  @StormLang(ru = "Дата Акта выдачи", en = "Issue document date")
  @StormJPA("jobComponentLogistic_dateDocumentIssue")
  public LocalDateTime dateDocumentIssue;

  @StormColumn(orderNum = 540, showOnTable = false)
  @StormLang(ru = "Документы на хранение", en = "Storage documents")
  @StormJPA("jobComponentLogistic_receiptDocuments")
  public Boolean receiptDocuments;

  @StormColumn(orderNum = 550, showOnTable = false)
  @StormLang(ru = "Документы на выдачу", en = "Issue documents")
  @StormJPA("jobComponentLogistic_issueDocuments")
  public Boolean issueDocuments;

  @StormColumn(orderNum = 560, showOnTable = false, useOnEdit = false)
  @StormLang(en = "Warehouse", ru = "Склад")
  @StormEntityRef(lazyLinkTo = StockNode.class)
  @StormJPA("jobComponentLogistic_stockNode_id")
  public Long stockNode_id;

  @StormColumn(orderNum = 570, showOnTable = false, useOnEdit = false)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
//          @StormJPA("jobComponentLogistic_itemLogistic_serviceType_id")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_serviceType_id")
  public Long serviceType_id;

  @StormColumn(orderNum = 575, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!document_id', O.document_id).eqUnq('!logisticsorder_id', O.logisticsorder_id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(orderNum = 580)
  @StormLang(ru = "ДИ предыдущего плеча", en = "Previous leverage document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  @StormJPA(value = "prevJobComponentLogistic_lastDocument_id", queryField = "prevDocView_lastDocument_id")
  public Long prevDocument_id;

  @StormColumn(orderNum = 590)
  @StormLang(ru = "Шаг ДИ предыдущего плеча", en = "Previous leverage document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "prevJobComponentLogistic_lastDocument_workflowStep_id", queryField = "prevDocView_lastDocument_workflowStep_id")
  public Long prevDocument_workflowStep_id;

  @StormColumn(orderNum = 600, useOnEdit = false)
  @StormLang(ru = "ДИ следующего плеча", en = "Next leverage document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  @StormJPA(value = "nextJobComponentLogistic_firstDocument_id", queryField = "nextDocView_firstDocument_id")
  public Long nextDocument_id;

  @StormColumn(orderNum = 610, useOnEdit = false)
  @StormLang(ru = "Шаг ДИ следующего плеча", en = "Next leverage document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "nextJobComponentLogistic_firstDocument_workflowStep_id", queryField = "nextDocView_firstDocument_workflowStep_id")
  public Long nextDocument_workflowStep_id;

  @StormColumn(orderNum = 620, useOnEdit = false)
  @StormLang(ru = "Статус следующего плеча", en = "Status of next leverage")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("jobComponentLogistic_jcLogView_nextStatus_id")
  public Long nextStatus_id;

  @StormColumn(orderNum = 800, useOnEdit = false)
  @StormLang(ru = "Контакт грузоотправителя из заявки", en = "Shipper contact from order")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipperContact_id")
  public Long orderShipperContact_id;

  @StormColumn(orderNum = 810, useOnEdit = false)
  @StormLang(ru = "E-mail грузоотправителя из заявки", en = "Shipper e-mail from order")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipperContact_email")
  public String orderShipperEmail;

  @StormColumn(orderNum = 820, useOnEdit = false)
  @StormLang(ru = "Телефон грузоотправителя из заявки", en = "Shipper phone from order")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipperContact_phone")
  public String orderShipperPhone;

  @StormColumn(orderNum = 830, useOnEdit = false)
  @StormLang(ru = "Контакт грузополучателя из заявки", en = "Receiver contact from order")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_receiverContact_id")
  public Long orderReceiverContact_id;

  @StormColumn(orderNum = 840, useOnEdit = false)
  @StormLang(ru = "E-mail грузополучателя из заявки", en = "Receiver e-mail from order")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_receiverContact_email")
  public String orderReceiverEmail;

  @StormColumn(orderNum = 850, useOnEdit = false)
  @StormLang(ru = "Телефон грузополучателя из заявки", en = "Receiver phone from order")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_receiverContact_phone")
  public String orderReceiverPhone;

  @StormColumn(orderNum = 900, showOnTable = false, useOnEdit = false, widgetType = textArea)
  @StormLang(ru = "Задание", en = "Description")
  @StormJPA("jobComponentLogistic_description")
  public String description;


  /**
   * Служебные поля
   */
  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long jobComponentLogistic_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long jobcomponent_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
//          @StormJPA("jobComponentLogistic_itemLogistic_serviceType_leverageType")
  @StormJPA("jobComponentLogistic_jcLogView_itemLogistic_serviceType_leverageType")
  public String leverageType;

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
  public LocalDateTime jsDatePromisedEnd;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_dateActualStart")
  public LocalDateTime jsDateActualStart;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_dateActualEnd")
  public LocalDateTime jsDateActualEnd;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("lastDocument_id")
  public Long oldDocument_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormJPA("jobComponentLogistic_jcLogView_grossWeight")
  public BigDecimal grossWeight;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Количество мест", en = "Number of units")
  @StormJPA("jobComponentLogistic_jcLogView_qtyPackages")
  public Integer qtyPackages;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("jobComponentLogistic_extensionType")
  public String extensionType = JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE.name();

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_status_id")
  public Long logisticsorder_status_id;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String docStatusIds;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long mainContractId;

  @StormColumn(useOnTable = false)
  @StormJPA("prevJobComponentLogistic_jobcomponent_id")
  public Long prevJobComponent_id;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "prevJobComponentLogistic_firstDocument_id", queryField = "prevDocView_firstDocument_id")
  public Long prevFirstDocument_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long document_shippingStockNode_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long document_storingStockNode_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("document_bundle_id")
  public Long bundle_id;

//  /** для создания динамических полей */
//  @StormColumn(useOnTable = false)
//  @StormJPA("prevDocView_id")
//  public Long prevDocView_id;


  public String getColoredStatusDateStart() {
    return this.dateStart != null && this.dateCalcStart != null &&
      this.dateCalcStart.isAfter(this.dateStart) ? ColorClass.base_red.getCode() : "";
  }

  public String getColoredStatusDateEnd() {
    return this.dateDue != null && this.dateCalcEnd != null &&
      this.dateCalcEnd.isAfter(this.dateDue) ? ColorClass.base_red.getCode() : "";
  }

  public String getColoredStatus() {
    return getColoredStatus(this.status_id);
  }

  public String getColoredStatusPrev() {
    return getColoredStatus(this.prevStatus_id);
  }

  public static String getColoredStatus(Long statusId) {
    if (statusId == null) {
      return "";
    }
    Status status = StormEntity.findByIDRO(Status.class, statusId);
    if (status == null) {
      return "";
    }
    if (status.is_completed) {
      return ColorClass.base_green.getCode();
    }
    if (status.is_approving || status.is_processing) {
      return ColorClass.base_yellow.getCode();
    }
    if (status.is_stopped) {
      return ColorClass.base_red.getCode();
    }
    return "";
  }


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "auditlog":
        mef.order_num = 1040;
        mef.use_on_table = true;
        break;
      case "status_id":
        mef.back_filter_js = getStatusAllowedBackFilterTo();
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
            Long ststusId = getDataSource().executeInCommonTransaction((em, l) -> em
              .createQuery("select e.status.id from LeverageDocumentEntity e " +
                "where e.status is not null and e.id = :id", Long.class)
              .setParameter("id", this.document_id)
              .getResultStream().findAny().orElse(null), null);
            Status status = StormEntity.findByIDRO(Status.class, ststusId);
            mef.use_on_edit = (status == null || status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) < 0);
          }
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
    }
    return cols;
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends LeverageDocumentLineEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    int limit = 15000;
    List<Long> ids = entities.stream().limit(limit).map(EntityBase::getId).collect(Collectors.toList());
    if (ids.isEmpty()) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    em.createQuery("select e from LeverageDocumentLineEntity e " +
        "left join fetch e.document " +
        "left join fetch e.jobComponentLogistic leverage " +
        "left join fetch leverage.jobcomponent " +
        "left join fetch leverage.shipperEmails " +
        "left join fetch leverage.receiverEmails " +
        "left join fetch leverage.shipperPhones " +
        "left join fetch leverage.receiverPhones " +
        "left join fetch leverage.documentLines " +
        "left join fetch leverage.jcLogView jcLogView " +
        "left join fetch jcLogView.logisticsorder " +
        "left join fetch jcLogView.firstJobstep " +
        "left join fetch jcLogView.prevStatus " +
        "where e.id in (:ids) ", LeverageDocumentLineEntity.class)
      .setParameter("ids", ids)
      .getResultList();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentLineEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    IEmployeeService empService = Storm.getBean(IEmployeeService.class);
    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    List<Long> foremanIds = models.stream()
      .map(m -> ((AbstractLeverageDocumentLine) m).foreman_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    foremanIds.add(StormEntity.EMPTY_ID); //если foremanIds пустой

    Map<Long, UserEntity> foremanUserMap = empService.getUserByEmployeeMap(foremanIds, em);

    List<Long> logisticsOrderIds = entities.stream()
      .map(LeverageDocumentLineEntity::getLogisticsOrder).filter(Objects::nonNull)
      .map(EntityBase::getId).distinct().collect(Collectors.toList());
    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = invoiceService.getInvoiceByLogisticsOrderMap(logisticsOrderIds, em);

    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    String documentStatusIds = Stream.of(
        getStatusTransitionService().getNewStatusId(TransportationDocument.getStatusAllowed(), usr),
        getStatusTransitionService().getApprovedStatusId(TransportationDocument.getStatusAllowed(), usr)
      )
      .filter(Objects::nonNull).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));

    List<Long> customerIds = entities.parallelStream()
      .map(LeverageDocumentLineEntity::getLogisticsOrder).filter(Objects::nonNull)
      .map(LogisticsOrderEntity::getCustomerContact).filter(Objects::nonNull)
      .map(EntityBase::getId)
      .distinct().collect(Collectors.toList());
    Map<Long, UserEntity> customerUserMap = empService.getUserByEmployeeMap(customerIds, em);

    Map<Long, Long> contractMap = models.stream()
      .map(m -> ((AbstractLeverageDocumentLine) m).contract_id).filter(Objects::nonNull).distinct()
      .map(id -> StormEntity.findByIDRO(Contract.class, id)).filter(Objects::nonNull)
      .collect(Collectors.toMap(
        StormEntity::getId,
        c -> {
          Long topContractId = c.top_contract_id.getVal(c).val;
          return topContractId != null ? topContractId : c.id;
        },
        (f, s) -> f));

    Map<Long, List<LeverageDocumentPackageEntity>> pckMap = entities.stream()
      .filter(line
        -> line.getDocument() != null
        && line.getDocument().getLeverageDocumentPackages() != null && !line.getDocument().getLeverageDocumentPackages().isEmpty())
      .collect(Collectors.toMap(EntityBase::getId,
        line -> line.getDocument().getLeverageDocumentPackages().stream()
          .filter(pck -> Objects.equals(pck.getLogisticsOrder(), line.getLogisticsOrder()))
          .collect(Collectors.toList()),
        (f, s) -> f));

/*
    List<Long> prevIds = entities.stream()
      .map(LeverageDocumentLineEntity::getPrevJobComponentLogistic).filter(Objects::nonNull)
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(EntityBase::getId)
      .collect(Collectors.toList());
    Map<Long, Long> mapPrevDocView = em
      .createQuery("select e from JobComponentLogisticDocViewEntity e where e.jobcomponent.id in (:ids)",
        JobComponentLogisticDocViewEntity.class)
      .setParameter("ids", prevIds)
      .getResultStream()
      .collect(Collectors.toMap((e) -> e.getJobcomponent().getId(), EntityBase::getId));
*/

    for (StormEntity model : models) {
      AbstractLeverageDocumentLine m = (AbstractLeverageDocumentLine) model;
      m.docStatusIds = documentStatusIds;
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
      if (invoiceMap.containsKey(m.logisticsorder_id)) {
        List<Long> currs = invoiceMap.get(m.logisticsorder_id).stream()
          .map(LogisticsOrderInvoiceEntity::getCurrency).filter(Objects::nonNull)
          .map(CurrencyEntity::getId).distinct().collect(Collectors.toList());
        if (currs.size() == 1) {
          m.currency_id = currs.get(0);
          m.amount = invoiceMap.get(m.logisticsorder_id).stream()
            .map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
          if (m.currency_id != null && !m.currency_id.equals(systemParams.currency_id)) {
            m.amount_basic_currency = invoiceService.getSumAmountBasicCurrencyByOrder(m.logisticsorder_id, systemParams.currency_id);
          }
        } else {
          m.currency_id = systemParams.currency_id;
          m.amount = invoiceService.getSumAmountBasicCurrencyByOrder(m.logisticsorder_id, systemParams.currency_id);
          m.amount_basic_currency = m.amount;
        }
      }
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }
      if (m.customerContact_id != null && customerUserMap.containsKey(m.customerContact_id)) {
        UserEntityBase user = customerUserMap.get(m.customerContact_id);
        m.customerEmail = user.getEmail();
        m.customerPhone = user.getPhone();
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
//      m.prevDocView_id = mapPrevDocView.get(m.prevJobComponent_id);
    }
  }

  @Override
  public void validateBeforeSave(LeverageDocumentLineEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (ScmoTools.isEmptyId(this.document_id) || ScmoTools.isEmptyId(this.jobComponentLogistic_id)) {
      throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
    }
  }

  @Override
  public void afterSave(LeverageDocumentLineEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);
    // Изменение атрибутов плеча заявки
    JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.jobcomponent_id);
    if (jobLeverage != null) {
      jobLeverage.contractor_id = this.contractor_id;
      jobLeverage.contract_id = this.contract_id;
      jobLeverage.foreman_id = this.foreman_id;
      jobLeverage.contractorNotification = this.contractorNotification;
      jobLeverage.documentsReceived = this.documentsReceived;
      jobLeverage.shipperContact_id = this.shipperContact_id;
      jobLeverage.receiverContact_id = this.receiverContact_id;
      jobLeverage.contractorContact_id = this.contractorContact_id;
      jobLeverage.transportationType_id = this.transportationType_id;
      jobLeverage.status_id = this.status_id;
      jobLeverage.js_date_promised_end = this.jsDatePromisedEnd;
      jobLeverage.js_date_actual_start = this.jsDateActualStart;
      jobLeverage.js_date_actual_end = this.jsDateActualEnd;
      jobLeverage.stockNode_id = this.stockNode_id;
      jobLeverage.documentReceipt = this.documentReceipt;
      jobLeverage.dateDocumentReceipt = this.dateDocumentReceipt;
      jobLeverage.documentIssue = this.documentIssue;
      jobLeverage.dateDocumentIssue = this.dateDocumentIssue;
      jobLeverage.receiptDocuments = this.receiptDocuments;
      jobLeverage.issueDocuments = this.issueDocuments;
      StormResult res = jobLeverage.save(usr, false, false, context);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  public void beforeDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);

    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, this.document_id);
    if (this.isFromCRUD && this.document_id != null) {
      if (document != null && document.getLines().size() == 1) {
        if (LeverageDocument.needObsoleteDocument(this.document_id, entityManager)) {
          throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
            ERR_DELETE_NEED_DOC_OBSOLETE, null));
        }
      }
    }
    // Изменение статуса плеча заявки
//    StatusTransitionService stService = getStatusTransitionService();
    JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.jobcomponent_id);
    if (jobLeverage != null) {
      if (!STORING.name().equals(jobLeverage.leverageType)) {
        boolean toApproving = StormEntity.byID(LogisticsOrder.class, jobLeverage.logisticsorder_id)
          .flatMap(lo -> StormEntity.byID(Status.class, lo.status_id))
          .filter(s -> s.is_approving || s.is_processing || Status.STOPPED.equals(s.str_code))
          .isPresent();
        jobLeverage.status_id = toApproving
          ? getStatusTransitionService().getApprovingStatusId(getStatusAllowedEntityName(), usr)
          : getStatusTransitionService().getNewStatusId(getStatusAllowedEntityName(), usr);
        jobLeverage.js_date_promised_end = null; //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
        jobLeverage.js_date_actual_start = null; //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
        jobLeverage.js_date_actual_end = null; //TODO решить, что делать с обещанной датой в случае нескольких ДИ на плечо. Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
      }
      if (!Objects.equals(jobLeverage.logisticsorderShipper_id, jobLeverage.shipper_id)) {
        jobLeverage.shipperContact_id = null;
        jobLeverage.shipperEmails_ids = STR_EMPTY;
        jobLeverage.shipperPhones_ids = STR_EMPTY;
      }
      if (!Objects.equals(jobLeverage.logisticsorderReceiver_id, jobLeverage.receiver_id)) {
        jobLeverage.receiverContact_id = null;
        jobLeverage.receiverEmails_ids = STR_EMPTY;
        jobLeverage.receiverPhones_ids = STR_EMPTY;
      }
      StormResult res = jobLeverage.save(usr, false, false, context);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "docView",
      new FieldExpression("docView.jobcomponent.id = {0}",
        "jobComponentLogistic_jobcomponent_id"),
      "LEFT");
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "prevDocView",
      new FieldExpression(
        "prevDocView.jobcomponent.id = {0}",
        "jobComponentLogistic_jcLogView_prevJobComponentLogistic_jobcomponent_id"),
      "LEFT");
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "nextDocView",
      new FieldExpression(
        "nextDocView.jobcomponent.id = {0}",
        "jobComponentLogistic_jobcomponent_parentJobComponent_id"),
      "LEFT");
    return meta;
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    switch (mef.field_name) {
      case "document_id":
        documentService.findAndAddMetaEntityRefByLeverage(this.jobcomponent_id, refs);
        return true;
      case "prevDocument_id":
        documentService.findAndAddMetaEntityRef(this.prevDocument_id, null, refs);
        return true;
      case "nextDocument_id":
        documentService.findAndAddMetaEntityRef(this.nextDocument_id, null, refs);
        return true;
    }
    return false;
  }

	@Override
	public String getStatusAllowedEntityName() {
		return JobStepLog.getStatusAllowed();
	}

}
