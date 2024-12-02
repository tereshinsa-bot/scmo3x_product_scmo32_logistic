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

import com.google.common.collect.Lists;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.data.util.Pair;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.StoringDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.StoringLogConf;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

/** Документы исполнения хранения */
@StormFieldGroupDef(fieldGroupName = RECEIPT, ru = "Приемка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Особые условия", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = INITIAL_DATA, ru = "Исходные данные", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CONTRACTOR, ru = "Хранитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP1, ru = "Группа1", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP2, ru = "Группа2", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP3, ru = "Группа3", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1009, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP4, ru = "Группа4", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1010, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Документ исполнения поступления на СВХ", en = "Receipt to warehouse document")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true)
@StormSmartPack(shortPackRef = true)
public class StoringDocument extends LeverageDocument {

  public static final String RECEIPT = "Receipt";
  public static final String EXECUTOR = "Executor";
  public static final String SHIPMENT_INFORMATION = "Special requirements";
  public static final String DATES = "Dates";
  public static final String INITIAL_DATA = "Initial data";
  public static final String CONTRACTOR = "Contractor";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";
  public static final String GROUP1 = "Group1";
  public static final String GROUP2 = "Group2";
  public static final String GROUP3 = "Group3";
  public static final String GROUP4 = "Group4";

  public static final String CONSOLIDATE_DOCUMENTS_ACTION = "consolidateDocuments";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION), "Консолидировать", "Consolidate documents");
  }


  @StormColumn(orderNum = 90, showOnTable = false)
  @StormLang(ru = "Документы на хранение", en = "Storage documents")
  public Boolean receiptDocuments = false;

  @StormColumn(orderNum = 95, useOnEdit = false)
  @StormLang(ru = "Номер поручения экспедитора", en = "Contractor order number")
  @StormJPA("parentDocument_contractorOrderNumber")
  public String parentContractorOrderNumber;

  @StormColumn(orderNum = 96, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA("parentDocument_waybill")
  public String parentWaybill;

/*TODO Удалить после тестирования #16491
  @StormColumn(orderNum = 100, showOnTable = false)
  @StormLang(ru = "Документы на выдачу", en = "Issue documents")
  public Boolean issueDocuments;
*/

  @StormColumn(orderNum = 170)
  @StormLang(ru = "Акт приема, №", en = "Receipt document")
  @StormFieldGroup(fieldGroupName = RECEIPT)
  public String documentReceipt;

  @StormColumn(orderNum = 180)
  @StormLang(ru = "Дата Акта приема", en = "Receipt document date")
  @StormFieldGroup(fieldGroupName = RECEIPT)
  public LocalDateTime dateDocumentReceipt;

/*TODO Удалить после тестирования #16491
  @StormColumn(orderNum = 190)
  @StormLang(ru = "Акт выдачи, №", en = "Issue document")
  @StormFieldGroup(fieldGroupName = RECEIPT_ISSUE)
  public String documentIssue;

  @StormColumn(orderNum = 200)
  @StormLang(ru = "Дата Акта выдачи", en = "Issue document date")
  @StormFieldGroup(fieldGroupName = RECEIPT_ISSUE)
  public LocalDateTime dateDocumentIssue;
*/

  @StormColumn(orderNum = 790, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Площадь хранения (м2)", en = "Storing area (m2)")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal storingArea;

  @StormColumn(orderNum = 950, useOnEdit = false)
  @StormLang(ru = "ТЭК", en = "Parent contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  @StormJPA(value = "parentContractor_id",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {"parentDocument_contractor_id", "parentDocument_foreman_mlmNode_view_site_contractor_id"}))
  public Long parentContractor_id;

  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = {
        @StormEntityRef(
          lazyLinkTo = StoringDocumentLine.class,
          backFilterJS = "bf().eqUnq('!document_id', O.id).endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = LINES)
  @StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
  public String lines;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(
        context = @StormContextItem(
          key = LeverageDocumentPackage.CONTEXT_MODE, value = LeverageDocumentPackage.STORING)),
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentPackage.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long warehouse_site_id;





  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "logisticsordertype_id":
      case "logisticsorder_numbers":
      case "logisticsorder_datereceive":
      case "logisticsorder_shipments":
      case "receiptDocuments":
/*TODO Удалить после тестирования #16491
      case "issueDocuments":
*/
      case "prevStatus_id":
      case "description":
      case "storingArea":
      case "parentContractor_id":
        break;
      case "str_code":
      	mef.TBDprefix = "'П_'";
      	mef.TBDsubkey = "'" + DOCUMENT_TYPE.ST.name() + "'";
      	break;
      case "workflowStep_id":
        mef.show_on_detail = false;
        break;
      case "created_at":
        mef.order_num = 20;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "Дата создания";
        break;
      case "shipper_id":
        mef.order_num = 70;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Хранитель";
        break;
      case "shipperAddress_id":
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Адрес";
        break;
      case "stockNode_id":
        mef.order_num = 80;
        mef.back_filter_js = "bf()" +
          ".eqUnq('!contractor_id', O.contractor_id)" +
          ".eqUnq('!site_id', O.warehouse_site_id)" +
          ".endBf";
        break;
      case "dateStart":
        mef.order_num = 110;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "Дата приемки (план)";
        mef.group_name = RECEIPT;
        break;
      case "dateCalcStart":
        mef.order_num = 120;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Дата приемки (расчет)";
        mef.group_name = RECEIPT;
        break;
      case "dateActualStart":
        mef.order_num = 130;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Дата приемки (факт)";
        mef.group_name = RECEIPT;
        break;
      case "dateDue":
        mef.order_num = 140;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Дата отгрузки (план)";
        mef.group_name = RECEIPT;
        break;
      case "dateCalcEnd":
        mef.order_num = 150;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Дата отгрузки (расчет)";
        mef.group_name = RECEIPT;
        break;
      case "dateActualEnd":
        mef.order_num = 160;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.columnNameRU = "Дата отгрузки (факт)";
        mef.group_name = RECEIPT;
        break;
      case "documentReceipt":
      case "dateDocumentReceipt":
      case "documentIssue":
      case "dateDocumentIssue":
        mef.group_name = RECEIPT;
        break;
      case "foreman_id":
        mef.order_num = 210;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.group_name = RECEIPT;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 220;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.group_name = RECEIPT;
        break;
      case "foremanEmail":
        mef.order_num = 230;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.group_name = RECEIPT;
        break;
      case "foremanPhone":
        mef.order_num = 240;
        mef.show_on_table = false;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.group_name = RECEIPT;
        break;
      case "contractor_id":
        mef.order_num = 250;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.columnNameRU = "Контрагент";
        mef.group_name = EXECUTOR;
        break;
      case "contract_id":
        mef.order_num = 260;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "Договор";
        mef.group_name = EXECUTOR;
        break;
      case "contractorContact_id":
        mef.order_num = 270;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.columnNameRU = "Контакт";
        mef.group_name = EXECUTOR;
        break;
      case "contractorEmails_ids":
        mef.order_num = 280;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhones_ids":
        mef.order_num = 290;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = EXECUTOR;
        break;
      case "hazard_class_ids":
        mef.order_num = 700;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "number_stacking_tiers":
        mef.order_num = 710;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "fragile":
        mef.order_num = 720;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "prone_to_broke":
        mef.order_num = 730;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "do_not_tilt":
        mef.order_num = 740;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "temperature_min":
        mef.order_num = 750;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "temperature_max":
        mef.order_num = 760;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "logisticsorder_packages_volum":
        mef.order_num = 770;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "number_of_packages":
        mef.order_num = 780;
        mef.group_name = SHIPMENT_INFORMATION;
        mef.use_on_edit = false;
        break;
      case "amount_basic_currency":
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);

    if (ScmoTools.isNotEmptyId(entId)) {
      mefs.forEach(col -> {
        switch (col.field_name) {
          case "driverContact_id":
          case "driverPhones_ids":
          case "transportfleet_id":
            if (this.id != null && this.contractor_id != null) {
              Boolean selfdelivery = ds.executeInCommonTransaction((em, l) -> Optional
                .ofNullable(em.find(LeverageDocumentEntity.class, this.id))
                .map(LeverageDocumentEntity::getParentDocument).filter(Objects::nonNull)
                .map(LeverageDocumentEntity::getTransportationType).filter(Objects::nonNull)
                .filter(tt -> TRUE.equals(tt.getSelfdelivery())).isPresent(), null);
              col.use_on_edit = col.use_on_edit && selfdelivery;
            }
            break;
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
      case "contractor_id":
      case "foreman_id":
        this.warehouse_site_id = this.contractor_id != null || this.foreman_id == null ? null :
          ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(EmployeeEntity.class, this.foreman_id))
            .map(EmployeeEntity::getMlmNode).filter(Objects::nonNull)
            .map(MlmNodeEntity::getSite).filter(Objects::nonNull)
            .map(EntityBase::getId).orElse(null), null);
        break;
    }
    return cols;
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);

    SearchElement seStatusMode = colSearch.deleteSearchElement("!status_mode");
    String statusMode = (seStatusMode == null) ? StoringLogConf.STATUS_MODE.ALL.name() : seStatusMode.readFilterValFS(StoringLogConf.class);
    if (StoringLogConf.STATUS_MODE.TO_LAUNCH.name().equals(statusMode)) {
      List<Status> statuses = StormEntity.asList(Status.class);
      List<Long> docStatuses = statuses.stream().filter(s -> s.is_approved).map(StormEntity::getId).collect(Collectors.toList());
      colSearch
        .in("status_id", docStatuses);
    }
    return colSearch;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());

    Map<Long, Long> foremanSiteMap = entities.stream()
      .map(e -> (StoringDocumentEntity) e)
      .filter(doc -> doc.getForeman() != null &&
        doc.getForeman().getMlmNode() != null && doc.getForeman().getMlmNode().getSite() != null)
      .collect(Collectors.toMap(EntityBase::getId, doc -> doc.getForeman().getMlmNode().getSite().getId(), (f, s) -> f));

    Map<Long, Long> parentContractorMap = entities.stream()
      .map(LeverageDocumentEntity::getParentDocument).filter(Objects::nonNull)
      .distinct()
      .map(doc -> {
        if (doc.getContractor() != null) {
          return Pair.of(doc.getId(), doc.getContractor().getId());
        } else if (doc.getForeman() != null && doc.getForeman().getMlmNode() != null &&
          doc.getForeman().getMlmNode().getSite() != null && doc.getForeman().getMlmNode().getSite().getContractor() != null) {
          return Pair.of(doc.getId(), doc.getForeman().getMlmNode().getSite().getContractor().getId());
        }
        return null;
      }).filter(Objects::nonNull)
      .collect(Collectors.toMap(Pair::getFirst, Pair::getSecond, (f, s) -> f));

    // Суммовые данные по тарным местам
    Map<Long, List<Object[]>> mapPackages = em
      .createQuery("select " +
        "  e.document.id, " +
        "  sum(coalesce(e.dimLength,0) * coalesce(e.dimWidth,0) * coalesce(e.dimHeight,0) / 1000000000), " /* Объем (из мм3 переводим в м3) */ +
        "  sum(coalesce(e.dimLength,0) * coalesce(e.dimWidth,0) / 1000000), " /* Площадь хранения (м2) */ +
        "  count(e)" +
        "from LeverageDocumentPackageEntity e " +
        "where e.document.id in (:ids) " +
        "group by e.document.id", Object[].class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy((o) -> (Long) o[0]));

    Map<Long, BigDecimal> amountMap = invoiceService.getSumAmountBasicCurrencyByDocument(ids, systemParams.currency_id);
//    Map<Long, BigDecimal> amountMap = StormEntity.asStream(StoringDocumentLine.class, null, "",
//        new Search().in("document_id", ids))
//      .filter(line -> line.amount_basic_currency != null)
//      .collect(Collectors.groupingBy(line -> line.document_id,
//        Collectors.reducing(BigDecimal.ZERO, line -> line.amount_basic_currency, BigDecimal::add)));

    for (Object m : models) {
      StoringDocument model = (StoringDocument) m;
      if (model.contractor_id == null && foremanSiteMap.containsKey(model.id)) {
        model.warehouse_site_id = foremanSiteMap.get(model.id);
      }

      StoringDocumentEntity entity = em.find(StoringDocumentEntity.class, model.id);
      List<JobComponentLogisticEntity> leverages = entity.getLeverages();
      if (!entity.getLines().isEmpty()) {

////        model.amount_basic_currency = model.lstStoringDocumentLine().stream()
////          .map(l -> l.amount_basic_currency).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.amount_basic_currency = amountMap.get(model.id);
        if (model.parentDocument_id != null) {
          model.parentContractor_id = parentContractorMap.get(model.parentDocument_id);
        }

        List<LogisticsOrderEntity> logisticsOrders = leverages.stream()
            .map(JobComponentLogisticEntity::getLogisticsOrder).filter(Objects::nonNull).collect(Collectors.toList());

        List<Long> listHazardClassIds = new ArrayList<Long>();
        Integer numberStackingTiers = null;
        boolean hasFragile = false;
        boolean proneToBroke = false;
        boolean doNotTilt = false;
        BigDecimal temperatureMin = null;
        BigDecimal temperatureMax = null;

        for (LogisticsOrderEntity enLogisticsOrder : logisticsOrders) {

          if (enLogisticsOrder.getHazardClass() != null && !listHazardClassIds.contains(enLogisticsOrder.getHazardClass().getId())) {
            listHazardClassIds.add(enLogisticsOrder.getHazardClass().getId());
          }

          // Расчет взят из TransportationDocument m.number_stacking_tiers
          if (enLogisticsOrder.getNumberStackingTiers() != null) {
            if (numberStackingTiers == null || numberStackingTiers.compareTo(enLogisticsOrder.getNumberStackingTiers()) > 0) {
              numberStackingTiers = enLogisticsOrder.getNumberStackingTiers();
            }
          }

          if (!hasFragile && enLogisticsOrder.getFragile() != null && enLogisticsOrder.getFragile()) {
            hasFragile = true;
          }

          if (!proneToBroke && enLogisticsOrder.getProneToBroke() != null && enLogisticsOrder.getProneToBroke()) {
            proneToBroke = true;
          }

          if (!doNotTilt && enLogisticsOrder.getDoNotTilt() != null && enLogisticsOrder.getDoNotTilt()) {
            doNotTilt = true;
          }

          // Расчет взят из TransportationDocument m.temperature_min
          if (enLogisticsOrder.getTemperatureMin() != null) {
            if (temperatureMin == null || enLogisticsOrder.getTemperatureMin().compareTo(temperatureMin) > 0) {
              temperatureMin = enLogisticsOrder.getTemperatureMin();
            }
          }

          // Расчет взят из TransportationDocument m.temperature_max
          if (enLogisticsOrder.getTemperatureMax() != null) {
            if (temperatureMax == null || temperatureMax.compareTo(enLogisticsOrder.getTemperatureMax()) > 0) {
              temperatureMax = enLogisticsOrder.getTemperatureMax();
            }
          }

        }
        model.hazard_class_ids = listHazardClassIds
            .stream()
            .map(id -> id.toString())
            .collect(Collectors.joining(STR_COMMA))
            ;
        model.number_stacking_tiers = numberStackingTiers;
        model.fragile = hasFragile;
        model.prone_to_broke = proneToBroke;
        model.do_not_tilt = doNotTilt;
        model.temperature_min = temperatureMin;
        model.temperature_max = temperatureMax;
      }

      model.logisticsorder_packages_volum = BigDecimal.ZERO;
      if (mapPackages.containsKey(model.id)) {
        Object[] packageSum = mapPackages.get(model.id).get(0);
        model.logisticsorder_packages_volum = ((BigDecimal) packageSum[1]).setScale(3, RoundingMode.HALF_UP);
        model.storingArea = ((BigDecimal) packageSum[2]).setScale(2, RoundingMode.HALF_UP);
        model.number_of_packages =((Long) packageSum[3]).intValue();
      }

    }
  }

  public static List<StoringDocumentLine> lstStoringDocumentLine(Long docId) {
    return StormEntity.asList(StoringDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", docId));
  }

  public List<StoringDocumentLine> lstStoringDocumentLine() {
    return lstStoringDocumentLine(this.id);
  }

	@Override
	public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		this.documentType = DOCUMENT_TYPE.ST.name();

		super.validateBeforeSave(entity, locale, context, em, appContext, usr);
	}

  @Override
  public void afterSave(LeverageDocumentEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);
    List<StoringDocumentLine> doclines = lstStoringDocumentLine();
    for (StoringDocumentLine line : doclines) {
      line.stockNode_id = this.stockNode_id;
      line.receiptDocuments = this.receiptDocuments;
      line.documentReceipt = this.documentReceipt;
      line.dateDocumentReceipt = this.dateDocumentReceipt;
//      line.foreman_id = this.foreman_id;
      line.contractor_id = this.contractor_id;
      line.contract_id = this.contract_id;
      line.contractorContact_id = this.contractorContact_id;
//      line.documentIssue = this.documentIssue; //TODO Удалить после тестирования #16491
//      line.dateDocumentIssue = this.dateDocumentIssue; //TODO Удалить после тестирования #16491
//      line.issueDocuments = this.issueDocuments; //TODO Удалить после тестирования #16491
      StormResult res = line.save(usr, false, false, context);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }
    LeverageDocumentEntity parentDoc = entity.getParentDocument();
    if (parentDoc != null) {
      parentDoc.setDateActualEnd(this.dateActualStart);
    }
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstStoringDocumentLine()
      .stream()
      .map(line -> line);
    return Stream.of(res, lstLeverageDocumentPackage().stream(), lstLeverageDocumentService().stream())
      .flatMap(s -> s);
  }

  @Override
  public Class<? extends LeverageDocumentEntity> getJPAEntityClass() {
    return StoringDocumentEntity.class;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
      new StormModalAction(
        CONSOLIDATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION)),
        ConsolidateStoringDocumentsModal.class
      )
    );
  }

}
