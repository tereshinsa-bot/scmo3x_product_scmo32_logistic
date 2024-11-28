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

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticDocViewEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.ShipmentDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.StoringDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormMultiLineAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_jm.StoringLog.*;

@StormFieldGroupDef(fieldGroupName = RECEIPT_ISSUE, ru = "Приемка/Выдача", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = INITIAL_DATA, ru = "Исходные данные", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = CONTRACTOR, ru = "Хранитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1006, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP1, ru = "Группа1", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1007, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP2, ru = "Группа2", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1008, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP3, ru = "Группа3", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1009, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP4, ru = "Группа4", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1010, collapsable = false, headerless = true)
@StormLang(ru = "Журнал Хранения", en = "Storing log")
@StormSmartPack(shortPackRef = true)
public class StoringLog extends AbstractLeverageLog {

  public static final String RECEIPT_ISSUE = "Receipt/Issue";
  public static final String EXECUTOR = "Executor";
  public static final String DATES = "Dates";
  public static final String INITIAL_DATA = "Initial data";
  public static final String CONTRACTOR = "Contractor";
  public static final String GROUP1 = "Group1";
  public static final String GROUP2 = "Group2";
  public static final String GROUP3 = "Group3";
  public static final String GROUP4 = "Group4";

  public static final String SET_APPROVED_STATUS = "setApprovedStatus";

  @StormColumn(orderNum = 101, useOnEdit = false)
  @StormLang(ru = "Документ исполнения поступления на СВХ", en = "Receipt to warehouse document")
  @StormEntityRef(lazyLinkTo = StoringDocument.class)
  @StormJPA(value = "stDocId", queryField = "docView_storingDocument_id")
  public Long storingDocument_id;

  @StormColumn(orderNum = 102, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения поступления", en = "Receipt to warehouse document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "stDocWorkflowStepId", queryField = "docView_storingDocument_workflowStep_id")
  public Long storingDocument_workflowStep_id;

  @StormColumn(orderNum = 103, useOnEdit = false)
  @StormLang(ru = "Документ исполнения отгрузки с СВХ", en = "Shipment from warehouse document")
  @StormEntityRef(lazyLinkTo = ShipmentDocument.class)
  @StormJPA(value = "shDocId", queryField = "docView_shipmentDocument_id")
  public Long shipmentDocument_id;

  @StormColumn(orderNum = 104, useOnEdit = false)
  @StormLang(ru = "Шаг документа исполнения отгрузки", en = "Shipment from warehouse document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "shDocWorkflowStepId", queryField = "docView_shipmentDocument_workflowStep_id")
  public Long shipmentDocument_workflowStep_id;


  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), SET_APPROVED_STATUS), "Утвердить", "Approve");
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
  	IWorkflowService workflowService = Storm.getBean(IWorkflowService.class);

    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "auditlog":
      case "packages":
      case "comments":
      case "description":
      case "storingDocument_id":
      case "shipmentDocument_id":
      case "customer_mlmnode_id":
        break;
      case "storingDocument_workflowStep_id":
      	workflowService.storeObjectClassToContext(mef, StoringDocument.class);
      	break;
      case "shipmentDocument_workflowStep_id":
      	workflowService.storeObjectClassToContext(mef, ShipmentDocument.class);
      	break;
      case "document_workflowStep_id":
      	workflowService.storeObjectClassToContext(mef, StoringDocument.class);
      	break;
      case "services":
        mef.use_on_table = false;
        break;
      case "logisticsorder_id":
        mef.order_num = 10;
        mef.show_on_detail = true;
        break;
      case "dateReceive":
        mef.order_num = 20;
        mef.show_on_detail = true;
        break;
      case "logisticsOrderType_id":
        mef.order_num = 30;
        break;
      case "leverage_num":
        mef.order_num = 40;
        break;
      case "created_at":
        mef.order_num = 50;
        mef.show_on_table = true;
        mef.columnNameRU = "Дата плеча";
        break;
      case "status_id":
        mef.order_num = 60;
        break;
      case "dateApprovalStart":
        mef.order_num = 70;
        mef.show_on_detail = false;
        break;
      case "shipper_id":
        mef.order_num = 80;
        mef.columnNameRU = "Хранитель";
        break;
      case "shipperAddress_id":
        mef.order_num = 90;
        mef.columnNameRU = "Адрес хранения";
        break;
      case "stockNode_id":
        mef.order_num = 100;
        mef.back_filter_js = "bf().eqUnq('!contractor_id', O.shipper_id).eqUnq('!contractorAddress_id', O.shipperAddress_id).endBf";
        break;
      case "receiptDocuments":
        mef.order_num = 110;
        break;
      case "issueDocuments":
        mef.order_num = 120;
        break;
      case "dateStart":
        mef.order_num = 130;
        mef.columnNameRU = "Дата приемки (план)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateCalcStart":
        mef.order_num = 140;
        mef.columnNameRU = "Дата приемки (расчет)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateActualStart":
        mef.order_num = 150;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата приемки (факт)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateDue":
        mef.order_num = 160;
        mef.columnNameRU = "Дата отгрузки (план)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateCalcEnd":
        mef.order_num = 170;
        mef.columnNameRU = "Дата отгрузки (расчет)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateActualEnd":
        mef.order_num = 180;
        mef.show_on_table = false;
        mef.columnNameRU = "Дата отгрузки (факт)";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "documentReceipt":
        mef.order_num = 190;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateDocumentReceipt":
        mef.order_num = 200;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "documentIssue":
        mef.order_num = 210;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "dateDocumentIssue":
        mef.order_num = 220;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foreman_id":
        mef.order_num = 230;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 240;
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foremanEmail":
        mef.order_num = 250;
        mef.columnNameRU = "E-mail ответственного";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "foremanPhone":
        mef.order_num = 260;
        mef.columnNameRU = "Телефон ответственного";
        mef.group_name = RECEIPT_ISSUE;
        break;
      case "contractor_id":
        mef.order_num = 210;
        mef.columnNameRU = "Контрагент";
        mef.group_name = EXECUTOR;
        break;
      case "contract_id":
        mef.order_num = 220;
        mef.show_on_table = true;
        mef.group_name = EXECUTOR;
        break;
      case "contractorContact_id":
        mef.order_num = 230;
        mef.columnNameRU = "Контакт";
        mef.group_name = EXECUTOR;
        break;
      case "contractorEmails_ids":
        mef.order_num = 240;
        mef.columnNameRU = "E-mail исполнителя";
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhones_ids":
        mef.order_num = 250;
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
        case "transportationType_id":
          mef.is_screen_required = false;
          break;
      }
    });
    return mefs;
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
    }
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);

    colSearch.eqUnquoted("leverageType", ServiceType.LEVERAGE_TYPE.STORING.name());

    SearchElement seStatusMode = colSearch.deleteSearchElement("!status_mode");
    String statusMode = (seStatusMode == null) ? StoringLogConf.STATUS_MODE.ALL.name() : seStatusMode.readFilterValFS(StoringLogConf.class);
    if (StoringLogConf.STATUS_MODE.TO_LAUNCH.name().equals(statusMode)) {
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
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    List<StormAction<?>> lst = super.getAvailableActions(usr);
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
    lst.add(
      new StormMultiLineAction<StoringLog>(
        SET_APPROVED_STATUS,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), SET_APPROVED_STATUS))) {
        @Override
        protected ResponseEntity<?> execute(List<StoringLog> models, UserBase usr) {
          JobLeverageService jobLeverageService = appContext.getBean(JobLeverageService.class);
          try {
            jobLeverageService.setStoringLeveragesToApprovedStatus(models, usr);
          } catch (Exception e) {
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
          return BaseController.ok();
        }
      }
    );
    return lst;
  }

}
