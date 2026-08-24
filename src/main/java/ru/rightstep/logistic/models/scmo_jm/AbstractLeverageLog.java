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
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.interfaces.IOverrideLogObjectFieldsDetailed;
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
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

/** Абстрактный класс с общими атрибутами для журнала логистических плеч */
@StormFieldGroupDef(fieldGroupName = AbstractLeverageLog.SERVICES, ru = "Детализация")
@StormFieldGroupDef(fieldGroupName = AbstractLeverageLog.PACKAGES, ru = "Тарные места")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true,
  defaultOrder = @StormDefaultOrder(column = "logisticsorder_id", isDesc = true))
@StormSmartPack(shortPackRef = true)
public abstract class AbstractLeverageLog extends StormEntityJPA<TransportationLogViewEntity> implements IOverrideMetaEntityRefs, IStormStatusModel, IOverrideLogObjectFieldsDetailed {

  public static final String SERVICES = "Services";
  public static final String PACKAGES = "Packages";

  public static final String ERR_LEVERAGE_STATUS = "Status of the selected leverages is not Approving or Stopped.";

  public static final String REJECT_ACTION = "reject";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_LEVERAGE_STATUS, "Статус выбранных плеч не равен \"Согласование\" или \"Отклонен\".");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), REJECT_ACTION), "Отклонить", "Reject");
  }

  @StormColumn(orderNum = 10, useOnEdit = false, showOnTable = false, isPersisted = false)
  @StormLang(ru = "№ плеча", en = "#")
  public BigDecimal leverage_num;

  public BigDecimal getLeverage_num() {
    return BigDecimal.valueOf(this.id);
  }

  @StormColumn(orderNum = 20, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  @StormJPA("logisticsorder_dateReceive")
  public LocalDateTime dateReceive;

  @StormColumn(orderNum = 30, useOnEdit = false)
  @StormLang(ru = "Заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 40, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, backFilterJS = LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  @StormJPA("logisticsorder_logisticsOrderType_id")
  public Long logisticsOrderType_id;

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormCrudLookup(
    hasRecordGetter = "hasDocument",
    links = @StormEntityRef(
      lazyLinkTo = DocumentsOfLeverage.class,
      backFilterJS = "bf().eqUnq('!jobComponentLogistic_id', O.jobComponentLogistic_id).endBf",
      tabLang = @StormLang(ru = "Документы исполнения логистического плеча", en = "Documents of leverage")
    )
  )
  @StormLang(ru = "Документы исполнения", en = "Transportation documents")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class, isMultiple = true, forceShortPack = true)
  @StormJPA(value = "documents_ids", queryField = "jobComponentLogistic_documentLines_document_ids") //через jobComponentLogistic_documentLines_document_ids не хочет доставать данные, но фильтр работает
  public String document_ids;

  public Boolean getHasDocument() {
    return StringUtils.isNotBlank(this.document_ids);
  }

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class, forceShortPack = true)
  @StormJPA(value = "lastDocumentId", queryField = "docView_lastDocument_id")
  public Long document_id;

  @StormColumn(orderNum = 60, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, forceShortPack = true)
  @StormJPA(value = "lastDocumentWorkflowStepId", queryField = "docView_lastDocument_workflowStep_id")
  public Long document_workflowStep_id;

  @StormColumn(orderNum = 70, useOnEdit = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("logisticsorder_supplier_id")
  public Long supplier_id;

  @StormColumn(orderNum = 75, useOnEdit = false)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormEntityRef(lazyLinkTo = Contract.class,
    backFilterJS = "bf().eq('!contractor_id', O.supplier_id).eqUnq('!isActual', true).endBf")
  @StormJPA("logisticsorder_supplierContract_id")
  public Long supplierContract_id;

  @StormColumn(orderNum = 80, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  @StormJPA("logisticsorder_shipmentName")
  public String shipmentName;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Транспортировка м/н", en = "Shipment abroad")
  @StormJPA("logisticsorder_shipmentAbroad")
  public Boolean shipment_abroad;


  /* Транспортировка */
  @StormColumn(orderNum = 100, refreshFormOnChange = true)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!is_logistic', true).eqUnq('!active', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 110, showOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!isActual', true).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 120, refreshFormOnChange = true)
  @StormLang(ru = "Ответственный", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!obsoleted', false).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("jobComponentLogistic_contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(orderNum = 130, showOnTable = false)
  @StormLang(ru = "E-mail", en = "E-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_contractorEmails_ids")
  public String contractorEmails_ids;

  @StormColumn(orderNum = 140, showOnTable = false)
  @StormLang(ru = "Телефон", en = "Phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf",
    forceShortPack = true)
  @StormJPA("jobComponentLogistic_contractorPhones_ids")
  public String contractorPhones_ids;


  @StormColumn(orderNum = 150,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус", en = "Status")
  @StormEntityRef(lazyLinkTo = StatusAllowed.class)
  @StormValidator(screenRequired = true)
  @StormJPA("firstJobstep_status_id")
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
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 190, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateStart")
    ))
  @StormLang(ru = "РД отгрузки", en = "Calc start date")
  public LocalDateTime dateCalcStart;

  @StormColumn(orderNum = 200)
  @StormLang(ru = "ФД отгрузки", en = "Actual start date")
  @StormJPA(value = "firstDocumentDateActualStart", queryField = "docView_firstDocument_dateActualStart")
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 210, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "ПД доставки", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 220, useOnEdit = false, showOnTable = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatusDateEnd")
    ))
  @StormLang(ru = "РД доставки", en = "Calc end date")
  public LocalDateTime dateCalcEnd;

  @StormColumn(orderNum = 230, useOnEdit = false)
  @StormLang(ru = "ФД доставки", en = "Actual end date")
  @StormJPA(value = "lastDocumentDateActualEnd", queryField = "docView_lastDocument_dateActualEnd")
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
  @StormJPA("itemLogistic_shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 250, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("itemLogistic_shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 260,useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес", en = "Address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  @StormJPA("itemLogistic_shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 270, useOnEdit = false, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf")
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
  @StormJPA("itemLogistic_receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 310, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Страна", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class)
  @StormJPA("itemLogistic_receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 320, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Адрес", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA("itemLogistic_receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 330, useOnEdit = false, showOnTable = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf")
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
  public Long prevStatus_id;

  @StormColumn(orderNum = 420, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Фактурная стоимость", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 430, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 450)
  @StormLang(ru = "Документы получены", en = "Documents received")
  @StormJPA("jobComponentLogistic_documentsReceived")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 460, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Заказчик", en = "Customer contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("logisticsorder_customerContact_id")
  public Long customerContact_id;

  @StormColumn(orderNum = 461, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "E-mail заказчика", en = "Customer e-mail")
  public String customerContactEmail;

  @StormColumn(orderNum = 462, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Телефон заказчика", en = "Customer phone")
  public String customerContactPhone;

  @StormColumn(orderNum = 465, useOnEdit = false)
  @StormLang(ru = "Подразделение заказчика", en = "Customer department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("logisticsorder_customerContact_mlmNode_id")
  public Long customer_mlmnode_id;

  @StormColumn(orderNum = 470, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class)
  @StormJPA("logisticsorder_programClassification_id")
  public Long programClassification_id;

  @StormColumn(orderNum = 475, useOnEdit = false)
  @StormLang(ru = "Проект", en = "Project")
  @StormEntityRef(lazyLinkTo = Classifier.class)
  @StormJPA("logisticsorder_projectClassification_id")
  public Long projectClassification_id;

  @StormColumn(orderNum = 480, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Маршрут", en = "Route revision")
  @StormEntityRef(lazyLinkTo = RouteRevisionLog.class, forceShortPack = true)
  @StormJPA("logisticsorder_routerevision_id")
  public Long routerevision_id;

  @StormColumn(orderNum = 485, useOnEdit = false)
  @StormLang(ru = "Объем (м3)", en = "Volume (m3)")
  @StormJPA("volumeM3")
  public BigDecimal volume;

  @StormColumn(orderNum = 490, useOnEdit = false, showOnDetail = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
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
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  @StormJPA("jobComponentLogistic_stockNode_id")
  public Long stockNode_id;

  @StormColumn(orderNum = 570, useOnEdit = false)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
  @StormJPA("itemLogistic_serviceType_id")
  public Long serviceType_id;

  @StormColumn(orderNum = 900, showOnTable = false, useOnEdit = false, widgetType = textArea)
  @StormLang(ru = "Задание", en = "Description")
  @StormJPA("jobComponentLogistic_description")
  public String description;

  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = StormColumn.widget.extTable,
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
    widgetType = StormColumn.widget.extTable,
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
  public LocalDateTime jsDatePromisedEnd;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_dateActualStart")
  public LocalDateTime jsDateActualStart;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("firstJobstep_dateActualEnd")
  public LocalDateTime jsDateActualEnd;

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
  public Boolean isFirstLeverage = false;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String docStatusIds;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long mainContractId;

  /** для создания динамических полей */
  @StormColumn(useOnTable = false, useOnEdit = false, showOnDetail = false, showOnTable = false)
  @StormJPA("docView_id")
  public Long docView_id;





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

  public JsonNode getPackagesContext() {
    Long userId = Security.getInstance().getCurrentUserId();
    UserBase usr = UserBase.findByIDInNewTrans(UserBase.class, userId);
    MetaEntityField mef = this.getEntityColumns(usr).stream()
      .filter(m -> m.field_name.equals("packages")).findAny().orElse(null);
    StormWidgetParamsMeta.Contexts context = new StormWidgetParamsMeta.Contexts().assignLookupMef(mef);
    if (!this.isFirstLeverage) {
      context.assignContext(LogisticsOrderPackages.CONTEXT_MODE, LogisticsOrderPackages.DISABLE_EDIT);
    }
    return JsonHelper.objectToJsonNode(context.getContext());
  }


  @Override
  public void overrideColEach(MetaEntityField mef) {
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
        case "shipperContact_id":
        case "shipperEmails_ids":
        case "shipperPhones_ids":
        case "receiverContact_id":
        case "receiverEmails_ids":
        case "receiverPhones_ids":
          mef.use_on_edit = this.document_id == null;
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
        this.contractorEmails_ids = this.contractorPhones_ids = null;
        this.contractorNotification = false;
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
        this.shipperEmails_ids = STR_EMPTY;
        this.shipperPhones_ids = STR_EMPTY;
        break;
      case "receiverContact_id":
        this.receiverEmails_ids = STR_EMPTY;
        this.receiverPhones_ids = STR_EMPTY;
        break;
    }
    return cols;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());

    IEmployeeService empService = Storm.getBean(IEmployeeService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    List<Long> foremanIds = models.stream()
      .map(m -> ((AbstractLeverageLog) m).foreman_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    foremanIds.add(StormEntity.EMPTY_ID); //если foremanIds пустой

    Map<Long, UserEntity> foremanUserMap = empService.getUserByEmployeeMap(foremanIds, em);

    List<Long> customerIds = models.parallelStream()
      .map(m -> ((AbstractLeverageLog) m).customerContact_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, UserEntity> customerUserMap = empService.getUserByEmployeeMap(customerIds, em);

    Map<Long, List<LogisticsOrderInvoiceEntity>> invoiceMap = entities.stream()
      .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull)
      .distinct()
      .map(LogisticsOrderEntity::getLogOrderInvoiceList).filter(Objects::nonNull)
      .flatMap(Set::parallelStream)
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    String documentStatusIds = Stream.of(
        getStatusTransitionService().getNewStatusId(TransportationDocument.getStatusAllowed(), usr),
        getStatusTransitionService().getApprovedStatusId(TransportationDocument.getStatusAllowed(), usr)
      )
      .filter(Objects::nonNull).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));

    Map<Long, Long> contractMap = models.stream()
      .map(m -> ((AbstractLeverageLog) m).contract_id).filter(Objects::nonNull).distinct()
      .map(id -> StormEntity.findByIDRO(Contract.class, id)).filter(Objects::nonNull)
      .collect(Collectors.toMap(
        StormEntity::getId,
        c -> {
          Long topContractId = c.top_contract_id.getVal(c).val;
          return topContractId != null ? topContractId : c.id;
        },
        (f, s) -> f));

    String query = "select e from JobComponentLogisticDocViewEntity e where e.jobcomponent.id in (:ids)";
    Map<Long, JobComponentLogisticDocViewEntity> mapDocView =
    JPAHelper.splitInSelect(JobComponentLogisticDocViewEntity.class, query, "ids", ids, Short.MAX_VALUE, null, null, em)
      .parallelStream().collect(Collectors.toMap((e) -> e.getJobcomponent().getId(), Function.identity()));

    for (StormEntity model : models) {
      AbstractLeverageLog m = (AbstractLeverageLog) model;
      m.docStatusIds = documentStatusIds;
      if (m.foreman_id != null && foremanUserMap.containsKey(m.foreman_id)) {
        UserEntityBase user = foremanUserMap.get(m.foreman_id);
        m.foremanEmail = user.getEmail();
        m.foremanPhone = user.getPhone();
      }
      if (m.customerContact_id != null && customerUserMap.containsKey(m.customerContact_id)) {
        UserEntityBase user = customerUserMap.get(m.customerContact_id);
        m.customerContactEmail = user.getEmail();
        m.customerContactPhone = user.getPhone();
      }
      if (invoiceMap.containsKey(m.logisticsorder_id)) {
        Set<Long> currs = new HashSet<>();
        BigDecimal sumTotalAmount = BigDecimal.ZERO;
        BigDecimal sumTotalAmountBasicCurrency = BigDecimal.ZERO;
        for (LogisticsOrderInvoiceEntity invoice : invoiceMap.get(m.logisticsorder_id)) {
          CurrencyEntity currency = invoice.getCurrency();
          if (currency != null) {
            currs.add(currency.getId());
          }
          BigDecimal totalAmount = invoice.getTotalAmount();
          if (totalAmount != null) {
            sumTotalAmount = sumTotalAmount.add(totalAmount);
          }
          BigDecimal totalAmountBasicCurrency = invoice.getTotalAmountBasicCurrency();
          if (totalAmountBasicCurrency != null) {
            sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(totalAmountBasicCurrency);
          }
        }
        if (currs.size() == 1) {
          m.currency_id = new ArrayList<>(currs).get(0);
          m.amount = sumTotalAmount;
        } else {
          m.currency_id = systemParams.currency_id;
          m.amount = sumTotalAmountBasicCurrency;
        }
      }
      if (m.contract_id != null && contractMap.containsKey(m.contract_id)) {
        m.mainContractId = contractMap.get(m.contract_id);
      }
      if (mapDocView.containsKey(m.id)) {
        JobComponentLogisticDocViewEntity docView = mapDocView.get(m.id);
        m.docView_id = docView.getId();
        m.fillModelFromDocView(docView);
      }
    }
  }

  protected void fillModelFromDocView(JobComponentLogisticDocViewEntity docView) {
    LeverageDocumentEntity firstDocument = docView.getFirstDocument();
    if (firstDocument != null) {
      this.dateActualStart = firstDocument.getDateActualStart();
    }
    LeverageDocumentEntity lastDocument = docView.getLastDocument();
    if (lastDocument != null) {
      this.document_id = lastDocument.getId();
      this.document_workflowStep_id = lastDocument.getWorkflowStep() != null ? lastDocument.getWorkflowStep().getId() : null;
      this.dateActualEnd = lastDocument.getDateActualEnd();
    }
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends TransportationLogViewEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    int limit = 15000;
    List<Long> ids = entities.stream().limit(limit).map(EntityBase::getId).collect(Collectors.toList());
    if (ids.isEmpty()) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    em.createQuery("select e from TransportationLogViewEntity e " +
        "left join fetch e.logisticsorder lo " +
        "left join fetch lo.logOrderInvoiceList " +
        "left join fetch lo.customerContact " +
        "left join fetch lo.shipper " +
        "left join fetch lo.receiver " +
        "left join fetch lo.shipperAddress " +
        "left join fetch lo.receiverAddress " +
        "left join fetch lo.shipperEmails " +
        "left join fetch lo.receiverEmails " +
        "left join fetch lo.shipperPhones " +
        "left join fetch lo.receiverPhones " +
        "left join fetch e.jobComponentLogistic jcl " +
        "left join fetch jcl.foreman " +
        "left join fetch jcl.documentLines jclDocLines " +
        "left join fetch jclDocLines.document " +
        "where e.id in (:ids)", TransportationLogViewEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from JobComponentLogisticDocViewEntity e " +
        "left join fetch e.firstDocument fDoc " +
        "left join fetch fDoc.workflowStep " +
        "left join fetch e.lastDocument lDoc " +
        "left join fetch lDoc.workflowStep " +
        "left join fetch e.storingDocument stDoc " +
        "left join fetch stDoc.workflowStep " +
        "left join fetch stDoc.parentDocument " +
        "left join fetch e.shipmentDocument shDoc " +
        "left join fetch shDoc.workflowStep " +
        "left join fetch shDoc.parentDocument " +
        "where e.jobcomponent.id in (:ids)", JobComponentLogisticDocViewEntity.class)
      .setParameter("ids", ids)
      .getResultList();
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    colSearch = colSearch == null ? new Search() : colSearch;
    return colSearch
      .eqUnquoted("showInTransportationLog", true)
      .gt("bomLevel", "1")
      .eqUnquoted("isNew", false)
      .eqQuoted("extensionType", "LEVERAGE");
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "docView", new FieldExpression("docView.jobcomponent.id = {0}", "id"), "LEFT");
    return  meta;
  }

  @Override
  protected EntityGraph<? extends TransportationLogViewEntity> createEntityGraph(EntityManager em) {
    EntityGraph<? extends TransportationLogViewEntity> eg = em.createEntityGraph(TransportationLogViewEntity.class);
    /* Добавление logisticsorder в EntityGraph - обход бага JPA!!! Прежде чем убрать, убедись, что JPQL запрос:
     *    select e from TransportationLogViewEntity e
     *    left join e.logisticsorder as logisticsorder
     *    left join logisticsorder.analytics as analytics
     *    left join analytics.customerorder as customerorder
     *    order by customerorder.stormSingleString
     * отрабатывает без ошибок
     */
    eg.addSubgraph("logisticsorder");
    return eg;
  }

  @Override
	public final void validateBeforeSave(TransportationLogViewEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
		//Поскольку переопределен save,  этот метод не вызывается!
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

      // Изменение атрибутов плеча
      JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.id);
      jobLeverage.contractor_id = this.contractor_id;
      jobLeverage.contract_id = this.contract_id;
      jobLeverage.foreman_id = this.foreman_id;
      jobLeverage.contractorNotification = this.contractorNotification;
      jobLeverage.documentsReceived = this.documentsReceived;
      jobLeverage.shipperContact_id = this.shipperContact_id;
      jobLeverage.shipperEmails_ids = this.shipperEmails_ids;
      jobLeverage.shipperPhones_ids = this.shipperPhones_ids;
      jobLeverage.receiverContact_id = this.receiverContact_id;
      jobLeverage.receiverEmails_ids = this.receiverEmails_ids;
      jobLeverage.receiverPhones_ids = this.receiverPhones_ids;
      jobLeverage.contractorContact_id = this.contractorContact_id;
      jobLeverage.contractorEmails_ids = this.contractorEmails_ids;
      jobLeverage.contractorPhones_ids = this.contractorPhones_ids;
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
      return jobLeverage.save(usr, isSilent, disableSec, contextWp);

  	}, HttpRequestHelper.getCurrentLocale());
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      documentService.findAndAddMetaEntityRefByLeverage(this.id, refs);
      return true;
    }
    return false;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
      new StormModalAction(
        REJECT_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), REJECT_ACTION)),
        RejectJobLeverageModal.class)
    );
  }

	@Override
	public String getStatusAllowedEntityName() {
		return StatusAllowed.ENTITY_NAME_JOBSTEPLOG;
	}

  /** Дополнения к истории изменений */
	@Override
	public Map<Class<? extends StormEntity>, List<Long>> getAdditionalLogObjectIds(Long objectId) {
		Map<Class<? extends StormEntity>, List<Long>> res = new HashMap<>();
		IDataSource ds = getDataSource();
		// Явно указываем список Тарных мест, чтобы в лог включились также их расширения
		List<Long> pckIds = ds.executeInCommonTransaction((em, l)->{
			return em.createQuery("select p.id from TransportationLogViewEntity e"
					+ " join e.logisticsorder lo"
					+ " join lo.logOrderPackageList p where e.id = :id", Long.class)
					.setParameter("id", objectId)
					.getResultList();
		}, null);

		res.put(LogisticsOrderPackages.class, pckIds);

		return res;
	}

}
