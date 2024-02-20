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
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.MultipurposeHaulDocumentEntity;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ClassifierAttrEntityValueComplex;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.LINES;
import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.PACKAGES;
import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.DATES_FOREMAN;
import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.EXECUTOR;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

/** Документы исполнения универсального плеча */
@StormFieldGroupDef(fieldGroupName = DATES_FOREMAN, ru = "Даты, Ответственный", type = StormFieldGroupDef.GroupType.PANE, orderNum = 70, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 150, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Документы исполнения универсального плеча", en = "Multipurpose haul documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
public class MultipurposeHaulDocument extends LeverageDocument {

  public static final String DATES_FOREMAN = "Dates&Executor";
  public static final String EXECUTOR = "Executor";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";

  public static final String CONSOLIDATE_DOCUMENTS_ACTION = "consolidateDocuments";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION), "Консолидировать", "Consolidate documents");
  }


  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = {
        @StormEntityRef(
          lazyLinkTo = MultipurposeHaulDocumentLine.class,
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
          key = ClassifierAttrEntityValueComplex.CONTEXT_MODE, value = ClassifierAttrEntityValueComplex.DISABLE_EDIT)),
      links = @StormEntityRef(
        lazyLinkTo = LogisticsOrderPackages.class,
        backFilterJS = "bf().in('!logisticsorder_id', O.logisticsOrders_ids || 0).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  /** При сбросе значения dateCalcEnd сбрасывать обещанную дату */
  public Boolean clearDatePromisedEnd = false;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "str_code":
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
        mef.order_num = 30;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "Контрагент";
        break;
      case "shipperAddress_id":
        mef.order_num = 40;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "Адрес";
        break;
      case "status_id":
        mef.order_num = 50;
        mef.show_on_table = false;
        mef.show_on_detail = false;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        break;
      case "documentsReceived":
        mef.order_num = 60;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = false;
        break;
      case "dateStart":
        mef.order_num = 70;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "ПД начала";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateActualStart":
        mef.order_num = 80;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = false;
        mef.columnNameRU = "ФД начала";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateDue":
        mef.order_num = 90;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = true;
        mef.columnNameRU = "ПД завершения";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateActualEnd":
        mef.order_num = 100;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = false;
        mef.columnNameRU = "ФД завершения";
        mef.group_name = DATES_FOREMAN;
        break;
      case "dateCalcEnd":
        mef.order_num = 110;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.columnNameRU = "РД завершения";
        mef.refreshFormOnChange = true;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foreman_id":
        mef.order_num = 120;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foremanEmail":
        mef.order_num = 130;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = DATES_FOREMAN;
        break;
      case "foremanPhone":
        mef.order_num = 140;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = DATES_FOREMAN;
        break;
      case "contractor_id":
        mef.order_num = 150;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.columnNameRU = "Исполнитель";
        mef.group_name = EXECUTOR;
        break;
      case "contract_id":
        mef.order_num = 160;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.columnNameRU = "Договор";
        mef.group_name = EXECUTOR;
        break;
      case "contractorContact_id":
        mef.order_num = 170;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = true;
        mef.columnNameRU = "Контакт";
        mef.group_name = EXECUTOR;
        break;
      case "contractorEmail":
        mef.order_num = 180;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhone":
        mef.order_num = 190;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        mef.is_screen_required = false;
        mef.group_name = EXECUTOR;
        break;
//      case "receiver_id":
//        mef.order_num = 50;
//        mef.show_on_table = true;
//        break;
//      case "receiverAddress_id":
//        mef.order_num = 60;
//        mef.show_on_table = true;
//        break;
//      case "dateCalcStart":
//        mef.order_num = 150;
//        mef.columnNameRU = "РД начала";
//        mef.group_name = DATES_FOREMAN;
//        break;
      case "foreman_mlmNode_id":
        mef.order_num = 210;
        mef.show_on_detail = false;
        break;
      case "amount_basic_currency":
        mef.order_num = 240;
        mef.show_on_detail = false;
        break;
      case "currency_id":
        mef.order_num = 250;
        mef.show_on_detail = false;
        break;
      case "paidWeight":
        mef.order_num = 260;
        mef.show_on_detail = false;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  public List<MultipurposeHaulDocumentLine> lstMultipurposeHaulDocumentLine() {
    return StormEntity.asList(MultipurposeHaulDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

	@Override
	public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		this.documentType = DOCUMENT_TYPE.MH.name();

		// Атрибут this.dateCalcEnd заполнится в super.validateBeforeSave
		if (this.dateCalcEnd == null) {
			this.clearDatePromisedEnd = true;
		}

		super.validateBeforeSave(entity, locale, context, em, appContext, usr);
	}

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstMultipurposeHaulDocumentLine()
      .stream()
      .map(line -> line);
    return res; //TODO Stream.concat(res, <прочие подколлекции>)
  }

  @Override
  public boolean getParentContext() {
    return false;
  }

  @Override
  public Class<? extends LeverageDocumentEntity> getJPAEntityClass() {
    return MultipurposeHaulDocumentEntity.class;
  }

	@Override
	public void afterSave(LeverageDocumentEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		super.afterSave(entity, httpRequest, context, em, appContext, usr);
		/**
		 * Для атрибута "РД завершения" реализовать следующую логику:
		 * При создании ДИ копировать в него значение РД завершения самого раннего по ПД начала плеча, из консолидируемых в ДИ (как и раньше).
		 * Дать пользователю возможность его редактировать, если дата введена вручную, то записывать ее не только как РД ДИ, но и как обещанную дату последнего захода для всех плеч, консолидированных в ДИ.
		 * Если значение было вручную удалено, то в РД завершения опять записать РД завершения плеча с самой ранней ПД начала, из плеч, которые консолидированы в ДИ. Обещанные даты завершения заходов плеч в ДИ очищать в этом случае.
		 */
		if (!this.getIsJustCreated()) {
			// Изменили РД завершения
			if (!Objects.equals(this.dateCalcEnd,this.dateCalcEndEarliestLeverage) || this.clearDatePromisedEnd) {
				List<TransportationLogViewEntity> list = this.findLeverages();
				if (!list.isEmpty()) {
					for (TransportationLogViewEntity enLeverage : list) {
						JobComponentEntity enJobComponent = enLeverage.getJobComponentLogistic().getJobcomponent();
						List<JobStepEntity> listJobStepEntity = enJobComponent.getJobStepsDesc();
						if (listJobStepEntity != null && !listJobStepEntity.isEmpty()) {
							JobStepEntity enLastJobStep = listJobStepEntity.get(0);
							if (this.clearDatePromisedEnd) {
								enLastJobStep.setDatePromisedEnd(null);
							} else {
								enLastJobStep.setDatePromisedEnd(this.dateCalcEnd);
							}
						}
					}
				}
			}
		}
	}

	@Override
	public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, Contexts contextWp) {
		List<MetaEntityField> mefs = super.refreshOnDataChange(fieldName, usr, search, contextWp);
		if ("dateCalcEnd".equals(fieldName)) {
			if (this.dateCalcEnd == null) {
				this.clearDatePromisedEnd = true;
				this.dateCalcEnd = this.dateCalcEndEarliestLeverage; // this.getDateCalcEndEarliestLeverage();
			}
		}
		return mefs;
	}

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Lists.newArrayList(
      new StormModalAction(
        CONSOLIDATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION)),
        ConsolidateMultipurposeHaulDocumentsModal.class
      )
    );
  }

}
