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

import org.springframework.context.ApplicationContext;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Objects;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
public class TransportationDocumentLine extends TransportationLog implements IWorkflowObjectLine {

  public final static String ERR_SHIPPER = "Shipper does not correspond to the document.";
  public final static String ERR_SHIPPER_ADDRESS = "Shipper's address does not correspond to the document.";
  public final static String ERR_RECEIVER = "Receiver does not correspond to the document.";
  public final static String ERR_RECEIVER_ADDRESS = "Receiver's address does not correspond to the document.";
  public final static String ERR_TRANSPORTATION_TYPE = "Transportation type does not correspond to the document.";
  public final static String ERR_CONTRACTOR = "Contractor does not correspond to the document.";
  public final static String ERR_CONTRACT = "Contract does not correspond to the document.";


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
  }

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "Заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 30, useOnEdit = false)
  @StormLang(ru = "№ плеча", en = "#")
  @StormEntityRef(lazyLinkTo = TransportationLog.class)
  @StormValidator(screenRequired = true)
  public Long transportationLog_id;

  @StormColumn(orderNum = 100, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза в рублях по курсу на дату отгрузки", en = "Amount in basic currency")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 110, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость транспортировки", en = "Transportation percent")
  public BigDecimal transportation_percent;


  /* Особые требования */
  @StormColumn(orderNum = 700, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormJPA("logisticsorder_fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 710, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormJPA("logisticsorder_proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormJPA("logisticsorder_doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, useOnEdit = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormEntityRef(lazyLinkTo = DangerClasses.class, isMultiple = true)
  @StormJPA("logisticsorder_hazardClass_id")
  public Long hazard_class_id;

  @StormColumn(orderNum = 740, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormJPA("logisticsorder_numberStackingTiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 750, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormJPA("logisticsorder_temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 760, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormJPA("logisticsorder_temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 770, useOnEdit = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormJPA("logisticsorder_note")
  public String note;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    mef.use_on_table = true;
    mef.show_on_table = true;
    mef.use_on_edit = false;
    switch (mef.field_name) {
      case "logisticsorder_id":
      case "logisticsOrderType_id":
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
        break;
      case "shipmentName":
        mef.order_num = 10;
        break;
      case "dateStart":
        mef.order_num = 40;
        break;
      case "dateDue":
        mef.order_num = 50;
        break;
      case "grossWeight":
        mef.order_num = 60;
        break;
      case "qtyPackages":
        mef.order_num = 70;
        break;
      case "amount":
        mef.order_num = 80;
        mef.columnNameRU = "Стоимость груза";
        break;
      case "currency_id":
        mef.order_num = 90;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    if (colSearch != null && colSearch.hasElements()) {
      colSearch.deleteSearchElement("showInTransportationLog");
      colSearch.deleteSearchElement("bomLevel");
      colSearch.deleteSearchElement("serviceType_id");
    }
    return colSearch;
  }

  @Override
  public StormResult validateBeforeSave(UserBase usr, boolean isSilent, StormWidgetParamsMeta.Contexts contextWp) {
    StormResult res = StormResult.emptySuccess();
    if (this.isJustCreated) {
      TransportationDocument document = StormEntity.findByID(TransportationDocument.class, this.document_id);
      JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.transportationLog_id);
      if (document == null || jobLeverage == null) {
        return StormResult.dbError(StormResult.Action.SAVE, usr, isSilent, this.presentAsSingleString());
      }
      if (!Objects.equals(document.shipper_id, jobLeverage.shipper_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_SHIPPER, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (!Objects.equals(document.shipperAddress_id, jobLeverage.shipperAddress_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_SHIPPER_ADDRESS, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (!Objects.equals(document.receiver_id, jobLeverage.receiver_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_RECEIVER, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (!Objects.equals(document.receiverAddress_id, jobLeverage.receiverAddress_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_RECEIVER_ADDRESS, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (!Objects.equals(document.transportationType_id, jobLeverage.transportationType_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_TRANSPORTATION_TYPE, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (document.contractor_id != null && jobLeverage.contractor_id != null &&
        !Objects.equals(document.contractor_id, jobLeverage.contractor_id)) {
        return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
          ERR_CONTRACTOR, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
      }
      if (document.contract_id != null && jobLeverage.contract_id != null &&
        !Objects.equals(document.contract_id, jobLeverage.contract_id)) {
        Contract docContract = StormEntity.findByIDRO(Contract.class, document.contract_id);
        Contract lvgContract = StormEntity.findByIDRO(Contract.class, jobLeverage.contract_id);
        if (!Objects.equals(
          ScmoTools.coalesce(docContract.top_contract_id.getVal(docContract).val, document.contract_id),
          ScmoTools.coalesce(lvgContract.top_contract_id.getVal(docContract).val, jobLeverage.contract_id)
        )) {
          return StormResult.validationError(StormResult.Action.SAVE, usr, isSilent,
            ERR_CONTRACT, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString());
        }
      }
    }
    return res;
  }

  @Override
  public StormResult save(UserBase usr, boolean isSilent, boolean disableSec, StormWidgetParamsMeta.Contexts contextWp) {
    StormResult res = this.validateBeforeSave(usr, isSilent, contextWp);
    if (!res.wasSuccessful()) {
      return res;
    }
    if (this.isJustCreated && this.transportationLog_id != null && this.document_id != null) {
      JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.transportationLog_id);
      jobLeverage.document_id = this.document_id;
      jobLeverage.contractor_id = ScmoTools.coalesce(jobLeverage.contractor_id, this.contractor_id);
      jobLeverage.contract_id = ScmoTools.coalesce(jobLeverage.contract_id, this.contract_id);
      res = jobLeverage.save(usr, isSilent, disableSec, contextWp);
    }
    return res;
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    if (this.jobComponentLogistic_id != null) {
      JobComponentLogisticEntity jcl = em.find(JobComponentLogisticEntity.class, this.jobComponentLogistic_id);
      if (jcl != null) {
        jcl.setDocument(null);
      }
    }
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id");
    }
    TransportationDocument parent = StormEntity.findByID(TransportationDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

}
