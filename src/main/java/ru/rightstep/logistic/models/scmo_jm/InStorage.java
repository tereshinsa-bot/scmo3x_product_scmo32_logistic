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
import com.fasterxml.jackson.databind.JsonNode;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.mlm.StorageConditionEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.models.scmo_jm.InStorage.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.STORING;
import static ru.rightstep.logistic.models.scmo_jm.StoringLogConf.*;

@StormFieldGroupDef(fieldGroupName = RECEIPT_ISSUE, ru = "Приемка/Отгрузка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Хранитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = INITIAL_DATA, ru = "Исходные данные", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CONTRACTOR, ru = "Хранитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP1, ru = "Группа1", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP2, ru = "Группа2", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP3, ru = "Группа3", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1009, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP4, ru = "Группа4", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1010, collapsable = false, headerless = true)
@StormLang(ru = "Журнал Хранения", en = "Storing log")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true)
@StormSmartPack(shortPackRef = true)
public class InStorage extends AbstractLeverageLog {

  public static final String RECEIPT_ISSUE = "Receipt/Issue";
  public static final String EXECUTOR = "Executor";
  public static final String DATES = "Dates";
  public static final String INITIAL_DATA = "Initial data";
  public static final String CONTRACTOR = "Contractor";
  public static final String GROUP1 = "Group1";
  public static final String GROUP2 = "Group2";
  public static final String GROUP3 = "Group3";
  public static final String GROUP4 = "Group4";

  @StormColumn(orderNum = 90, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Транспорт", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, forceShortPack = true)
  public Long transportationDocument_id;

  @StormColumn(orderNum = 100, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Статус транспорта", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, forceShortPack = true)
  public Long transportationDocument_workflowStep_id;

  @StormColumn(orderNum = 101, useOnEdit = false)
  @StormLang(ru = "Документ исполнения поступления на СВХ", en = "Receipt to warehouse document")
  @StormEntityRef(lazyLinkTo = StoringDocument.class, forceShortPack = true)
  @StormJPA(value = "stDocId", queryField = "docView_storingDocument_id")
  public Long storingDocument_id;

  @StormColumn(orderNum = 102, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения поступления", en = "Receipt to warehouse document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, forceShortPack = true)
  @StormJPA(value = "stDocWorkflowStepId", queryField = "docView_storingDocument_workflowStep_id")
  public Long storingDocument_workflowStep_id;

  @StormColumn(orderNum = 103, useOnEdit = false)
  @StormLang(ru = "Документ исполнения отгрузки с СВХ", en = "Shipment from warehouse document")
  @StormEntityRef(lazyLinkTo = ShipmentDocument.class, forceShortPack = true)
  @StormJPA(value = "shDocId", queryField = "docView_shipmentDocument_id")
  public Long shipmentDocument_id;

  @StormColumn(orderNum = 104, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения отгрузки", en = "Shipment from warehouse document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class, forceShortPack = true)
  @StormJPA(value = "shDocWorkflowStepId", queryField = "docView_shipmentDocument_workflowStep_id")
  public Long shipmentDocument_workflowStep_id;

  @StormColumn(orderNum = 105, useOnEdit = false)
  @StormLang(ru = "ДИ транспортировки поступления", en = "Parent of receipt to warehouse document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, forceShortPack = true)
  @StormJPA(value = "stDocParentDocumentId", queryField = "docView_storingDocument_parentDocument_id")
  public Long parentStoringDocument_id;

  @StormColumn(orderNum = 106, useOnEdit = false)
  @StormLang(ru = "ДИ транспортировки отгрузки", en = "Parent of shipment from warehouse document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, forceShortPack = true)
  @StormJPA(value = "shDocParentDocumentId", queryField = "docView_shipmentDocument_parentDocument_id")
  public Long parentShipmentDocument_id;

  @StormColumn(orderNum = 910, useOnEdit = false, isPersisted = false,
    widgetParms = @StormWidgetParams(
      colorClassConfig = @StormColorClass(colorClassGetter = "coloredStoragePeriod")
    ))
  @StormLang(ru = "Срок хранения груза", en = "Storage period")
  public Integer storagePeriod;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String coloredStoragePeriod;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Boolean overdue = false; //Просроченные

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long logisticsorder_parentPrimaryDemand_id;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "auditlog":
      case "packages":
      case "comments":
      case "transportationDocument_id":
      case "transportationDocument_workflowStep_id":
      case "storingDocument_id":
      case "storingDocument_workflowStep_id":
      case "shipmentDocument_id":
      case "shipmentDocument_workflowStep_id":
      case "parentStoringDocument_id":
      case "parentShipmentDocument_id":
      case "customer_mlmnode_id":
      case "storagePeriod":
        break;
      case "services":
        mef.use_on_table = false;
        break;
      case "logisticsorder_id":
        mef.order_num = 10;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        break;
      case "dateReceive":
        mef.order_num = 20;
        mef.show_on_detail = true;
        break;
      case "shipmentName":
        mef.order_num = 30;
        break;
      case "logisticsOrderType_id":
        mef.order_num = 40;
        break;
      case "issueDocuments":
        mef.order_num = 50;
        break;
      case "leverage_num":
        mef.order_num = 60;
        break;
      case "created_at":
        mef.order_num = 70;
        mef.columnNameRU = "Дата плеча";
        break;
      case "status_id":
        mef.order_num = 80;
        break;
      case "stockNode_id":
        mef.order_num = 120;
        mef.show_on_table = true;
        break;
      case "dateStart":
        mef.order_num = 150;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата приемки (план)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateCalcStart":
        mef.order_num = 160;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата приемки (расчет)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateActualStart":
        mef.order_num = 170;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата приемки (факт)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateDue":
        mef.order_num = 180;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата отгрузки (план)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateCalcEnd":
        mef.order_num = 190;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата отгрузки (расчет)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateActualEnd":
        mef.order_num = 200;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата отгрузки (факт)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "documentIssue":
        mef.order_num = 210;
        mef.show_on_table = false;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateDocumentIssue":
        mef.order_num = 220;
        mef.show_on_table = false;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foreman_id":
        mef.order_num = 230;
        mef.show_on_table = false;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 240;
        mef.show_on_table = false;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foremanEmail":
        mef.order_num = 250;
        mef.show_on_table = false;
        mef.columnNameRU = "E-mail ответственного";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foremanPhone":
        mef.order_num = 260;
        mef.show_on_table = false;
        mef.columnNameRU = "Телефон ответственного";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "shipper_id":
        mef.order_num = 270;
        mef.columnNameRU = "Хранитель";
        break;
      case "shipperAddress_id":
        mef.order_num = 280;
        mef.columnNameRU = "Адрес хранения";
        break;
      case "contractor_id":
        mef.order_num = 310;
        mef.columnNameRU = "Контрагент";
        mef.group_name = EXECUTOR;
        break;
      case "contract_id":
        mef.order_num = 320;
        mef.show_on_table = true;
        mef.group_name = EXECUTOR;
        break;
      case "contractorContact_id":
        mef.order_num = 330;
        mef.columnNameRU = "Контакт";
        mef.group_name = EXECUTOR;
        break;
      case "contractorEmails_ids":
        mef.order_num = 340;
        mef.columnNameRU = "E-mail исполнителя";
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhones_ids":
        mef.order_num = 350;
        mef.columnNameRU = "Телефон исполнителя";
        mef.group_name = EXECUTOR;
        break;
      default:
        mef.show_on_table = false;
        mef.show_on_detail = false;
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    mefs.forEach(mef -> {
      switch (mef.field_name) {
        case "shipperContact_id":
        case "shipperEmails_ids":
        case "shipperPhones_ids":
        case "receiverContact_id":
        case "receiverEmails_ids":
        case "receiverPhones_ids":
          mef.use_on_edit = false;
          break;
      }
    });
    return mefs;
  }

  @JsonIgnore
  private LocalDate getLocalDateFrom(LocalDateTime dateFrom) {
    return dateFrom == null ? LocalDate.MIN : dateFrom.toLocalDate();
  }

  @JsonIgnore
  private LocalDate getLocalDateTo(LocalDateTime dateTo) {
    return dateTo == null ? LocalDate.MAX : dateTo.toLocalDate();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }

    List<Long> stockNodeIds = entities.parallelStream()
      .filter(v -> v.getJobComponentLogistic() != null && v.getJobComponentLogistic().getStockNode() != null)
      .map(v -> v.getJobComponentLogistic().getStockNode())
      .map(EntityBase::getId).distinct().collect(Collectors.toList());
    String query = "select e from StorageConditionEntity e where e.stockNode.id in (:ids)";
    Map<Long, List<StorageConditionEntity>> storageConditionMap = JPAHelper
      .splitInSelect(StorageConditionEntity.class, query, "ids", stockNodeIds, Short.MAX_VALUE, null, null, em)
      .stream().collect(Collectors.groupingBy(e -> e.getStockNode().getId()));

    List<Long> parentLoIds = entities.parallelStream()
      .filter(v
        -> v.getIsFirstLeverage()
        && v.getLogisticsorder() != null && v.getLogisticsorder().getParentPrimaryDemand() != null)
      .map(v -> v.getLogisticsorder().getParentPrimaryDemand().getId())
      .distinct().collect(Collectors.toList());
    query = "select e from TransportationLogViewEntity e " +
      "left join fetch e.jobComponentLogistic jcl " +
      "left join fetch jcl.documentLines lines " +
      "left join fetch lines.document " +
      "where e.logisticsorder.id in (:ids) " +
      "  and jcl.extensionType = :jclType " +
      "  and e.itemLogistic.serviceType.leverageType = :sType " +
      "  and e.isFinalLeverage = true";
    Map<String, Object> parms = new HashMap<>();
    parms.put("jclType", LEVERAGE);
    parms.put("sType", STORING);
    Map<Long, List<TransportationLogViewEntity>> parentLeverageMap = JPAHelper
      .splitInSelect(TransportationLogViewEntity.class, query, "ids", parentLoIds, Short.MAX_VALUE, parms, null, em)
      .stream().collect(Collectors.groupingBy(e -> e.getLogisticsorder().getId()));

    for (StormEntity model : models) {
      InStorage m = (InStorage) model;
      LocalDate dateStart = null;
      if (m.dateActualStart != null && !m.isFirstLeverage) {
        dateStart = m.dateActualStart.toLocalDate();
      } else if (m.isFirstLeverage && m.logisticsorder_parentPrimaryDemand_id != null &&
        parentLeverageMap.containsKey(m.logisticsorder_parentPrimaryDemand_id)) {
        LeverageDocumentEntity stDoc = parentLeverageMap.get(m.logisticsorder_parentPrimaryDemand_id).get(0).getStoringDocument();
        if (stDoc != null && stDoc.getDateActualStart() != null) {
          dateStart = stDoc.getDateActualStart().toLocalDate();
        }
      }
      if (dateStart != null) {
        LocalDate dateEnd = m.dateActualEnd != null ? m.dateActualEnd.toLocalDate() : LocalDate.now();
        m.storagePeriod = Math.toIntExact(ChronoUnit.DAYS.between(dateStart, dateEnd) + 1);
        Integer standardDays = 0;
        if (storageConditionMap.containsKey(m.stockNode_id)) {
          standardDays = storageConditionMap.get(m.stockNode_id).stream()
            .filter(sc
              -> !getLocalDateFrom(sc.getDateFrom()).isAfter(dateEnd)
              && !getLocalDateTo(sc.getDateTo()).isBefore(dateEnd))
            .map(StorageConditionEntity::getStandardDays)
            .findAny().orElse(0);
        }
        m.overdue = m.storagePeriod > standardDays;
        m.coloredStoragePeriod = m.overdue ? ColorClass.base_red.getCode() : "";
      }
    }
  }

  @Override
  protected void fillModelFromDocView(JobComponentLogisticDocViewEntity docView) {
    super.fillModelFromDocView(docView);
    if (docView != null) {
      this.storingDocument_id = docView.getStoringDocument() != null ? docView.getStoringDocument().getId() : null;
      this.shipmentDocument_id = docView.getShipmentDocument() != null ? docView.getShipmentDocument().getId() : null;
      this.storingDocument_workflowStep_id = docView.getStoringDocument() != null && docView.getStoringDocument().getWorkflowStep() != null
        ? docView.getStoringDocument().getWorkflowStep().getId() : null;
      this.shipmentDocument_workflowStep_id = docView.getShipmentDocument() != null && docView.getShipmentDocument().getWorkflowStep() != null
        ? docView.getShipmentDocument().getWorkflowStep().getId() : null;
      this.parentStoringDocument_id = docView.getStoringDocument() != null && docView.getStoringDocument().getParentDocument() != null
        ? docView.getStoringDocument().getParentDocument().getId() : null;
      this.parentShipmentDocument_id = docView.getShipmentDocument() != null && docView.getShipmentDocument().getParentDocument() != null
        ? docView.getShipmentDocument().getParentDocument().getId() : null;
    }
  }

  @Override
  public JsonNode getPackagesContext() {
    Long userId = Security.getInstance().getCurrentUserId();
    UserBase usr = UserBase.findByIDInNewTrans(UserBase.class, userId);
    MetaEntityField mef = this.getEntityColumns(usr).stream()
      .filter(m -> m.field_name.equals("packages")).findAny().orElse(null);
    StormWidgetParamsMeta.Contexts context = new StormWidgetParamsMeta.Contexts().assignLookupMef(mef);
    context.assignContext(LogisticsOrderPackages.CONTEXT_MODE, LogisticsOrderPackages.DISABLE_EDIT);
    return JsonHelper.objectToJsonNode(context.getContext());
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);

    colSearch.eqUnquoted("leverageType", ServiceType.LEVERAGE_TYPE.STORING.name());

    SearchElement seStatusMode = colSearch.getSearchElement("!status_mode");
    String statusMode = (seStatusMode == null) ? StoringLogConf.STATUS_MODE.ALL.name() : seStatusMode.readFilterValFS(StoringLogConf.class);
    if (StoringLogConf.STATUS_MODE.OVERDUE_ACTIVE.name().equals(statusMode)) {
      colSearch
        .eqUnquoted("dateActualEnd", null)
        .eqUnquoted("overdue", true);
    }
    return colSearch;
    // Остальные фильтры см. в createJPAQueryMeta
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    boolean ret = super.overrideMetaEntityRefs(mef, refs);
    if (mef == null || mef.field_name == null) {
      return ret;
    }
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    switch (mef.field_name) {
      case "storingDocument_id":
        documentService.findAndAddMetaEntityRef(this.storingDocument_id, null, refs);
        return true;
      case "shipmentDocument_id":
        documentService.findAndAddMetaEntityRef(this.shipmentDocument_id, null, refs);
        return true;
      default:
        return ret;
    }
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    QueryMeta meta = super.createJPAQueryMeta(colSearch, orderBy);

    if (colSearch != null) {
      SearchElement se = colSearch.getSearchElement("!status_mode");
      String statusMode = (se == null) ? STATUS_MODE.ALL.name() : se.readFilterValFS(StoringLogConf.class);
      if (Arrays.asList(STATUS_MODE.TO_LAUNCH.name(), STATUS_MODE.OVERDUE_ACTIVE.name()).contains(statusMode)) { //Активные плечи
        List<FilterExpression> filters = new ArrayList<>();
        // Плечи с заполненным значением ДИ поступления и пустым значением ДИ отгрузки,
        // если у Заявки нет дочерних неаннулированных заявок с первым плечом Хранение
        filters.add(
          FilterExpression.and(
            FilterExpression.isNotNull("docView_storingDocument"),
            FilterExpression.isNull("docView_shipmentDocument"),
            FilterExpression.free(new FieldExpression("not exists (select 1 from TransportationLogViewEntity v " +
              "join v.logisticsorder lo " +
              "join v.itemLogistic il " +
              "where v.isFirstLeverage = true " +
              "  and v.jobComponentLogistic.extensionType = :jclType " +
              "  and il.serviceType.leverageType = :sType " +
              "  and lo.parentPrimaryDemand.id = {0} and lo.isArchive = false) ", "logisticsorder_id"))
          ));
        // Последнее выполняемое плечо Хранения родительской заявки,
        // если у Заявки есть дочерние неаннулированные заявки с первым плечом Хранение,
        // и хотя бы у одного из этих (дочерних) плеч статус не равен Выполнено
        filters.add(
          FilterExpression.and(
            FilterExpression.eq("isFinalLeverage", true),
            FilterExpression.free(new FieldExpression("exists (select 1 from TransportationLogViewEntity v " +
              "join v.logisticsorder lo " +
              "join v.itemLogistic il " +
              "join v.firstJobstep js " +
              "join js.status s " +
              "where v.isFirstLeverage = true " +
              "  and v.jobComponentLogistic.extensionType = :jclType " +
              "  and il.serviceType.leverageType = :sType " +
              "  and lo.parentPrimaryDemand.id = {0} and lo.isArchive = false" +
              "  and s.isCompleted = false) ", "logisticsorder_id"))
          ));
        // Первое плечо Хранения, со статусом не равным Выполнено, в дочерней заявке
        filters.add(
          FilterExpression.and(
            FilterExpression.eq("isFirstLeverage", true),
            FilterExpression.eq("firstJobstep_status_isCompleted", false),
            FilterExpression.isNotNull("logisticsorder_parentPrimaryDemand_id")
          ));

        meta.attachFilterAnd(FilterExpression.or(filters));
        meta.putBindingParms("jclType", LEVERAGE);
        meta.putBindingParms("sType", STORING);
      }
    }
    return meta;
  }

}
