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

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_attachment.FileToEntitySummary;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.RowInfo;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Storing document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
@StormSmartPack(shortPackRef = true)
public class ShipmentDocumentLine extends AbstractLeverageDocumentLine implements IWorkflowObjectLine, ITreeView {

  @StormColumn(orderNum = 65)
  @StormLang(ru = "Шаг ДИ хранения поступления на СВХ", en = "Receipt to warehouse document step")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  @StormJPA(value = "jobComponentLogistic_storingDocument_workflowStep_id", queryField = "docView_storingDocument_workflowStep_id")
  public Long storingDocument_workflowStep_id;

  @StormColumn(orderNum = 80, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза в рублях по курсу на дату отгрузки", en = "Amount in basic currency")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 100, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 110, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 120, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_numberStackingTiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 140, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 150, useOnEdit = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_note")
  public String note;

  @StormColumn(orderNum = 160, useOnEdit = false)
  @StormLang(ru = "№", en = "Number")
  public Integer number;

  @StormColumn(orderNum = 2000, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA("document_parentDocument_waybill")
  public String parentWaybill;

  @StormColumn(orderNum = 2020, isPersisted = false)
  @StormLang(ru = "Город", en = "Receiver city")
  @StormJPA(value = "receiverCity",
    fieldExpression = @StormJPAFunction(
      expression = "coalesce({0}, {1})",
      fields = {
        "jobComponentLogistic_jcLogView_logisticsorder_receiverAddress_address_city",
        "jobComponentLogistic_jcLogView_logisticsorder_receiverAddress_address_region"}))
  public String receiverCity;


  @StormColumn(orderNum = 1000, useOnEdit = false, showOnDetail = false, isPersisted = false, disableFilter = true, disableSort = true)
  @StormLang(ru = "Вложения", en = "View attachments")
  @StormCrudLookup(
    hasRecord = true,
    titleGetter = "titleViewAttachments",
    links = @StormEntityRef(
      lazyLinkTo = FileToEntitySummary.class,
      backFilterJS = "bf().eqUnq('!me_id', O.logisticsorderMeId).eqUnq('!entity_id', O.logisticsorder_id).endBf",
      tabLang = @StormLang(ru = "Вложения", en = "Attachments")
    ),
    onCloseAction = RowInfo.PostSaveAction.DoNothing
  )
  public String viewAttachments;


  /** Служебные поля */
  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("jobcomponent_parentJobComponent_id")
  public Long parentJobComponent_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long logisticsorderMeId = Optional.ofNullable(MetaEntity.getForEntityClass(LogisticsOrder.class)).map(StormEntity::getId).orElse(null);


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    if (Search.isNotEmpty(colSearch)) {
      colSearch.deleteSearchElement("isNew");
      colSearch.deleteSearchElement("serviceType_id");
    }
    return colSearch;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
  	IWorkflowService workflowService = Storm.getBean(IWorkflowService.class);
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "status_id":
        mef.order_num = 50;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      case "grossWeight":
        mef.order_num = 60;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      case "qtyPackages":
        mef.order_num = 70;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      case "totalServicesAmountBasicCurrency":
        mef.order_num = 85;
        break;
      case "document_workflowStep_id":
      	workflowService.storeObjectClassToContext(mef, ShipmentDocument.class);
      	break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentLineEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);

    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    Map<Long, String> receiverAddressMap = entities.parallelStream()
      .filter(l
        -> l.getLogisticsOrder() != null
        && l.getLogisticsOrder().getReceiverAddress() != null
        && l.getLogisticsOrder().getReceiverAddress().getAddress() != null)
      .filter(l
        -> l.getLogisticsOrder().getReceiverAddress().getAddress().getCity() != null
        || l.getLogisticsOrder().getReceiverAddress().getAddress().getRegion() != null)
      .collect(Collectors.toMap(EntityBase::getId,
        l -> ScmoTools.coalesce(
          l.getLogisticsOrder().getReceiverAddress().getAddress().getCity(),
          l.getLogisticsOrder().getReceiverAddress().getAddress().getRegion()),
        (f, s) -> f));

    int num = 0;
    for (StormEntity model : models) {
      ShipmentDocumentLine m = (ShipmentDocumentLine) model;
      m.amount_basic_currency = invoiceService.getAmountBasicCurrency(m.amount, m.currency_id, m.dateStart, systemParams.currency_id);
      if (receiverAddressMap.containsKey(m.id)) {
        m.receiverCity = receiverAddressMap.get(m.id);
      }
      m.number = ++num;
    }
  }

  @Override
  public void validateBeforeSave(LeverageDocumentLineEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (this.isJustCreated) {
      StoringDocument document = StormEntity.findByID(StoringDocument.class, this.document_id);
      if (document == null) {
        throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
      }
    }
  }

  @Override
  public void beforeDelete(HttpServletRequest request, StormWidgetParamsMeta.Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);

    if (!this.getParentContext()) {
      // Удалить из ДИ тарные места относящиеся к строке
      Search colSearchForDeletePackage = new Search()
        .eqUnquoted("document_id", this.document_id)
        .eqUnquoted("logisticsorder_id", this.logisticsorder_id);
      List<LeverageDocumentPackage> listDocPck = LeverageDocumentPackage.asList(LeverageDocumentPackage.class, usr, null, colSearchForDeletePackage);
      if (!listDocPck.isEmpty()) {
        for (LeverageDocumentPackage docPck : listDocPck) {
          StormResult res = docPck.delete(usr, true, false, context);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
    }
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id");
    }
    StoringDocument parent = StormEntity.findByIDRO(StoringDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

  @Override
  public Search getSearchByMainObjectId(Long id) {
    return new Search().eqUnquoted("!document_id", id);
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(StoringDocument.class, this.document_id);
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  @Override
  @JsonIgnore
  public boolean getParentContext() {
    return parentContext;
  }

  @Override
  @JsonIgnore
  public void setParentContext(boolean parentContext) {
    this.parentContext = parentContext;
  }


  @JsonIgnore
  private boolean parentContext = false;

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Collections.emptyList(); // Глушим наследованные действия
  }
}
