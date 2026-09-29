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

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.permissions.SecurityACLs;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.IScmoSecurity;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.SERVICE_TYPE_BACK_FILTER_JS;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_SHIPPER;

@StormEntityConfig(disableCopy = true,
  defaultOrder = {
    @StormDefaultOrder(column = "bom_level", isDesc = true),
    @StormDefaultOrder(column = "number", isDesc = true)
  })
@StormLang(ru = "Маршрут", en = "Order route")
@StormSmartPack(shortPackRef = true)
public class JobLeverage extends StormEntityJPA<JobComponentEntity>implements IWorkflowObjectLine, ITreeView, IOverrideMetaEntityRefs {

  public static final String ERR_DELETE_DOCUMENT_EXISTS = "You cannot delete the leverage, as it is used in the document.";
  public static final String SPLIT_LOGISTICS_ORDER_ACTION = "splitLogisticsOrder";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_DELETE_DOCUMENT_EXISTS, "Удалить плечо маршута нельзя, так как оно используется в ДИ.");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), SPLIT_LOGISTICS_ORDER_ACTION), "Разделить заявку", "Split logistics order");
  }


  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormJPA("primarydemand_id")
  public Long logisticsorder_id;  //для фильтров по logisticsorder_id

  @StormColumn(orderNum = 10, isPersisted = false)
  @StormLang(ru = "№ п/п", en = "#")
  @StormValidator(screenRequired = true, valGT = 0)
  public Integer index;

  @StormColumn(orderNum = 20, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Тип", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class, backFilterJS = SERVICE_TYPE_BACK_FILTER_JS)
  @StormJPA(value = "serviceTypeId", queryField="il_serviceType_id")
  public Long serviceType_id;

  @StormColumn(orderNum = 30, useOnCreate = true, refreshFormOnChange = true)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormValidator(screenRequired = true)
  @StormJPA(value = "shipperId", queryField="il_shipper_id")
  public Long shipper_id;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.shipper_id)" +
      ".eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_SHIPPER)
  @StormJPA(value = "shipperAddressId", queryField="il_shipperAddress_id")
  public Long shipperAddress_id;

  @StormColumn(orderNum = 41, useOnEdit = false, refreshFormOnChange = true)
  @StormLang(ru = "Контакт грузоотправителя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA(value = "shipperContactId", queryField="jcl_shipperContact_id")
  public Long shipperContact_id;

  @StormColumn(orderNum = 42, refreshFormOnChange = true)
  @StormLang(ru = "Телефон грузоотправителя", en = "Shipper phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true,
          backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
          forceShortPack = true)
  @StormJPA(value = "shipperPhonesIds")
  public String shipperPhones_ids;

  @StormColumn(orderNum = 43, useOnEdit = false)
  @StormLang(ru = "Телефон грузополучателя", en = "Receiver phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true, forceShortPack = true)
  @StormJPA(value = "receiverPhonesIds", queryField="jcl_receiverPhones_ids")
  public String receiverPhones_ids;

  @StormColumn(orderNum = 50, useOnCreate = true, refreshFormOnChange = true)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!active', true).endBf")
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormValidator(screenRequired = true)
  @StormJPA(value = "receiverId", queryField="il_receiver_id")
  public Long receiver_id;

  @StormColumn(orderNum = 53, useOnEdit = false)
  @StormLang(ru = "Зона отгрузки", en = "Shipping area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "shippingAreaId", queryField="il_shipperAddress_area_id")
  public Long shippingArea_id;

  @StormColumn(orderNum = 54, useOnEdit = false)
  @StormLang(ru = "Зона доставки", en = "Delivery area")
  @StormEntityRef(lazyLinkTo = Area.class)
  @StormJPA(value = "deliveryAreaId", queryField="il_receiverAddress_area_id")
  public Long deliveryArea_id;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.receiver_id)" +
      ".eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "')" +
      ".eqUnq('!active', true)" +
      ".endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  @StormJPA(value = "receiverAddressId", queryField="il_receiverAddress_id")
  public Long receiverAddress_id;

  @StormColumn(orderNum = 62, refreshFormOnChange = true)
  @StormLang(ru = "E-mail грузоотправителя", en = "Shipper e-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true,
          backFilterJS = "bf().eqUnq('!contractorContact_id', O.shipperContact_id).eqUnq('!obsoleted', false).endBf",
          forceShortPack = true)
  @StormJPA(value = "shipperEmailsIds")
  public String shipperEmails_ids;

  @StormColumn(orderNum = 63, useOnEdit = false)
  @StormLang(ru = "E-mail грузополучателя", en = "Receiver e-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true, forceShortPack = true)
  @StormJPA(value = "receiverEmailsIds", queryField="jcl_receiverEmails_ids")
  public String receiverEmails_ids;

  @StormColumn(orderNum = 61, useOnEdit = false)
  @StormLang(ru = "Контакт грузополучателя", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eqUnq('!obsoleted', false).endBf")
  @StormJPA(value = "receiverContactId", queryField="jcl_receiverContact_id")
  public Long receiverContact_id;

  @StormColumn(orderNum = 65, useOnCreate = true)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  @StormJPA(value = "transportationTypeId", queryField="jcl_transportationType_id")
  public Long transportationType_id;

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA(value = "foremanId", queryField="jcl_foreman_id")
  public Long foreman_id;

  @StormColumn(orderNum = 75, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStatus")
    ))
  @StormLang(ru = "Статус плеча", en = "Status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA(value = "statusId", fieldExpression = @StormJPAFunction( //для обхода soft-фильтрации
    expression = "(select js1.status.id from JobStepEntity js1 " +
      "where js1.jobcomponent = {0} " +
      "and js1.number = (select min(js2.number) from JobStepEntity js2 where js1.jobcomponent = {0}))",
    fields = "id"))
  public Long status_id;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  public BigDecimal production_time;

  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true, isPersisted = false)
  @StormLang(ru = "Срок исполнения, дней", en = "Production time")
  @StormValidator(screenRequired = true, valGE = 0)
  public BigDecimal production_time_edit;

  public BigDecimal getProduction_time_edit() {
    if (this.production_time_edit == null) {
      this.production_time_edit = this.production_time != null ? this.production_time.divide(BigDecimal.valueOf(24), 8, RoundingMode.HALF_UP) : null;
    }
    return this.production_time_edit;
  }

  @StormColumn(orderNum = 90, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Исполнитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, backFilterJS = "bf().eqUnq('!is_logistic', true).endBf")
  @StormJPA(value = "contractorId", queryField="jcl_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 100, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  @StormJPA(value = "contractId", queryField="jcl_contract_id")
  public Long contract_id;

  @StormColumn(orderNum = 110, useOnEdit = false)
  @StormLang(ru = "Дата начала", en = "Start date")
  @StormJPA("dateStart")
  public LocalDateTime date_start;

  @StormColumn(orderNum = 120, useOnEdit = false)
  @StormLang(ru = "РД начала", en = "Calc start date")
  @StormJPA("dateCalcStart")
  public LocalDateTime date_calc_start;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "ФД начала", en = "Actual start date")
  @StormJPA(value = "dateActualStart", queryField="docView_lastDocument_dateActualStart")
  public LocalDateTime date_actual_start;

  @StormColumn(orderNum = 140, useOnEdit = false, widgetType = StormColumn.widget.datepicker)
  @StormLang(ru = "Дата завершения", en = "Due date")
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("dateDue")
  public LocalDateTime date_due;

  @StormColumn(orderNum = 150, useOnEdit = false)
  @StormLang(ru = "РД завершения", en = "Calc end date")
  @StormJPA("dateCalcEnd")
  public LocalDateTime date_calc_end;

  @StormColumn(orderNum = 160, useOnEdit = false)
  @StormLang(ru = "ФД завершения", en = "Actual end date")
  @StormJPA(value = "dateActualEnd", queryField="docView_lastDocument_dateActualEnd")
  public LocalDateTime date_actual_end;

  @StormColumn(orderNum = 161, useOnEdit = false)
  @StormLang(ru = "Дата начала согласования", en = "Approval start date")
  @StormJPA(value = "dateApprovalStart", queryField="jcl_dateApprovalStart")
  public LocalDateTime date_approval_start;

  @StormColumn(orderNum = 165, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "ТМЦ", en = "Item")
  @StormEntityRef(lazyLinkTo = ItemLog.class)
  @StormValidator(required = true, screenRequired = true)
  public Long item_id;

  @StormColumn(orderNum = 170, useOnEdit = false, isPersisted = false)
  @StormEntityRef(lazyLinkTo = JobComponent.class)
  @StormLang(ru = "Следующее плечо", en = "Parent component")
  public Long next_jobcomponent_id;

  @StormColumn(orderNum = 180, useOnEdit = false, isPersisted = false)
  @StormCrudLookup(
    hasRecordGetter = "hasDocument",
    links = @StormEntityRef(
      lazyLinkTo = DocumentsOfLeverage.class,
      backFilterJS = "bf().eqUnq('!jobComponentLogistic_id', O.jobComponentLogistic_id).endBf",
      tabLang = @StormLang(ru = "Документы исполнения логистического плеча", en = "Documents of leverage")
    )
  )
  @StormLang(ru = "Документы исполнения", en = "Transportation documents")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class, isMultiple = true)
  public String document_ids;

  public Boolean getHasDocument() {
    return StringUtils.isNotBlank(this.document_ids);
  }

  @StormColumn(orderNum = 180, useOnEdit = false)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  @StormJPA(value = "documentId", queryField="docView_lastDocument_id")
  public Long document_id;

  @StormColumn(orderNum = 190, useOnEdit = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "doc_workflowStep_colorClass_code")
    )
  )
  @StormLang(ru = "Шаг документа исполнения", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "documentWorkflowStepId", queryField="docView_lastDocument_workflowStep_id")
  public Long document_workflowStep_id;

  @StormColumn(orderNum = 195, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA(value = "waybill", queryField = "docView_lastDocument_waybill")
  public String waybill;

  @StormColumn(orderNum = 200, showOnTable = false)
  @StormLang(ru = "Задание", en = "Description")
  @StormJPA(value = "description", queryField="jcl_description")
  public String description;

  @StormColumn(orderNum = 210, useOnEdit = false)
  @StormLang(ru = "Комментарий адреса грузоотправителя", en = "Shipper address comment")
  @StormJPA(value = "shipperAddressComment", queryField="il_shipperAddress_comment")
  public String shipperAddressComment;

  @StormColumn(orderNum = 220, useOnEdit = false)
  @StormLang(ru = "Комментарий адреса грузополучателя", en = "Receiver address comment")
  @StormJPA(value = "receiverAddressComment", queryField="il_receiverAddress_comment")
  public String receiverAddressComment;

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

  @StormColumn(orderNum = 580, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!document_id', O.document_id).eqUnq('!logisticsorder_id', O.logisticsorder_id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(orderNum = 600, refreshFormOnChange = true)
  @StormLang(en = "Warehouse", ru = "Склад")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.shipper_id)" +
      ".eqUnq('!contractorAddress_id', O.shipperAddress_id)" +
      ".endBf")
  @StormJPA(value = "stockNodeId", queryField="jcl_stockNode_id")
  public Long stockNode_id;

  /* Служебные поля */
  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String doc_workflowStep_colorClass_code;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA(value = "jobComponentLogisticId", queryField="jcl_id")
  public Long jobComponentLogistic_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long primarydemand_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("bomLevel")
  public Integer bom_level = 2;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("parentJobComponent_id")
  public Long parent_jobcomponent_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("parentJobComponent_item_id")
  public Long parent_item_id;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "contractorNotification", queryField="jcl_contractorNotification")
  public Boolean contractorNotification = false;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "documentsReceived", queryField="jcl_documentsReceived")
  public Boolean documentsReceived = false;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "contractorContactId", queryField="jcl_contractorContact_id")
  public Long contractorContact_id;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "contractorEmailsIds", queryField="jcl_contractorEmails_ids")
  public String contractorEmails_ids;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "contractorPhonesIds", queryField="jcl_contractorPhones_ids")
  public String contractorPhones_ids;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "logisticsorderShipperId", queryField="jcl_jcLogView_logisticsorder_shipper_id")
  public Long logisticsorderShipper_id;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "logisticsorderReceiverId", queryField="jcl_jcLogView_logisticsorder_receiver_id")
  public Long logisticsorderReceiver_id;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "documentReceipt", queryField="jcl_documentReceipt")
  public String documentReceipt;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "dateDocumentReceipt", queryField="jcl_dateDocumentReceipt")
  public LocalDateTime dateDocumentReceipt;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "documentIssue", queryField="jcl_documentIssue")
  public String documentIssue;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "dateDocumentIssue", queryField="jcl_dateDocumentIssue")
  public LocalDateTime dateDocumentIssue;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "receiptDocuments", queryField="jcl_receiptDocuments")
  public Boolean receiptDocuments;

  @StormColumn(useOnTable = false)
  @StormJPA(value = "issueDocuments", queryField="jcl_issueDocuments")
  public Boolean issueDocuments;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA(value = "leverageType", queryField="il_serviceType_leverageType")
  public String leverageType;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA(value = "extensionType", queryField="jcl_extensionType")
  public String extensionType = JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE.name();

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA(value = "firstDocumentId", queryField="docView_firstDocument_id")
  public Long firstDocument_id;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public BigDecimal approvalTime;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean isStopped;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public LocalDateTime js_date_promised_end;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public LocalDateTime js_date_actual_start;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public LocalDateTime js_date_actual_end;

  /**
   * Обновить документ исполнения по данным из плеч.<br/>
   * Для исключения зацикливания, если обновление инициировано из самого документа.
   */
  @JsonIgnore
  public boolean updateDocument = false;


  public String getColoredStatus() {
    if (isExpiredApproval()) {
      return ColorClass.base_red.getCode();
    }
    return AbstractLeverageLog.getColoredStatus(this.status_id);
  }

  public boolean isExpiredApproval() {
    Status status = StormEntity.findByIDRO(Status.class, this.status_id);
    return status != null && status.is_approving &&
      this.approvalTime != null && this.date_approval_start != null &&
      LocalDateTime.now()
        .isAfter(this.date_approval_start.plusMinutes(this.approvalTime.multiply(BigDecimal.valueOf(60)).longValue()));
  }

  public static String getColoredStatus(Long leverageId) {
    return StormEntity.byIDRO(JobLeverage.class, leverageId).map(JobLeverage::getColoredStatus).orElse(null);
  }


  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    JobLeverage model = (JobLeverage) super.initRecord(copyFromId, usr, locale);
    IDataSource ds = Storm.getBean(IDataSource.class);
    ItemLogisticEntity il = ds.executeInCommonTransaction((em, l) -> em
        .createQuery("select il from JobComponentLogisticEntity e " +
          "join ItemLogisticEntity il on il.item = e.jobcomponent.item " +
          "where e.jobcomponent.bomLevel = 2 " +
          "  and e.extensionType = :type " +
          "  and e.jobcomponent.primarydemand.id = :pdId", ItemLogisticEntity.class)
        .setParameter("type", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
        .setParameter("pdId", model.primarydemand_id)
        .setMaxResults(1).getResultStream().findAny().orElse(null)
      , null);
    if (il != null) {
      model.shipper_id = il.getReceiver() != null ? il.getReceiver().getId() : null;
      model.shipperAddress_id = il.getReceiverAddress() != null ? il.getReceiverAddress().getId() : null;
    } else {
      LogisticsOrderEntity lo = ds.executeInCommonTransaction((em, l) -> em.find(LogisticsOrderEntity.class, model.primarydemand_id), null);
      if (lo != null) {
        model.shipper_id = lo.getShipper() != null ? lo.getShipper().getId() : null;
        model.shipperAddress_id = lo.getShipperAddress() != null ? lo.getShipperAddress().getId() : null;
        model.receiver_id = lo.getReceiver() != null ? lo.getReceiver().getId() : null;
        model.receiverAddress_id = lo.getReceiverAddress() != null ? lo.getReceiverAddress().getId() : null;
        if (lo.getRequestedDate() != null && lo.getDateReadyToShip() != null) {
          model.production_time = BigDecimal.valueOf(
            Math.ceil(ChronoUnit.MINUTES.between(lo.getDateReadyToShip(), lo.getRequestedDate()) / 60.0)
          );
        }
      }
    }
    return model;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    cols = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return cols;
    }
    Status status = Status.findByIDRO(Status.class, this.status_id);
    boolean disableEdit = status != null && (status.is_processing || status.is_completed);
    boolean disableEditSoft = status != null && status.is_completed;
    cols.forEach(mef -> {
        switch (mef.field_name) {
          case "date_due":
          case "production_time_edit":
            if (disableEditSoft) {
              mef.use_on_edit = false;
            }
            break;
          case "stockNode_id":
            mef.use_on_edit = !disableEdit && ServiceType.LEVERAGE_TYPE.STORING.name().equals(this.leverageType);
            break;
          default:
            if (disableEdit) {
              mef.use_on_edit = false;
            }
            break;
        }
      }
    );
    return cols;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    switch (fieldName) {
      case "shipper_id":
        this.shipperAddress_id = null;
        this.shipperContact_id = null;
        this.shipperEmails_ids = null;
        this.shipperPhones_ids = null;
        break;
      case "shipperContact_id":
        if (this.shipperContact_id == null) {
          this.shipperEmails_ids = null;
          this.shipperPhones_ids = null;
        } else {
          this.shipperEmails_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.shipperContact_id)).map(Object::toString).orElse(null);
          this.shipperPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.shipperContact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "receiver_id":
        this.receiverAddress_id = null;
        this.receiverContact_id = null;
        this.receiverEmails_ids = null;
        this.receiverPhones_ids = null;
        break;
      case "contractor_id":
        this.contract_id = null;
        break;
      case "contract_id":
        if (this.contract_id != null && this.contractor_id == null) {
          this.contractor_id = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ContractEntity.class, this.contract_id))
            .map(ContractEntity::getContractor).filter(Objects::nonNull)
            .map(EntityBase::getId).orElse(null), null);
        }
        break;
      case "serviceType_id":
        if (this.serviceType_id != null) {
          this.leverageType = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(ServiceTypeEntity.class, this.serviceType_id))
            .map(ServiceTypeEntity::getLeverageType).filter(Objects::nonNull)
            .map(Enum::name).orElse(null), null);
        }
        this.stockNode_id = null;
        break;
      case "stockNode_id":
        if (this.stockNode_id != null && ServiceType.LEVERAGE_TYPE.STORING.name().equals(this.leverageType) &&
          (this.shipper_id == null || this.shipperAddress_id == null || this.receiver_id == null || this.receiverAddress_id == null)) {
          WarehouseLog warehouse = StormEntity.findByIDRO(WarehouseLog.class, this.stockNode_id);
          if (warehouse != null) {
            this.shipper_id = ScmoTools.coalesce(this.shipper_id, (Long) warehouse.externalCols.get("contractor_id"));
            this.shipperAddress_id = ScmoTools.coalesce(this.shipperAddress_id, (Long) warehouse.externalCols.get("contractorAddress_id"));
            this.receiver_id = ScmoTools.coalesce(this.receiver_id, this.shipper_id, (Long) warehouse.externalCols.get("contractor_id"));
            this.receiverAddress_id = ScmoTools.coalesce(this.receiverAddress_id, this.shipperAddress_id, (Long) warehouse.externalCols.get("contractorAddress_id"));
          }
        }
        break;
    }
    if (ServiceType.LEVERAGE_TYPE.MULTIPURPOSE.name().equals(this.leverageType)) {
      cols.forEach(col -> {
        if (col.field_name.equals("description")) {
          col.use_on_create = true;
        }
      });
    }

    cols.forEach(col -> {
      switch (col.field_name) {
        case "shipperEmails_ids":
        case "shipperPhones_ids":
          col.use_on_edit = (this.shipperContact_id != null);
          break;
      }
    });
    return cols;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends JobComponentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }
    List<Long> pdIds = models.stream().map(m -> ((JobLeverage) m).primarydemand_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
    Map<Long, Integer> maxLevelMap = em
      .createQuery("select jc.primarydemand.id, max(jc.bomLevel) from JobComponentLogisticEntity e " +
        "join e.jobcomponent jc " +
        "where jc.primarydemand.id in (:pdIds) and jc.bomLevel is not null " +
        "  and e.extensionType = :extType " +
        "group by jc.primarydemand.id", Object[].class)
      .setParameter("pdIds", pdIds)
      .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
      .getResultStream()
      .collect(Collectors.toMap(o -> (Long) o[0], o -> (Integer) o[1]));

    List<Long> ids = entities.parallelStream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<LeverageDocumentPackageEntity>> pckMap = em
      .createQuery("select jc.id, e from LeverageDocumentLineEntity l " +
        "join l.jobComponentLogistic.jobcomponent jc " +
        "join LeverageDocumentPackageEntity e on e.document = l.document and e.logisticsOrder = jc.primarydemand " +
        "where jc.id in (:jcIds)", Object[].class)
      .setParameter("jcIds", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(o -> (Long) o[0],
        Collectors.mapping(o -> (LeverageDocumentPackageEntity) o[1], Collectors.toList())));

    for (StormEntity model : models) {
      JobLeverage m = (JobLeverage) model;
      m.next_jobcomponent_id = m.bom_level != null && m.bom_level > 2 ? m.parent_jobcomponent_id : null;
      if (m.bom_level != null && maxLevelMap.containsKey(m.primarydemand_id)) {
        m.index = maxLevelMap.get(m.primarydemand_id) - m.bom_level + 1;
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
    }
  }

  @Override
  public void entity2Model(JobComponentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);

    if (entity.getItem() != null) {
      ItemLogisticEntity itemLogistic = em
        .createQuery("select e from ItemLogisticEntity e " +
          "where e.item.id = :itemId", ItemLogisticEntity.class)
        .setParameter("itemId", entity.getItem().getId())
        .getResultStream().findAny().orElse(null);
      if (itemLogistic != null) {
        this.serviceType_id = itemLogistic.getServiceType() != null ? itemLogistic.getServiceType().getId() : null;
        this.leverageType = itemLogistic.getServiceType() != null ? itemLogistic.getServiceType().getLeverageType().name() : null;
        this.shipper_id = itemLogistic.getShipper() != null ? itemLogistic.getShipper().getId() : null;
        this.shipperAddress_id = itemLogistic.getShipperAddress() != null ? itemLogistic.getShipperAddress().getId() : null;
        this.shipperAddressComment = itemLogistic.getShipperAddress() != null ? itemLogistic.getShipperAddress().getComment() : null;
        this.shippingArea_id = itemLogistic.getShipperAddress() != null && itemLogistic.getShipperAddress().getArea() != null
          ? itemLogistic.getShipperAddress().getArea().getId() : null;
        this.receiver_id = itemLogistic.getReceiver() != null ? itemLogistic.getReceiver().getId() : null;
        this.receiverAddress_id = itemLogistic.getReceiverAddress() != null ? itemLogistic.getReceiverAddress().getId() : null;
        this.receiverAddressComment = itemLogistic.getReceiverAddress() != null ? itemLogistic.getReceiverAddress().getComment() : null;
        this.deliveryArea_id = itemLogistic.getReceiverAddress() != null && itemLogistic.getReceiverAddress().getArea() != null
          ? itemLogistic.getReceiverAddress().getArea().getId() : null;
      }
    }
    JobComponentLogisticEntity jcLogistic = em
      .createQuery("select e from JobComponentLogisticEntity e " +
        "where e.jobcomponent.id = :id", JobComponentLogisticEntity.class)
      .setParameter("id", entity.getId())
      .getResultStream().findAny().orElse(null);
    if (jcLogistic != null) {
      this.jobComponentLogistic_id = jcLogistic.getId();
      this.date_approval_start = jcLogistic.getDateApprovalStart();
      this.firstDocument_id = jcLogistic.getFirstDocument() != null ? jcLogistic.getFirstDocument().getId() : null;
      this.document_id = jcLogistic.getLastDocument() != null ? jcLogistic.getLastDocument().getId() : null;
      this.date_actual_start = jcLogistic.getLastDocument() != null ? jcLogistic.getLastDocument().getDateActualStart() : null;
      this.date_actual_end = jcLogistic.getLastDocument() != null ? jcLogistic.getLastDocument().getDateActualEnd() : null;
      this.document_workflowStep_id = jcLogistic.getLastDocument() != null && jcLogistic.getLastDocument().getWorkflowStep() != null
        ? jcLogistic.getLastDocument().getWorkflowStep().getId() : null;
      this.doc_workflowStep_colorClass_code = this.document_workflowStep_id != null && jcLogistic.getLastDocument().getWorkflowStep().getColorClass() != null
        ? jcLogistic.getLastDocument().getWorkflowStep().getColorClass().getCode() : null;
      this.document_ids = jcLogistic.getDocuments().parallelStream()
        .map(EntityBase::getId).map(Object::toString)
        .sorted().collect(Collectors.joining(LINKED_DELIM));
      this.waybill = jcLogistic.getLastDocument() != null ? jcLogistic.getLastDocument().getWaybill() : null;
      this.foreman_id = jcLogistic.getForeman() != null ? jcLogistic.getForeman().getId() : null;
      this.contractor_id = jcLogistic.getContractor() != null ? jcLogistic.getContractor().getId() : null;
      this.contract_id = jcLogistic.getContract() != null ? jcLogistic.getContract().getId() : null;
      this.transportationType_id = jcLogistic.getTransportationType() != null ? jcLogistic.getTransportationType().getId() : null;
      this.shipperContact_id = jcLogistic.getShipperContact() != null ? jcLogistic.getShipperContact().getId() : null;
      this.shipperEmails_ids = jcLogistic.getShipperEmails() != null
        ? jcLogistic.getShipperEmails().parallelStream()
        .map(EntityBase::getId).map(Object::toString)
        .sorted().collect(Collectors.joining(LINKED_DELIM))
        : STR_EMPTY;
      this.shipperPhones_ids = jcLogistic.getShipperPhones() != null
        ? jcLogistic.getShipperPhones().parallelStream()
        .map(EntityBase::getId).map(Object::toString)
        .sorted().collect(Collectors.joining(LINKED_DELIM))
        : STR_EMPTY;
      this.receiverContact_id = jcLogistic.getReceiverContact() != null ? jcLogistic.getReceiverContact().getId() : null;
      this.receiverEmails_ids = jcLogistic.getReceiverEmails() != null
        ? jcLogistic.getReceiverEmails().parallelStream()
        .map(EntityBase::getId).map(Object::toString)
        .sorted().collect(Collectors.joining(LINKED_DELIM))
        : STR_EMPTY;
      this.receiverPhones_ids = jcLogistic.getReceiverPhones() != null
        ? jcLogistic.getReceiverPhones().parallelStream()
        .map(EntityBase::getId).map(Object::toString)
        .sorted().collect(Collectors.joining(LINKED_DELIM))
        : STR_EMPTY;
      this.contractorContact_id = jcLogistic.getContractorContact() != null ? jcLogistic.getContractorContact().getId() : null;
      this.contractorNotification = jcLogistic.getContractorNotification();
      this.stockNode_id = jcLogistic.getStockNode() != null ? jcLogistic.getStockNode().getId() : null;
      this.documentsReceived = jcLogistic.getDocumentsReceived();
      this.receiptDocuments = jcLogistic.getReceiptDocuments();
      this.issueDocuments = jcLogistic.getIssueDocuments();
      this.documentReceipt = jcLogistic.getDocumentReceipt();
      this.dateDocumentReceipt = jcLogistic.getDateDocumentReceipt();
      this.documentIssue = jcLogistic.getDocumentIssue();
      this.dateDocumentIssue = jcLogistic.getDateDocumentIssue();
      this.description = jcLogistic.getDescription();
      this.logisticsorderShipper_id = jcLogistic.getLogisticsOrder() != null && jcLogistic.getLogisticsOrder().getShipper() != null
        ? jcLogistic.getLogisticsOrder().getShipper().getId() : null;
      this.logisticsorderReceiver_id = jcLogistic.getLogisticsOrder() != null && jcLogistic.getLogisticsOrder().getReceiver() != null
        ? jcLogistic.getLogisticsOrder().getReceiver().getId() : null;
    }
    if (entity.getJobSteps() != null && !entity.getJobSteps().isEmpty()) {
      this.status_id = entity.getJobSteps().get(0).getStatusId();
      this.isStopped = Optional.ofNullable(entity.getJobSteps().get(0).getStatus()).map(StatusEntity::getIsStopped).orElse(null);
      this.production_time = entity.getJobSteps().get(0).getProductionTime();
      this.production_time_edit = getProduction_time_edit();
      this.js_date_promised_end = entity.getJobSteps().get(0).getDatePromisedEnd();
      this.js_date_actual_start = entity.getJobSteps().get(0).getDateActualStart();
      this.js_date_actual_end = entity.getJobSteps().get(0).getDateActualEnd();
    }
    if (entity.getPrimarydemand() != null) {
      LogisticsOrderEntity lo = em.find(LogisticsOrderEntity.class, entity.getPrimarydemand().getId());
      if (lo != null) {
        this.approvalTime = lo.getLogisticsOrderType() != null ? lo.getLogisticsOrderType().getApprovalTime() : null;
      }
    }
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    colSearch = colSearch == null ? new Search() : colSearch;
    if (colSearch.getSearchElement("bom_level") == null) {
      colSearch.gt("bom_level", "1");
    }
    if (colSearch.getSearchElement("extensionType") == null) {
      colSearch.eqQuoted("extensionType", "LEVERAGE");
    }
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);
    meta.addJoin(ItemLogisticEntity.class, "il", new FieldExpression("il.item.id = {0}", "item_id"), "LEFT");
    meta.addJoin(JobComponentLogisticEntity.class, "jcl", new FieldExpression("jcl.jobcomponent.id = {0}", "id"), "LEFT");
    meta.addJoin(JobComponentLogisticDocViewEntity.class, "docView", new FieldExpression("docView.jobcomponent.id = {0}", "id"), "LEFT");
    return  meta;
  }

  @Override
  public StormResult validateAllBeforeSave(List<? extends StormEntity> models, UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
    // Могут одновременно изменять №пп у нескольких плеч. Номера могут быть от балды, важен порядок следования.
    // Поэтому для корректного сохранения установленного порядка надо учесть строки, которые не меняются.
    List<Long> ids = models.stream().map(StormEntity::getId).collect(Collectors.toList());
    Long primarydemandId = models.stream().map(m -> ((JobLeverage) m).primarydemand_id).findFirst().orElse(null); //д.б. только один primarydemand_id TODO убедиться, что это так
    if (primarydemandId == null) {
      return StormResult.dbError(StormResult.Action.SAVE, usr, isSilent, this.presentAsSingleString());
    }
    List<JobLeverage> oldLeverages = StormEntity.asList(JobLeverage.class, usr, "",
      new Search().eqUnquoted("primarydemand_id", primarydemandId).gt("bom_level", "1"));
    Integer minIndex = oldLeverages.stream()
      .filter(l -> l.status_id != null)
      .filter(l -> StormEntity.byIDRO(Status.class, l.status_id).filter(s -> s.is_processing || s.is_completed).isPresent())
      .map(l -> l.index).max(Integer::compareTo).orElse(0);
    Map<Long, Integer> indexMap = oldLeverages.stream().collect(Collectors.toMap(l -> l.id, l -> l.index)); //мап предыдущих значений №пп
    models.forEach(m -> {
      JobLeverage leverage = (JobLeverage) m;
      // Если изменили №пп, то он должен быть не меньше текущего минимального, для корректного расчета порядка следования плеч
      if (leverage.index != null && !Objects.equals(leverage.index, indexMap.get(m.id))) {
        leverage.index += minIndex;
      }
    });
    List<JobLeverage> otherLeverages = oldLeverages.stream().filter(l -> !ids.contains(l.id)).collect(Collectors.toList());
    List<JobLeverage> sortedLeverages = Stream.concat(models.stream().map(m -> (JobLeverage) m), otherLeverages.stream())
      .filter(l -> l.index != null)
      .sorted(Comparator.comparing(l -> ((JobLeverage) l).index)
        .thenComparing(l -> ((JobLeverage) l).index - ScmoTools.coalesce(indexMap.get(((JobLeverage) l).id), 0)))
      .collect(Collectors.toList());
    Collections.reverse(sortedLeverages);
    Long parentItemId = null;
    for (JobLeverage leverage : sortedLeverages) {
      leverage.parent_item_id = parentItemId;
      parentItemId = leverage.item_id;
    }
    return super.validateAllBeforeSave(models, usr, isSilent, contextWp);
  }


  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
    if (this.production_time_edit != null) {
      this.production_time = this.production_time_edit.multiply(BigDecimal.valueOf(24));
    }
    this.production_time = this.production_time != null ? this.production_time : BigDecimal.ZERO;

    if (this.isJustCreated) {
      boolean isStoring = StormEntity.byIDRO(ServiceType.class, this.serviceType_id)
        .filter(st -> ServiceType.LEVERAGE_TYPE.STORING.name().equals(st.leverageType))
        .isPresent();
      if (isStoring && this.contractor_id == null) {
        this.contractor_id = this.receiver_id;
      }
    } else {
      // Нередактируемых поля, которые изменились в refreshOnDataChange, сюда придут с исходными(старыми) значениями.
      // Поэтому поменяем их и здесь, чтобы не ковыряться в LoadInfo.rawData.
      JobLeverage dbLeverage = StormEntity.findByIDInNewTransRO(JobLeverage.class, this.id);
      if (dbLeverage != null && !Objects.equals(this.shipper_id, dbLeverage.shipper_id)) {
        this.shipperContact_id = null;
        this.shipperEmails_ids = null;
        this.shipperPhones_ids = null;
      }
      if (dbLeverage != null && !Objects.equals(this.receiver_id, dbLeverage.receiver_id)) {
        this.receiverContact_id = null;
        this.receiverEmails_ids = null;
        this.receiverPhones_ids = null;
      }
    }

    JobLeverageService jobLeverageService = getJobLeverageService();
    try {
      if (this.isJustCreated) {
        this.id = jobLeverageService.createLeverage(this, usr);
      } else {
        this.id = jobLeverageService.updateLeverage(this, usr);
      }
    } catch (Exception ex) {
      log.error(ex.getLocalizedMessage(), ex);
      return StormResult.validationError(usr, isSilent, ex);
    }

    try {
      if (ServiceType.LEVERAGE_TYPE.MULTIPURPOSE.name().equals(this.leverageType)) {
        Long oldForemanId = null;
        if (!this.isJustCreated) {
          oldForemanId = StormEntity.byIDInNewTransRO(JobLeverage.class, this.id)
            .map(l -> l.foreman_id).orElse(null);
        }
        if (!Objects.equals(oldForemanId, this.foreman_id)) {
          jobLeverageService.messageToForeman(this.id, oldForemanId, this.foreman_id, usr);
        }
      }
    } catch (Exception ex) {
      log.error(ex.getLocalizedMessage(), ex);
      if (usr != null) {
        usr.createMessage(UserMessageLevel.ERROR, ex.getLocalizedMessage());
      }
    }

    StormResult stormResult = StormResult.emptySuccess();
    if (usr != null) {
      stormResult.addSuccess(StormResult.Action.SAVE, usr, isSilent, this.presentAsSingleString());
    }
    return stormResult;
  }

  @Override
  public void beforeDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);
    // Плечо входит в ДИ
    if (this.jobComponentLogistic_id != null) {
      JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, this.jobComponentLogistic_id);
      if (jcl != null && jcl.getDocumentLines() != null && !jcl.getDocumentLines().isEmpty()) {
        throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
          ERR_DELETE_DOCUMENT_EXISTS, null));
      }
    }
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    JobLeverageService jobLeverageService = getJobLeverageService();
    try {
      UserBase usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
      jobLeverageService.deleteLeverage(this, usr);
    } catch (Exception ex) {
      throw new ApplicationException(ex.getLocalizedMessage(), ex);
    }
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    JobLeverageService jobLeverageService = getJobLeverageService();
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("serviceType_id")) {
      jobLeverageService.findAndAddMetaEntityRef(this.id, this.leverageType, refs, this.getClass().getSimpleName());
      return true;
    }
    if (mef.field_name.equals("document_id")) {
      documentService.findAndAddMetaEntityRefByLeverage(this.id, refs);
      return true;
    }
    return false;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    if (!Search.isEmpty(colSearch)) {
      if (usr != null) {
        Long pdId = colSearch.getSearchElementLongValue("!primarydemand_id");
        if (ScmoTools.isEmptyId(pdId)) {
          pdId = colSearch.getSearchElementLongValue("!logisticsorder_id");
        }
        if (ScmoTools.isEmptyId(pdId)) {
          Long id = colSearch.getSearchElementLongValue("!id");
          if (ScmoTools.isNotEmptyId(id)) {
            pdId = StormEntity.byIDRO(JobComponent.class, id).map(jc -> jc.primarydemand_id).orElse(null);
          }
        }
        if (ScmoTools.isNotEmptyId(pdId)) {
          IScmoSecurity scmoSecurityService = Storm.getBean(IScmoSecurity.class);
          boolean disableEdit = !scmoSecurityService.getDisabledByAuthConditions(LogisticsOrder.class, Arrays.asList(pdId), SecurityACLs.EDIT, usr.id).isEmpty();
          if (disableEdit) {
            entityConfigMeta.setDisableCreate(true);
            entityConfigMeta.setDisableEdit(true);
            entityConfigMeta.setDisableSave(true);
            entityConfigMeta.setDisableDelete(true);
            entityConfigMeta.setDisableCopy(true);
          }
        }
      }
    }
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
      new StormAction<JobLeverage>(
        SPLIT_LOGISTICS_ORDER_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), SPLIT_LOGISTICS_ORDER_ACTION))) {
        @Override
        protected ResponseEntity<?> execute(JobLeverage model, UserBase usr) {
          LogisticsOrderService loService = Storm.getBean(LogisticsOrderService.class);
          try {
            loService.splitLogisticsOrder(model.jobComponentLogistic_id, usr);
            loService.planningLogisticsOrder(model.id, usr);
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
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.logisticsorder_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!primarydemand_id");
      if (ScmoTools.isEmptyId(parentId)) {
        parentId = colSearch.getSearchElementLongValue("!logisticsorder_id");
      }
    }
    LogisticsOrder parent = StormEntity.findByID(LogisticsOrder.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

  @Override
  public Search getSearchByMainObjectId(Long id) {
    return new Search().eqUnquoted("!logisticsorder_id", id);
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(LogisticsOrder.class, this.logisticsorder_id);
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

  @JsonIgnore
  private static JobLeverageService getJobLeverageService() {
    return Storm.getBean(JobLeverageService.class);
  }

}
