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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.MultipurposeHaulDocumentEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.annotation.Nullable;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_lgstcs.MultipurposeHaulDocument.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

/** Документы исполнения универсального плеча */
@StormFieldGroupDef(fieldGroupName = DATES_FOREMAN, ru = "Даты, Ответственный", type = StormFieldGroupDef.GroupType.PANE, orderNum = 70, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 150, headerless = true, collapsable = false)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = VOUCHER_LINES, ru = "Строки Актов")
@StormLang(ru = "Документы исполнения универсального плеча", en = "Multipurpose haul documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
@StormSmartPack(shortPackRef = true)
public class MultipurposeHaulDocument extends LeverageDocument {

  public static final String DATES_FOREMAN = "Dates&Executor";
  public static final String EXECUTOR = "Executor";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";
  public static final String VOUCHER_LINES = "Voucher lines";

  public static final String CONSOLIDATE_DOCUMENTS_ACTION = "consolidateDocuments";
  public static final String ALLOCATE_SERVICES_AMOUNT_ACTION = "allocateServicesAmount";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION), "Консолидировать", "Consolidate documents");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION), "Расчет стоимости услуг по тарным местам", "Allocate services amount by package");
  }

  @Override
  protected boolean useInLeverageDocumentStreamChildren() {
    return true;
  }

  @StormColumn(orderNum = 950, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class, isMultiple = true)
  public String serviceTypes_ids;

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
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentPackage.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  @StormColumn(orderNum = 1030, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = VoucherLine.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = VOUCHER_LINES)
  @StormLang(ru = "Строки Актов", en = "Voucher lines")
  public String voucherLines;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "mainContract_id":
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "logisticsordertype_id":
      case "logisticsorder_numbers":
      case "logisticsorder_datereceive":
      case "logisticsorder_shipments":
      case "supplier_ids":
      case "supplierContract_ids":
      case "description":
      case "reportWorkDone":
      case "serviceTypes_ids":
        break;
      case "str_code":
      	mef.TBDprefix = "'У_'";
      	mef.TBDsubkey = "'" + DOCUMENT_TYPE.MH.name() + "'";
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
      case "prevStatus_id":
        mef.order_num = 55;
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
      case "executionTime":
        mef.order_num = 115;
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
      case "contractorEmails_ids":
        mef.order_num = 180;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
        mef.is_screen_required = false;
        mef.group_name = EXECUTOR;
        break;
      case "contractorPhones_ids":
        mef.order_num = 190;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = true;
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
      case "logisticsorder_packages_paid_weight":
        mef.order_num = 260;
        mef.show_on_detail = false;
        break;
      case "inHouseExecution":
        mef.order_num = 370;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  public static List<MultipurposeHaulDocumentLine> lstMultipurposeHaulDocumentLine(Long docId) {
    return StormEntity.asList(MultipurposeHaulDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", docId));
  }

  public List<MultipurposeHaulDocumentLine> lstMultipurposeHaulDocumentLine() {
    return lstMultipurposeHaulDocumentLine(this.id);
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    for (StormEntity model : models) {
      MultipurposeHaulDocument m = (MultipurposeHaulDocument) model;
      LeverageDocumentEntity entity = em.find(LeverageDocumentEntity.class, model.id);
      if (entity.getLines() != null) {
        m.serviceTypes_ids = entity.getLines().parallelStream()
          .map(LeverageDocumentLineEntity::getItemLogistic).filter(Objects::nonNull)
          .map(ItemLogisticEntity::getServiceType).filter(Objects::nonNull)
          .map(EntityBase::getId).filter(Objects::nonNull)
          .distinct().map(Objects::toString)
          .collect(Collectors.joining(LINKED_DELIM));
      }
    }
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    this.documentType = DOCUMENT_TYPE.MH.name();
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (!this.isJustCreated) {
      Long oldContractorId = entity.getContractor() != null ? entity.getContractor().getId() : null;
      if (!Objects.equals(oldContractorId, this.contractor_id)) {
        List<LeverageDocumentService> docServices = this.lstLeverageDocumentService();
        for (LeverageDocumentService service : docServices) {
          StormResult res = service.delete(usr, false, false, context);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }
    }
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstMultipurposeHaulDocumentLine()
      .stream()
      .map(line -> line);
    return Stream.concat(res, lstLeverageDocumentService().stream());
  }

  @Override
  public Class<? extends LeverageDocumentEntity> getJPAEntityClass() {
    return MultipurposeHaulDocumentEntity.class;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    ServiceLeverageDocument serviceDoc = getServiceLeverageDocument();

    return Lists.newArrayList(
      new StormModalAction(
        CONSOLIDATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION)),
        ConsolidateMultipurposeHaulDocumentsModal.class
      ),

      new StormAction<MultipurposeHaulDocument>(
        ALLOCATE_SERVICES_AMOUNT_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION))) {

        @Override
        protected ResponseEntity<?> execute(MultipurposeHaulDocument model, UserBase usr) {
          try {
            serviceDoc.allocateServicesAmountByPackage(null, model.id, usr);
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

}
