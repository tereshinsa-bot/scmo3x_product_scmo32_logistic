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
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLog.DATES_FOREMAN;
import static ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLog.EXECUTOR;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = DATES_FOREMAN, ru = "Даты, Ответственный", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1002, headerless = true, collapsable = false)
@StormLang(ru = "Журнал универсальных плеч", en = "Multipurpose haul log")
@StormSmartPack(shortPackRef = true)
public class MultipurposeHaulLog extends AbstractLeverageLog {

  public static final String DATES_FOREMAN = "Dates&Executor";
  public static final String EXECUTOR = "Executor";

  public static final String RUN_CREATE_DOCUMENTS_ACTION = "runCreateDocuments";
  public static final String CREATE_DOCUMENTS_ACTION = "createDocuments";
  public static final String CREATE_DOCUMENTS_WITH_CONFIRM_ACTION = "createDocumentsWithConfirm";
  public static final String RUN_CREATE_DOCUMENT_ACTION = "runCreateDocument";
  public static final String CREATE_DOCUMENT_ACTION = "createDocument";
  public static final String CREATE_DOCUMENT_WITH_CONFIRM_ACTION = "createDocumentWithConfirm";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION), "Запустить в работу с консолидацией", "Create documents with consolidation");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_WITH_CONFIRM_ACTION, StormAction.ACTION_MSG_CODE_CONFIRM), "Вы действительно хотите взять плечо в работу? После подтверждения вы станете ответственным за это плечо?");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENT_ACTION), "Запустить в работу без консолидации", "Create document");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENT_WITH_CONFIRM_ACTION, StormAction.ACTION_MSG_CODE_CONFIRM), "Вы действительно хотите взять плечо в работу? После подтверждения вы станете ответственным за это плечо?");
  }


  @StormColumn(orderNum = 370, useOnEdit = false)
  @StormLang(ru = "Собственное исполнение", en = "In-house execution")
  @StormJPA("document_inHouseExecution")
  public Boolean inHouseExecution;

  @StormColumn(orderNum = 910, useOnEdit = false, widgetType = textArea)
  @StormLang(ru = "Отчет о проделанной работе", en = "Report on work done")
  @StormJPA("document_reportWorkDone")
  public String reportWorkDone;


  @Override
  public void overrideColEach(MetaEntityField mef) {
  	IWorkflowService workflowService = Storm.getBean(IWorkflowService.class);

    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "auditlog":
      case "packages":
      case "comments":
      case "inHouseExecution":
      case "reportWorkDone":
      case "serviceType_id":
      case "description":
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
        mef.show_on_table = true;
        break;
      case "status_id":
        mef.order_num = 40;
        break;
      case "documentsReceived":
        mef.order_num = 50;
        break;
      case "leverage_num":
        mef.order_num = 60;
        mef.show_on_table = true;
        break;
      case "created_at":
        mef.order_num = 70;
        mef.show_on_table = true;
        break;
      case "receiver_id":
        mef.order_num = 80;
        mef.columnNameRU = "Контрагент";
        break;
      case "receiverAddress_id":
        mef.order_num = 90;
        mef.columnNameRU = "Адрес";
        break;
      case "document_id":
        mef.order_num = 100;
        break;
      case "document_workflowStep_id":
        mef.order_num = 110;
        workflowService.storeObjectClassToContext(mef, MultipurposeHaulDocument.class);
        break;
      case "dateStart":
        mef.order_num = 120;
        mef.columnNameRU = "ПД начала";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateActualStart":
        mef.order_num = 130;
        mef.columnNameRU = "ФД начала";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateDue":
        mef.order_num = 140;
        mef.columnNameRU = "ПД завершения";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateActualEnd":
        mef.order_num = 150;
        mef.columnNameRU = "ФД завершения";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateCalcEnd":
        mef.order_num = 160;
        mef.columnNameRU = "РД завершения";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateApprovalStart":
        mef.order_num = 165;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foreman_id":
        mef.order_num = 170;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 180;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foremanEmail":
        mef.order_num = 190;
        mef.columnNameRU = "E-mail ответственного";
        mef.group_name = DATES_FOREMAN;
        break;
      case "foremanPhone":
        mef.order_num = 200;
        mef.columnNameRU = "Телефон ответственного";
        mef.group_name = DATES_FOREMAN;
        break;
      case "contractor_id":
        mef.order_num = 210;
        mef.columnNameRU = "Исполнитель";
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
      case "supplier_id":
        mef.order_num = 260;
        break;
      case "supplierContract_id":
        mef.order_num = 270;
        break;
      case "transportationType_id":
        mef.is_screen_required = false;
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
    if (ScmoTools.isEmptyId(entId)) {
      return mefs;
    }

//    boolean userCanEdit = usr.isAdmin() || this.foreman_id == null;
    mefs.forEach(col -> {
        switch (col.field_name) {
          case "foreman_id":
//            col.use_on_edit = col.use_on_edit && userCanEdit;
            col.use_on_edit = col.use_on_edit || this.foreman_id == null; //TODO проверить возможность настройки доступа к foreman_id штатными разрешениями на поле
            break;
        }
      }
    );

    return mefs;
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);

    colSearch.eqUnquoted("leverageType", ServiceType.LEVERAGE_TYPE.MULTIPURPOSE);

    SearchElement seStatusMode = colSearch.deleteSearchElement("!status_mode");
    String statusMode = (seStatusMode == null) ? MultipurposeHaulLogConf.STATUS_MODE.ALL.name() : seStatusMode.readFilterValFS(MultipurposeHaulLogConf.class);
    if (MultipurposeHaulLogConf.STATUS_MODE.TO_LAUNCH.name().equals(statusMode)) {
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
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
    boolean needCreateDoc = false; //необходимо создание ДИ
    if (this.firstJobstep_id != null) {
      if (!Objects.equals(this.status_id, this.oldStatus_id)) {
        Status status = StormEntity.findByIDRO(Status.class, this.status_id);
        Status oldStatus = StormEntity.findByIDRO(Status.class, this.oldStatus_id);
        needCreateDoc = (oldStatus == null || oldStatus.is_new) &&
          status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_PROCESSING) <= 0;
      }
    }
    StormResult res = super.save(usr, isSilent, disableSec, contextWp);
    if (res.wasSuccessful() && needCreateDoc) {
      JobLeverageService jobLeverageService = getJobLeverageService();
      try {
        jobLeverageService.createMultipurposeHaulDocuments(Arrays.asList(this), usr);
      } catch (Exception e) {
        log.error(e.getLocalizedMessage(), e);
        if (usr != null) {
          usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
        }
      }
    }
    return res;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    List<StormAction<?>> lst = super.getAvailableActions(usr);
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
    JobLeverageService jobLeverageService = appContext.getBean(JobLeverageService.class);

    StormAction<MultipurposeHaulLog> stormAction = new StormMultiLineAction<MultipurposeHaulLog>(
      RUN_CREATE_DOCUMENTS_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(List<MultipurposeHaulLog> models, UserBase usr) {
        try {
          boolean needConfirm = models.stream().anyMatch(m -> ScmoTools.isEmptyId(m.foreman_id));
          StormActionResponse.NextActionConfig nextAction;
          if (needConfirm) {
            nextAction = new StormActionResponse.NextActionConfig(MultipurposeHaulLog.class, CREATE_DOCUMENTS_WITH_CONFIRM_ACTION, models);
          } else {
            nextAction = new StormActionResponse.NextActionConfig(MultipurposeHaulLog.class, CREATE_DOCUMENTS_ACTION, models);
          }
          StormActionResponse actionResponse = new StormActionResponse();
          actionResponse.setNextAction(nextAction);
          return BaseController.ok(JsonHelper.objectToJsonNode(actionResponse));
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
      }
    };
    lst.add(stormAction);

    stormAction = new StormMultiLineAction<MultipurposeHaulLog>(
      CREATE_DOCUMENTS_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(List<MultipurposeHaulLog> models, UserBase usr) {
        try {
          jobLeverageService.createMultipurposeHaulDocuments(models, usr);
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
        return BaseController.ok();
      }
    };
    stormAction.setHidden(true);
    lst.add(stormAction);

    stormAction = new StormMultiLineAction<MultipurposeHaulLog>(
      CREATE_DOCUMENTS_WITH_CONFIRM_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENTS_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(List<MultipurposeHaulLog> models, UserBase usr) {
        try {
          jobLeverageService.createMultipurposeHaulDocuments(models, usr);
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
        return BaseController.ok();
      }
    };
    stormAction.setNeedConfirm(true);
    stormAction.setHidden(true);
    lst.add(stormAction);

    stormAction = new StormAction<MultipurposeHaulLog>(
      RUN_CREATE_DOCUMENT_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENT_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(MultipurposeHaulLog model, UserBase usr) {
        try {
          boolean needConfirm = ScmoTools.isEmptyId(model.foreman_id);
          StormActionResponse.NextActionConfig nextAction;
          if (needConfirm) {
            nextAction = new StormActionResponse.NextActionConfig(MultipurposeHaulLog.class, CREATE_DOCUMENT_WITH_CONFIRM_ACTION, model);
          } else {
            nextAction = new StormActionResponse.NextActionConfig(MultipurposeHaulLog.class, CREATE_DOCUMENT_ACTION, model);
          }
          StormActionResponse actionResponse = new StormActionResponse();
          actionResponse.setNextAction(nextAction);
          return BaseController.ok(JsonHelper.objectToJsonNode(actionResponse));
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
      }
    };
    lst.add(stormAction);

    stormAction = new StormAction<MultipurposeHaulLog>(
      CREATE_DOCUMENT_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENT_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(MultipurposeHaulLog model, UserBase usr) {
        try {
          jobLeverageService.createMultipurposeHaulDocument(model, usr);
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
        return BaseController.ok();
      }
    };
    stormAction.setHidden(true);
    lst.add(stormAction);

    stormAction = new StormAction<MultipurposeHaulLog>(
      CREATE_DOCUMENT_WITH_CONFIRM_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CREATE_DOCUMENT_ACTION))) {
      @Override
      protected ResponseEntity<?> execute(MultipurposeHaulLog model, UserBase usr) {
        try {
          jobLeverageService.createMultipurposeHaulDocument(model, usr);
        } catch (Exception e) {
          ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
          return BaseController.internalServerError(usr, false, aex);
        }
        return BaseController.ok();
      }
    };
    stormAction.setNeedConfirm(true);
    stormAction.setHidden(true);
    lst.add(stormAction);

    return lst;
  }

  @Override
  public List<String> getDisabledActions() {
    List<String> res = new ArrayList<>(super.getDisabledActions());

    if (!userCan(null)) {
      res.add(CREATE_DOCUMENT_ACTION);
      res.add(CREATE_DOCUMENTS_ACTION);
    }

    return res;
  }

  private boolean userCan(Long userId) {
    if (userId == null) {
      userId = Security.getInstance().getCurrentUserId();
    }
    User user = StormEntity.findByIDRO(User.class, userId);
    if (user == null) {
      return false;
    }
    return this.foreman_id == null || user.employee_id != null && user.employee_id.equals(this.foreman_id) || user.isAdmin();
  }

  @JsonIgnore
  private static JobLeverageService getJobLeverageService() {
    return Storm.getBean(JobLeverageService.class);
  }

}
