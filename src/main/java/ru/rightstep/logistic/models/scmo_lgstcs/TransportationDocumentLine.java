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
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_dm.CustomerOrderLine;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.storm.*;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.math.BigDecimal.ZERO;
import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
@StormEntityConfig(disableEdit = true, disableCopy = true,
        defaultOrder = {@StormDefaultOrder(column = "number")})
@StormSmartPack(shortPackRef = true)
public class TransportationDocumentLine extends AbstractLeverageDocumentLine implements IWorkflowObjectLine, ITreeView, IHaveTableFooter {

  public static final String CONTEXT_MODE = "mode";
  public static final String DISABLE_EDIT = "DisableEdit";

  public final static String ERR_SHIPPER = "Shipper does not correspond to the document.";
  public final static String ERR_SHIPPER_ADDRESS = "Shipper's address does not correspond to the document.";
  public final static String ERR_RECEIVER = "Receiver does not correspond to the document.";
  public final static String ERR_RECEIVER_ADDRESS = "Receiver's address does not correspond to the document.";
  public final static String ERR_TRANSPORTATION_TYPE = "Transportation type does not correspond to the document.";
  public final static String ERR_CONTRACTOR = "Contractor does not correspond to the document.";
  public final static String ERR_CONTRACT = "Contract does not correspond to the document.";


  private static final String MOVE_LINES_ACTION = "moveLines";
  private static final String MOVE_LINES_CONSOLIDATE_ACTION = "moveLinesConsolidate";
  private static final String BUNDLE_MESSAGE_ACTION = "bundleMessageToCustomer";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_SHIPPER, "Грузоотправитель не соответствует документу.");
    LangRU.put(ERR_SHIPPER_ADDRESS, "Адрес грузоотправителя не соответствует документу.");
    LangRU.put(ERR_RECEIVER, "Грузополучатель не соответствует документу.");
    LangRU.put(ERR_RECEIVER_ADDRESS, "Адрес грузополучателя не соответствует документу.");
    LangRU.put(ERR_TRANSPORTATION_TYPE, "Вид транспорта не соответствует документу.");
    LangRU.put(ERR_CONTRACTOR, "Исполнитель не соответствует документу.");
    LangRU.put(ERR_CONTRACT, "Исполнитель не соответствует документу.");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_ACTION), "Перенести в новый ДИ без консолидации", "Move to a new document without consolidation");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_CONSOLIDATE_ACTION), "Перенести в новый ДИ с консолидацией", "Move to a new document with consolidation");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), BUNDLE_MESSAGE_ACTION), "Выборочные комментарии", "Selected comments");
  }

  @StormColumn(orderNum = 110, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость транспортировки", en = "Transportation percent")
  public BigDecimal transportation_percent;

  @StormColumn(orderNum = 160, useOnEdit = false)
  @StormLang(ru = "№", en = "Number")
  public Integer number;

  @StormColumn(orderNum = 595, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  @StormJPA(value = "prevJobComponentLogistic_lastDocument_waybill", queryField = "prevDocView_lastDocument_waybill")
  public String prevLeverageWaybill;

  /* Особые требования */
  @StormColumn(orderNum = 700, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 710, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, useOnEdit = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormEntityRef(lazyLinkTo = DangerClasses.class, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 740, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_numberStackingTiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 750, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 760, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 770, useOnEdit = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_note")
  public String note;

  @StormColumn(orderNum = 795, useOnEdit = false)
  @StormLang(ru = "Грузоотправитель из заявки", en = "Shipper from order")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_shipper_id")
  public Long orderShipper_id;

  @StormColumn(orderNum = 825, useOnEdit = false)
  @StormLang(ru = "Грузополучатель из заявки", en = "Receiver from order")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_receiver_id")
  public Long orderReceiver_id;

  @StormColumn(orderNum = 860, useOnEdit = false)
  @StormLang(ru = "Подразделение планировщика", en = "Planner department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_plannerContact_mlmNode_id")
  public Long plannerMlmnode_id;

  @StormColumn(orderNum = 870, useOnEdit = false)
  @StormLang(ru = "Контакт планировщика", en = "Planner contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_plannerContact_id")
  public Long plannerContact_id;

  @StormColumn(orderNum = 880, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "E-mail планировщика", en = "Planner e-mail")
  public String plannerEmail;

  @StormColumn(orderNum = 890, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Телефон планировщика", en = "Planner phone")
  public String plannerPhone;

  @StormColumn(orderNum = 900, useOnEdit = false)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  @StormEntityRef(lazyLinkTo = CustomerOrderLine.class, isMultiple = true)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_colList_ids")
  public String colList_ids;

  @StormColumn(orderNum = 910, useOnEdit = false)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormEntityRef(lazyLinkTo = GoodsOwner.class)
  @StormJPA("jobComponentLogistic_jcLogView_logisticsorder_goodsOwner_id")
  public Long goodsOwner_id;


  /** Служебные поля */
  @StormColumn(useOnTable = false)
  public String coloredStatusLogisticsorderType;


  @Override
  public void overrideColEach(MetaEntityField mef) {
  	IWorkflowService workflowService = Storm.getBean(IWorkflowService.class);

    mef.use_on_table = true;
    mef.show_on_table = true;
    mef.use_on_edit = false;
    switch (mef.field_name) {
      case "shipment_abroad":
      case "transportationLog_id":
      case "fragile":
      case "prone_to_broke":
      case "do_not_tilt":
      case "hazard_class_id":
      case "number_stacking_tiers":
      case "temperature_min":
      case "temperature_max":
      case "note":
      case "orderShipper_id":
      case "orderShipperContact_id":
      case "orderShipperEmail":
      case "orderShipperPhone":
      case "orderReceiver_id":
      case "orderReceiverContact_id":
      case "orderReceiverEmail":
      case "orderReceiverPhone":
      case "customerContact_id":
      case "programClassification_id":
      case "projectClassification_id":
      case "customerorder_id":
      case "colList_ids":
      case "deliveryObjective_id":
      case "goodsOwner_id":
      case "governmentContract_id":
      case "costcenter_id":
      case "analyticalObject_id":
      case "cashflowbidgetitem_id":
      case "fundingSource_id":
      case "number":
      case "plannerMlmnode_id":
      case "plannerContact_id":
      case "plannerEmail":
      case "plannerPhone":
      case "customer_mlmnode_id":
      case "customerEmail":
      case "customerPhone":
      case "prevDocument_id":
      case "prevDocument_workflowStep_id":
      case "prevLeverageWaybill":
      case "nextDocument_id":
      case "nextDocument_workflowStep_id":
      case "nextStatus_id":
      case "totalServicesAmount":
        break;
      case "shipmentName":
        mef.order_num = 10;
        break;
      case "logisticsorder_id":
        mef.order_num = 20;
        mef.use_on_table = true;
        break;
      case "jobcomponent_id":
        mef.order_num = 30;
        mef.use_on_table = true;
        mef.columnNameRU = "№ плеча";
        break;
      case "logisticsOrderType_id":
        mef.wdg_pars = new StormWidgetParamsMeta()
          .assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig()
            .assignColorClassCodeGetter("coloredStatusLogisticsorderType"))
          .toJson();
        break;
      case "dateStart":
        mef.order_num = 40;
        break;
      case "dateDue":
        mef.order_num = 50;
        break;
      case "dateApprovalStart":
        mef.order_num = 55;
        break;
      case "grossWeight":
        mef.order_num = 60;
        break;
      case "qtyPackages":
        mef.order_num = 70;
        break;
      case "amount":
        mef.order_num = 80;
        mef.columnNameRU = "Стоимость груза с НДС";
        break;
      case "currency_id":
        mef.order_num = 90;
        break;
      case "amount_basic_currency":
        mef.order_num = 100;
        break;
      case "totalServicesAmountBasicCurrency":
        mef.order_num = 120;
        mef.use_on_table = true;
        break;
      case "document_workflowStep_id":
      	workflowService.storeObjectClassToContext(mef, TransportationDocument.class);
      	break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);

    List<String> fromEntityNames = Arrays.asList(Bundle.class.getSimpleName(), BundlePivot.class.getSimpleName());
    boolean useOnTable = contextWp != null && contextWp.getLookupMef() != null &&
      fromEntityNames.contains(contextWp.getLookupMef().entity_entityName);

    mefs.forEach(col -> {
      switch (col.field_name) {
        case "document_id":
          col.use_on_table = useOnTable;
          break;
      }
    });

    return mefs;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
    entityConfigMeta.setUsePrintDefault(true);

    boolean disableEdit = contextWp != null && DISABLE_EDIT.equals(contextWp.getString(CONTEXT_MODE));
    if (disableEdit) {
      entityConfigMeta.setDisableCreate(true);
      entityConfigMeta.setDisableEdit(true);
      entityConfigMeta.setDisableSave(true);
      entityConfigMeta.setDisableDelete(true);
      entityConfigMeta.setDisableCopy(true);
    }
  }

  @Override
  public StormAction<?> getPrintDefaultAction(UserBase usr) {
    return new StormMultiLineAction<TransportationDocumentLine>(ACTION_PRINT_DEFAULT, new DefaultMessageSourceResolvable("print")) {

      @Override
      protected ResponseEntity<?> execute(List<TransportationDocumentLine> models, UserBase usr) {
        List<Long> documentIds = models.stream().map(line -> line.document_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<TransportationDocument> documents = StormEntity.asList(TransportationDocument.class, usr, "", new Search().in("id", documentIds));
        return Storm.getInstance().getPrintDefaultAction(TransportationDocument.class, usr).apply(documents, usr);
      }
    };
  }

  @Override
  public void validateBeforeSave(LeverageDocumentLineEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (this.isJustCreated) {
      TransportationDocument document = StormEntity.findByID(TransportationDocument.class, this.document_id);
      JobLeverage jobLeverage = null;
      if (this.jobComponentLogistic_id != null) {
        JobComponentLogisticEntity jcl = em.find(JobComponentLogisticEntity.class, this.jobComponentLogistic_id);
        if (jcl != null && jcl.getJobcomponent() != null) {
          jobLeverage = StormEntity.findByID(JobLeverage.class, jcl.getJobcomponent().getId());
        }
      }
      if (document == null || jobLeverage == null) {
        throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
      }
      if (!Objects.equals(document.shipper_id, jobLeverage.shipper_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_SHIPPER, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (!Objects.equals(document.shipperAddress_id, jobLeverage.shipperAddress_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_SHIPPER_ADDRESS, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (!Objects.equals(document.receiver_id, jobLeverage.receiver_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_RECEIVER, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (!Objects.equals(document.receiverAddress_id, jobLeverage.receiverAddress_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_RECEIVER_ADDRESS, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (!Objects.equals(document.transportationType_id, jobLeverage.transportationType_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_TRANSPORTATION_TYPE, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (document.contractor_id != null && jobLeverage.contractor_id != null &&
        !Objects.equals(document.contractor_id, jobLeverage.contractor_id)) {
      	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
          ERR_CONTRACTOR, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
      }
      if (document.contract_id != null && jobLeverage.contract_id != null &&
        !Objects.equals(document.contract_id, jobLeverage.contract_id)) {
        Contract docContract = StormEntity.findByIDRO(Contract.class, document.contract_id);
        Contract lvgContract = StormEntity.findByIDRO(Contract.class, jobLeverage.contract_id);
        if (!Objects.equals(
          ScmoTools.coalesce(docContract.top_contract_id.getVal(docContract).val, document.contract_id),
          ScmoTools.coalesce(lvgContract.top_contract_id.getVal(docContract).val, jobLeverage.contract_id)
        )) {
        	throw new ApplicationException(StormResult.validationError(StormResult.Action.SAVE, usr, true,
            ERR_CONTRACT, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString()));
        }
      }
    }
  }

  @Override
  public void beforeDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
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

      // Удалить плечи из дочернего ДИ хранения
      List<String> docTypes = Arrays.asList(LeverageDocument.DOCUMENT_TYPE.ST.name(), LeverageDocument.DOCUMENT_TYPE.SH.name());
      List<LeverageDocument> docs = StormEntity.asList(LeverageDocument.class, usr, "",
        new Search()
          .eqUnquoted("parentDocument_id", this.document_id)
          .in("documentType", docTypes));
      for (LeverageDocument doc : docs) {
        if (LeverageDocument.DOCUMENT_TYPE.ST.name().equals(doc.documentType)) {
          StoringDocument stDoc = StormEntity.findByID(StoringDocument.class, doc.id);
          assert stDoc != null;
          stDoc.lstStoringDocumentLine().stream()
            .filter(line -> this.jobcomponent_id.equals(line.prevJobComponent_id))
            .forEach(line -> {
              StormResult res = line.delete(usr, true, false, context);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res.getLastMessage());
              }
            });
        } else {
          ShipmentDocument shDoc = StormEntity.findByID(ShipmentDocument.class, doc.id);
          assert shDoc != null;
          shDoc.lstShipmentDocumentLine().stream()
            .filter(line -> this.jobcomponent_id.equals(line.parentJobComponent_id))
            .forEach(line -> {
              StormResult res = line.delete(usr, true, false, context);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res.getLastMessage());
              }
            });
        }
      }
    }
  }

  @Override
  public void afterDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterDelete(request, context, entityManager, appContext, usr);
    if (!this.getParentContext()) {
      ServiceLeverageDocument serviceLeverageDocument = Storm.getBean(ServiceLeverageDocument.class);
      Storm.getInstance().getApplicationContext()
        .publishEvent(new TransactionAfterCommitEvent(() -> {
          serviceLeverageDocument.updateShipperAndReceiverByLines(this.document_id, usr);
          serviceLeverageDocument.recalcLineNumbers(this.document_id, usr);
        }));
    }
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    JobLeverageService jobLeverageService = Storm.getBean(JobLeverageService.class);
    return Lists.newArrayList(
      new StormMultiLineAction<TransportationDocumentLine>(MOVE_LINES_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_ACTION))) {

        @Override
        protected void init() {
          super.init();
          this.setNeedConfirm(true);
        }

        @Override
        protected ResponseEntity<?> execute(List<TransportationDocumentLine> models, UserBase usr) {
          try {
            jobLeverageService.moveTransportationDocumentLinesToNewDoc(models, usr, false);
            return BaseController.ok();
          } catch (Exception e) {
            log.error(e.getLocalizedMessage(), e);
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      },

      new StormMultiLineAction<TransportationDocumentLine>(MOVE_LINES_CONSOLIDATE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), MOVE_LINES_CONSOLIDATE_ACTION))) {

        @Override
        protected void init() {
          super.init();
          this.setNeedConfirm(true);
        }

        @Override
        protected ResponseEntity<?> execute(List<TransportationDocumentLine> models, UserBase usr) {
          try {
            jobLeverageService.moveTransportationDocumentLinesToNewDoc(models, usr, true);
            return BaseController.ok();
          } catch (Exception e) {
            log.error(e.getLocalizedMessage(), e);
            ApplicationException aex = new ApplicationException(e.getLocalizedMessage(), e);
            return BaseController.internalServerError(usr, false, aex);
          }
        }
      },

      new StormModalAction(
        BUNDLE_MESSAGE_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), BUNDLE_MESSAGE_ACTION)),
        BundleMessageModal.class
      )
    );
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id", Eq.class);
    }
    TransportationDocument parent = StormEntity.findByID(TransportationDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!document_id", id);
	}

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(TransportationDocument.class, this.document_id);
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  private boolean parentContext = false;

  @Override
  public boolean getParentContext() {
    return parentContext;
  }

  @Override
  public void setParentContext(boolean parentContext) {
    this.parentContext = parentContext;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentLineEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);

    IEmployeeService empService = Storm.getBean(IEmployeeService.class);

    Map<Long, String> loTypeMap = entities.parallelStream()
      .map(LeverageDocumentLineEntity::getLogisticsOrder).filter(Objects::nonNull)
      .map(LogisticsOrderEntity::getLogisticsOrderType).filter(Objects::nonNull)
      .collect(Collectors.toMap(EntityBase::getId, LogisticsOrderTypeEntity::getCode, (f, s) -> f));

    List<Long> plannerIds = models.parallelStream()
      .map(m -> ((TransportationDocumentLine) m).plannerContact_id).filter(Objects::nonNull)
      .distinct().collect(Collectors.toList());
    Map<Long, UserEntity> plannerUserMap = empService.getUserByEmployeeMap(plannerIds, em);

    List<? extends StormEntity> sortedModels = models.stream()
            .sorted(Comparator
                    .comparing(m -> ((TransportationDocumentLine) m).logisticsorder_id, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(m -> ((TransportationDocumentLine) m).id, Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.toList());
    int num = 0;

    for (StormEntity model : sortedModels) {
      TransportationDocumentLine m = (TransportationDocumentLine) model;
      m.number = ++num;
      if (m.logisticsOrderType_id != null && loTypeMap.containsKey(m.logisticsOrderType_id)) {
        m.coloredStatusLogisticsorderType = LogisticsOrderTypeEntity.Codes.EMERGENCY.equals(loTypeMap.get(m.logisticsOrderType_id))
          ? ColorClass.base_red.getCode() : "";
      }
      if (m.plannerContact_id != null && plannerUserMap.containsKey(m.plannerContact_id)) {
        UserEntityBase user = plannerUserMap.get(m.plannerContact_id);
        m.plannerEmail = user.getEmail();
        m.plannerPhone = user.getPhone();
      }
    }
  }

	private static ExchangeRatesService getExchangeRatesService() {
		return Storm.getBean(ExchangeRatesService.class);
	}

	@Override
	public void overrideTableFooterColEach(UserBase usr, MetaEntityField mef, Search colSearch, Contexts contextWp) {
		StormWidgetParamsMeta params;
		if (StringUtils.isBlank(mef.wdg_pars)) {
			params = new StormWidgetParamsMeta();
		} else {
			params = JsonHelper.jsonNodeToObject(JsonHelper.parse(mef.wdg_pars), StormWidgetParamsMeta.class);
		}
		params.assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.total));
//		if (Arrays.asList("grossWeight","qtyPackages","amount_basic_currency").contains(mef.field_name)) {
//			params.assignFx("sum(['" + mef.field_name + "'])");
//		}
    switch (mef.field_name) {
      case "dateDue":
        mef.wdg_name = StormColumn.widget.text.name();
        mef.data_type = ScmoDataType.STRING_80.name();
        break;
      case "totalServicesAmountBasicCurrency":
      case "totalServicesAmount":
        params.assignIconConfig(null);
        break;
    }
		mef.wdg_pars = params.toJson();
	}

	@Override
	public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, Contexts contextWp, List<? extends StormEntity> data) {
		Map<String, Object> res = new HashMap<>();
		BigDecimal totalGrossWeight = BigDecimal.ZERO;
		Integer totalQtyPackages = 0;
		BigDecimal totalAmount = BigDecimal.ZERO;
		BigDecimal totalAmountBasicCurrency = BigDecimal.ZERO;
    BigDecimal sumTotalAmountBasicCurrency = ZERO;
    BigDecimal sumTotalServicesAmount = ZERO;
		if (data != null) {
			Boolean calculateTotalAmount = true;
			Long currencyId = EMPTY_ID;
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<TransportationDocumentLine> fullData = StormEntity.asList(TransportationDocumentLine.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (TransportationDocumentLine model : fullData) {
				if (model.grossWeight != null) {
					totalGrossWeight = totalGrossWeight.add(model.grossWeight);
				}
				if (model.qtyPackages != null) {
					totalQtyPackages = totalQtyPackages + model.qtyPackages;
				}
				if (calculateTotalAmount) {
					if (Objects.equals(currencyId, EMPTY_ID) || Objects.equals(currencyId, model.currency_id)) {
						currencyId = model.currency_id;
						if (model.amount != null) {
							totalAmount = totalAmount.add(model.amount);
						}
					} else {
						// Разные валюты - не считаем
						calculateTotalAmount = false;
						totalAmount = null;
					}
				}
				if (model.amount_basic_currency != null) {
					totalAmountBasicCurrency = totalAmountBasicCurrency.add(model.amount_basic_currency);
				}
        if (model.totalServicesAmountBasicCurrency != null) {
          sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(model.totalServicesAmountBasicCurrency);
        }
        if (model.totalServicesAmount != null) {
          sumTotalServicesAmount = sumTotalServicesAmount.add(model.totalServicesAmount);
        }
			}
		}
		res.put("dateDue", "Итого");
		res.put("grossWeight", (totalGrossWeight.compareTo(BigDecimal.ZERO) == 0 ? null : totalGrossWeight));
		res.put("qtyPackages", (totalQtyPackages == 0 ? null : totalQtyPackages));
		res.put("amount", (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0 ? null : totalAmount));
		res.put("amount_basic_currency", (totalAmountBasicCurrency.compareTo(BigDecimal.ZERO) == 0 ? null : totalAmountBasicCurrency));
    res.put("totalServicesAmountBasicCurrency", (sumTotalAmountBasicCurrency.compareTo(ZERO) == 0 ? null : sumTotalAmountBasicCurrency));
    res.put("totalServicesAmount", (sumTotalServicesAmount.compareTo(BigDecimal.ZERO) == 0 ? null : sumTotalServicesAmount));
		return res;
	}

  public String findReceiverNameAndTaxpayerNumberAndLegalAddress() {
    if (this.receiver_id == null) {
      return null;
    }
    ContractorEntity receiver = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorEntity.class, this.receiver_id), null);
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(receiver);
  }

  public String findShipperNameAndTaxpayerNumberAndLegalAddress() {
    if (this.shipper_id == null) {
      return null;
    }
    ContractorEntity shipper = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorEntity.class, this.shipper_id), null);
    return findNameAndTaxpayerNumberAndLegalAddressByContractor(shipper);
  }

  private String findNameAndTaxpayerNumberAndLegalAddressByContractor(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String nameAndTaxpayerNumber = findNameAndTaxpayerNumberByContractor(contractor);
    String legalAddress = null;
    if (contractor != null) {
      ContractorAddressEntity address = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery("select e from ContractorAddressEntity e " +
                      "where e.contractor.id =:cId and e.addressType =:type", ContractorAddressEntity.class)
              .setParameter("cId", contractor.getId())
              .setParameter("type", ContractorAddressEntity.ADDRESS_TYPE.LEGAL)
              .getResultStream().findAny().orElse(null), null);
      legalAddress = address != null ? address.getFullAddress() : null;
    }
    if (!nameAndTaxpayerNumber.equals("")) {
      builder.append(nameAndTaxpayerNumber);
    }
    if (legalAddress != null) {
      builder.append(", ").append(legalAddress);
    }
    return builder.toString();
  }

  public String findShipperNameAndTaxpayerNumber() {
    if (this.shipper_id == null) {
      return null;
    }
    ContractorEntity shipper = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorEntity.class, this.shipper_id), null);
    return findNameAndTaxpayerNumberByContractor(shipper);
  }

  private String findNameAndTaxpayerNumberByContractor(ContractorEntity contractor) {
    StringBuilder builder = new StringBuilder();
    String name = null;
    String taxpayerNumber = null;
    if (contractor != null) {
      name = String.format("\"%s\"", contractor.getName());
      taxpayerNumber = contractor.getTaxpayerNumber() != null ? "ИНН № " + contractor.getTaxpayerNumber() : null;
    }
    if (name != null) {
      builder.append(name);
    }
    if (taxpayerNumber != null) {
      builder.append(", ").append(taxpayerNumber);
    }
    return builder.toString();
  }

  public String findReceiverAddress() {
    if (this.receiverAddress_id == null) {
      return null;
    }
    ContractorAddressEntity address = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, this.receiverAddress_id), null);
    return address.getFullAddress();
  }

  public String findShipperAddress() {
    if (this.shipperAddress_id == null) {
      return null;
    }
    ContractorAddressEntity address = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((em, locale) -> em.find(ContractorAddressEntity.class, this.shipperAddress_id), null);
    return address.getFullAddress();
  }

  public String findContainerPlaceTypeQtyPackages() {
    Map<String, Integer> containerPlaceTypeQtyPackages = new HashMap<>();

    List<LeverageDocumentPackageEntity> packages = getDataSource().executeInCommonTransaction((entityManager, locale) ->
            entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                            "where p.document.id =:docId and p.logisticsOrder.id =:loId", LeverageDocumentPackageEntity.class)
                    .setParameter("docId", this.document_id)
                    .setParameter("loId", this.logisticsorder_id)
                    .getResultList(), null);
    for (LeverageDocumentPackageEntity pack : packages) {

      Long containerId = pack.getContainer() != null ? pack.getContainer().getId() : null;
      Container container = Container.findByID(Container.class, containerId);
      String key = null;
      Integer qty = pack.getQty() != null ? pack.getQty() : 0;
      if (container != null) {
        key = container.containerPlaceType;
      }
      if (containerPlaceTypeQtyPackages.containsKey(key)) {
        containerPlaceTypeQtyPackages.put(key, containerPlaceTypeQtyPackages.get(key) + qty);
      } else {
        containerPlaceTypeQtyPackages.put(key, qty);
      }
    }
    return containerPlaceTypeQtyPackages.entrySet().stream()
            .map(pair -> pair.getKey() + " - " + pair.getValue())
            .sorted()
            .collect(Collectors.joining(",\n "));
  }

  public String findAmount() {
    BigDecimal amount = BigDecimal.ZERO;
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    if (this.logisticsorder_id != null) {

      List<LogisticsOrderInvoiceEntity> invoices = Storm.getBean(IDataSource.class)
              .executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery("select e from LogisticsOrderInvoiceEntity e " +
                              "where e.logisticsOrder.id = :id", LogisticsOrderInvoiceEntity.class)
                      .setParameter("id", this.logisticsorder_id)
                      .getResultList(), null);
      Set<Long> currencies = new HashSet<>();
      BigDecimal sumTotalAmount = BigDecimal.ZERO;
      BigDecimal sumTotalAmountBasicCurrency = BigDecimal.ZERO;
      for (LogisticsOrderInvoiceEntity invoice : invoices) {
        CurrencyEntity currency = invoice.getCurrency();
        if (currency != null) {
          currencies.add(currency.getId());
        }
        BigDecimal totalAmount = invoice.getTotalAmount();
        if (totalAmount != null) {
          sumTotalAmount = sumTotalAmount.add(totalAmount);
        }
        BigDecimal totalAmountBasicCurrency = invoice.getTotalAmountBasicCurrency();
        if (totalAmountBasicCurrency != null) {
          sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(totalAmountBasicCurrency);
        }
      }
      amount = currencies.size() == 1 ? sumTotalAmount : sumTotalAmountBasicCurrency;
    }
    return decimalFormatter.format(amount.setScale(2, RoundingMode.HALF_UP));
  }

  public String findCargoCharacteristics(String contractorOrderNumberWithDate) {
    StringBuilder totalCargoCharacteristics = new StringBuilder();
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    DecimalFormat decimalFormatterVolume = new DecimalFormat("###,##0.000");
    List<LeverageDocumentPackageEntity> packs = Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) -> entityManager.createQuery("select p from LeverageDocumentPackageEntity p " +
                    "where p.logisticsOrder.id =:loId and p.document.id =:docId", LeverageDocumentPackageEntity.class)
            .setParameter("loId", this.logisticsorder_id)
            .setParameter("docId", this.document_id)
            .getResultList(), null);
    LinkedList<LeverageDocumentPackageEntity> lst = new LinkedList<>(packs);
    while (!lst.isEmpty()) {
      LeverageDocumentPackageEntity pack = lst.poll();
      List<LeverageDocumentPackageEntity> packsLike = lst.stream()
              .filter(packInternal -> Objects.equals(packInternal.getContainer(), pack.getContainer()))
              .filter(packInternal -> Objects.equals(packInternal.getGrossWeight(), pack.getGrossWeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimHeight(), pack.getDimHeight()))
              .filter(packInternal -> Objects.equals(packInternal.getDimLength(), pack.getDimLength()))
              .filter(packInternal -> Objects.equals(packInternal.getDimWidth(), pack.getDimWidth()))
              .collect(Collectors.toList());
      lst.removeIf(packsLike::contains);
      packsLike.add(pack);

      int qtyPackages = packsLike.stream().mapToInt(LeverageDocumentPackageEntity::getQty).sum();
      BigDecimal length = pack.getDimLength() != null ? pack.getDimLength().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal width = pack.getDimWidth() != null ? pack.getDimWidth().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      BigDecimal height = pack.getDimHeight() != null ? pack.getDimHeight().setScale(2, RoundingMode.UP) : BigDecimal.ZERO;
      String totalVolume = decimalFormatterVolume.format((length.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(width.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(height.divide(BigDecimal.valueOf(1000), RoundingMode.UP))
              .multiply(BigDecimal.valueOf(qtyPackages)).setScale(3, RoundingMode.UP));
      String lengthString = decimalFormatter.format(length);
      String widthString = decimalFormatter.format(width);
      String heightString = decimalFormatter.format(height);
      String dimensions = String.format("%s мм х %s мм х %s мм x", lengthString, widthString, heightString);
      String totalGrossWeight = decimalFormatter.format(packsLike.stream().map(LeverageDocumentPackageEntity::getTotalGrossWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
      String totalNetWeight = decimalFormatter.format(packsLike.stream().map(LeverageDocumentPackageEntity::getTotalNetWeight).filter(Objects::nonNull)
              .reduce(BigDecimal::add).orElse(BigDecimal.ZERO));

      String cargoCharacteristics = String.format("%s кг (нетто) / %s кг (брутто) ; %s %s мест; объем: %s м³\n",
              totalNetWeight, totalGrossWeight, dimensions, qtyPackages, totalVolume);

      totalCargoCharacteristics.append(cargoCharacteristics);
    }

    totalCargoCharacteristics.append("\n");
    totalCargoCharacteristics.append(contractorOrderNumberWithDate);
    return totalCargoCharacteristics.toString();
  }

  public String findRoute() {
    String shipperAddress = findFullAddress(this.shipperAddress_id) != null ? findFullAddress(this.shipperAddress_id) : null;
    String receiverAddress = findFullAddress(this.receiverAddress_id) != null ? findFullAddress(this.receiverAddress_id) : null;
    return shipperAddress != null && receiverAddress != null ? shipperAddress + " - \n" + receiverAddress : "";
  }

  public String findFullAddress(Long address_id) {
    if (address_id == null) {
      return null;
    }
    ContractorAddressEntity address = Storm.getBean(IDataSource.class)
            .executeInCommonTransaction((entityManager, locale) -> entityManager.find(ContractorAddressEntity.class, address_id), null);
    return address != null ? address.getFullAddress() : null;
  }

  public String findShipmentInformation(String delimiter) {
    LogisticsOrderEntity lo = getDataSource().executeInCommonTransaction((entityManager, locale) -> entityManager.find(LogisticsOrderEntity.class, this.logisticsorder_id), null);
    String isFragile = this.fragile != null && this.fragile ? "Хрупкий" : null;
    String isProneToBroke = this.prone_to_broke != null && this.prone_to_broke ? "Подвержен бою" : null;
    String isDoNotTilt = this.do_not_tilt != null && this.do_not_tilt ? "Не кантовать" : null;
    String hazardClassNames = lo != null && lo.getHazardClass() != null && lo.getHazardClass().getUnNumber() != null ? "Класс опасности - " + lo.getHazardClass().getUnNumber() : null;
    String numberStackingTiers = lo != null && lo.getNumberStackingTiers() != null ? "Кол-во ярусов штабелирования - " + lo.getNumberStackingTiers() : null;
    String temperatureMin = lo != null && lo.getTemperatureMin() != null ? "Минимальная t, °C: " + lo.getTemperatureMin().toPlainString() : null;
    String temperatureMax = lo != null && lo.getTemperatureMax() != null ? "Максимальная t, °C: " + lo.getTemperatureMax().toPlainString() : null;
    StringBuilder stringBuilder = new StringBuilder();
    if (isFragile != null) {
      stringBuilder.append(isFragile).append(delimiter);
    }
    if (isProneToBroke != null) {
      stringBuilder.append(isProneToBroke).append(delimiter);
    }
    if (isDoNotTilt != null) {
      stringBuilder.append(isDoNotTilt).append(delimiter);
    }
    if (hazardClassNames != null) {
      stringBuilder.append(hazardClassNames).append(delimiter);
    }
    if (numberStackingTiers != null) {
      stringBuilder.append(numberStackingTiers).append(delimiter);
    }
    if (temperatureMin != null) {
      stringBuilder.append(temperatureMin).append(delimiter);
    }
    if (temperatureMax != null) {
      stringBuilder.append(temperatureMax).append(delimiter);
    }
    String shipmentInformation = stringBuilder.toString();
    if (shipmentInformation.contains(STR_COMMA)) {
      return shipmentInformation.substring(0, shipmentInformation.lastIndexOf(STR_COMMA));
    }
    return shipmentInformation;
  }
}
