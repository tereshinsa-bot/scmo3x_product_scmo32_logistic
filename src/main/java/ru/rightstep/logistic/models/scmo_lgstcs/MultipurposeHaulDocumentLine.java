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
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormMultiLineAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityConfig;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Multipurpose haul document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
public class MultipurposeHaulDocumentLine extends AbstractLeverageDocumentLine implements IWorkflowObjectLine, ITreeView {

  private static final String MOVE_LINES_ACTION = "moveLines";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_ACTION), "Перенести в новый ДИ", "Move to a new document");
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
      case "description":
      case "total_amount_basic_currency":
        break;
      case "services":
        mef.use_on_table = false;
        break;
      case "logisticsorder_id":
        mef.order_num = 10;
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
        break;
      case "dateActualStart":
        mef.order_num = 130;
        mef.columnNameRU = "ФД начала";
        break;
      case "dateDue":
        mef.order_num = 140;
        mef.columnNameRU = "ПД завершения";
        break;
      case "dateActualEnd":
        mef.order_num = 150;
        mef.columnNameRU = "ФД завершения";
        break;
      case "dateCalcEnd":
        mef.order_num = 160;
        mef.columnNameRU = "РД завершения";
        break;
      case "dateApprovalStart":
        mef.order_num = 165;
        break;
      case "foreman_id":
        mef.order_num = 170;
        break;
      case "foreman_mlmNode_id":
        mef.order_num = 180;
        break;
      case "foremanEmail":
        mef.order_num = 190;
        mef.columnNameRU = "E-mail ответственного";
        break;
      case "foremanPhone":
        mef.order_num = 200;
        mef.columnNameRU = "Телефон ответственного";
        break;
      case "contractor_id":
        mef.order_num = 210;
        mef.columnNameRU = "Исполнитель";
        break;
      case "contract_id":
        mef.order_num = 220;
        mef.show_on_table = true;
        break;
      case "contractorContact_id":
        mef.order_num = 230;
        mef.columnNameRU = "Контакт";
        break;
      case "contractorEmails_ids":
        mef.order_num = 240;
        mef.columnNameRU = "E-mail исполнителя";
        break;
      case "contractorPhone":
        mef.order_num = 250;
        mef.columnNameRU = "Телефон исполнителя";
        break;
      case "supplier_id":
        mef.order_num = 260;
        break;
      case "supplierContract_id":
        mef.order_num = 270;
        break;
      default:
        mef.show_on_table = false;
        mef.show_on_detail = false;
        break;
    }
  }

  @Override
  public void validateBeforeSave(LeverageDocumentLineEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (this.isJustCreated) {
      MultipurposeHaulDocument document = StormEntity.findByID(MultipurposeHaulDocument.class, this.document_id);
      if (document == null) {
        throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
      }
    }
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
      new StormMultiLineAction<MultipurposeHaulDocumentLine>(MOVE_LINES_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_ACTION))) {

        @Override
        protected ResponseEntity<?> execute(List<MultipurposeHaulDocumentLine> model, UserBase usr) {
          JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
          try {
            jobLeverageService.moveMultipurposeHaulDocumentLinesToNewDoc(model, usr);
            return BaseController.ok();
          } catch (Exception e) {
            log.error(e.getLocalizedMessage(), e);
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      }
    );
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id");
    }
    MultipurposeHaulDocument parent = StormEntity.findByIDRO(MultipurposeHaulDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!document_id", id);
	}

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(MultipurposeHaulDocument.class, this.document_id);
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

}
