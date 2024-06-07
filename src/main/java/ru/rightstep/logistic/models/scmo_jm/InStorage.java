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
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import java.util.List;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_jm.StoringLog.EXECUTOR;
import static ru.rightstep.logistic.models.scmo_jm.StoringLog.RECEIPT_ISSUE;

@StormFieldGroupDef(fieldGroupName = RECEIPT_ISSUE, ru = "Приемка/Отгрузка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Хранитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, headerless = true, collapsable = false)
@StormLang(ru = "Журнал Хранения", en = "Storing log")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableDelete = true, disableEdit = true, disableSave = true, disableBulkUpdate = true)
public class InStorage extends AbstractLeverageLog {

  public static final String RECEIPT_ISSUE = "Receipt/Issue";
  public static final String EXECUTOR = "Executor";

  @StormColumn(orderNum = 90, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Транспорт", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class)
  public Long transportationDocument_id;

  @StormColumn(orderNum = 100, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Статус транспорта", en = "Transportation document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long transportationDocument_workflowStep_id;

  @StormColumn(orderNum = 130, showOnTable = false, isPersisted = false)
  @StormLang(ru = "Документ исполнения", en = "Document") //TODO rename En ???
  @StormEntityRef(lazyLinkTo = LeverageDocument.class) //TODO OBJECT_REFERENCE ДИ "Отгрузка с СВХ"
  public Long document_id; //TODO rename ???

  @StormColumn(orderNum = 140, showOnTable = false)
  @StormLang(ru = "Статус документа исполнения", en = "Document step") //TODO rename En ???
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long document_workflowStep_id; //TODO rename ???


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "auditlog":
      case "packages":
      case "comments":
      case "transportationDocument_id":
      case "transportationDocument_workflowStep_id":
      case "document_id":
      case "document_workflowStep_id":
//      case "description":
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
/*TODO уточнить это Хранитель или нет

      case "shipper_id":
        mef.order_num = 270;
        mef.show_on_table = true;
        mef.columnNameRU = "Хранитель";
        break;
      case "shipperContact_id":
        mef.order_num = 290;
        mef.show_on_table = true;
        mef.columnNameRU = "Контакт"; //TODO rename
        mef.group_name = EXECUTOR;
        break;
//      case "shipperContract_id": //TODO уточнить откуда брать Договор
      case "shipperEmail":
        mef.order_num = 300;
        mef.columnNameRU = "E-mail исполнителя"; //TODO rename
        mef.group_name = EXECUTOR;
        break;
      case "shipperPhone":
        mef.order_num = 310;
        mef.columnNameRU = "Телефон исполнителя"; //TODO rename
        mef.group_name = EXECUTOR;
        break;
*/
      //TODO уточнить это Хранитель или нет
      case "contractor_id":
        mef.order_num = 270;
        mef.columnNameRU = "Хранитель";
        mef.group_name = EXECUTOR;
        break;
      case "contract_id":
        mef.order_num = 280;
        mef.show_on_table = true;
        mef.group_name = EXECUTOR;
        break;
      case "contractorContact_id":
        mef.order_num = 290;
        mef.columnNameRU = "Контакт хранителя";
        mef.group_name = EXECUTOR;
        break;
      case "contractorEmail":
        mef.order_num = 300;
        mef.columnNameRU = "E-mail хранителя";
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhone":
        mef.order_num = 310;
        mef.columnNameRU = "Телефон хранителя";
        mef.group_name = EXECUTOR;
        break;
      default:
        mef.show_on_table = false;
        mef.show_on_detail = false;
        break;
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

    List<Status> statuses = StormEntity.asList(Status.class);
    List<Long> lvStatuses = statuses.stream().filter(s -> s.is_processing || s.is_completed).map(StormEntity::getId).collect(Collectors.toList());
    colSearch.in("status_id", lvStatuses);
    return colSearch;
  }

}
