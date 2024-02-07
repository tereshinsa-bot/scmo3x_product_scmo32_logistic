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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationDocumentEntity;
import ru.rightstep.logistic.models.scmo_jm.TransportationLogConf;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormModalAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = SHIPPER_RECEIVER, ru = "Грузоотправитель&Грузополучатель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = DATES, ru = "Даты", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = EXECUTOR, ru = "Исполнитель", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = TRANSPORTATION, ru = "Транспортировка", type = StormFieldGroupDef.GroupType.PANE, orderNum = 1005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация в ДИ")
@StormFieldGroupDef(fieldGroupName = SHIPMENT_INFORMATION, ru = "Особые требования")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormLang(ru = "Документы исполнения", en = "Transportation documents")
@StormEntityConfig(disableCreate = true, disableCopy = true)
public class TransportationDocument extends LeverageDocument {

  public static final String SHIPPER_RECEIVER = "Shipper&Receiver";
  public static final String DATES = "Dates";
  public static final String EXECUTOR = "Executor";
  public static final String TRANSPORTATION = "Transportation";
  public static final String LINES = "Lines";
  public static final String PACKAGES = "Packages";
  public static final String SHIPMENT_INFORMATION = "Special requirements";

  public static final String CONSOLIDATE_DOCUMENTS_ACTION = "consolidateDocuments";
  public static final String UPDATE_PACKAGES_ACTION = "updatePackages";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION), "Консолидировать", "Consolidate documents");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), UPDATE_PACKAGES_ACTION), "Перенести данные тарных мест", "Update packages");
  }


  /* Особые требования */
  @StormColumn(orderNum = 700, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean fragile;

  @StormColumn(orderNum = 710, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 720, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 730, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  @StormEntityRef(lazyLinkTo = DangerClasses.class, isMultiple = true)
  public String hazard_class_ids;

  @StormColumn(orderNum = 740, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 750, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 760, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 770, useOnEdit = false, isPersisted = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormFieldGroup(fieldGroupName = SHIPMENT_INFORMATION)
  public String note;


  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = {
        @StormEntityRef(
          lazyLinkTo = TransportationDocumentLine.class,
          backFilterJS = "bf().eqUnq('!document_id', O.id).endBf")
      }
    ))
  @StormFieldGroup(fieldGroupName = LINES)
  @StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
  public String lines;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(contextGetter = "packagesContext"),
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentPackage.class,
        backFilterJS = "bf().eqUnq('!document_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "stepRoute":
      case "auditlog":
      case "services":
      case "lines":
      case "packages":
      case "str_code":
      case "status_id":
      case "contractorNotification":
      case "transportationType_id":
      case "amount":
      case "currency_id":
      case "documentsReceived":
      case "isClosed":
      case "paidWeight":
      case "fragile":
      case "prone_to_broke":
      case "do_not_tilt":
      case "hazard_class_ids":
      case "number_stacking_tiers":
      case "temperature_min":
      case "temperature_max":
      case "note":
        break;
      case "workflowStep_id":
        mef.show_on_detail = false;
        break;
      case "created_at":
        mef.order_num = 20;
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.columnNameRU = "Дата ДИ";
        break;
      case "contractor_id":
      case "contract_id":
      case "contractorContact_id":
      case "contractorEmail":
      case "contractorPhone":
      case "contractorSignatory":
      case "contractorMandate":
      case "ownTransport":
      case "driverFullName":
      case "driverPassportSeries":
      case "driverPassportNumber":
      case "driverPassportData":
      case "driverPhone":
      case "vehicleMake":
      case "vehicleNo":
        mef.group_name = TRANSPORTATION;
        break;
      case "dateStart":
      case "dateCalcStart":
      case "dateActualStart":
      case "dateDue":
      case "dateCalcEnd":
      case "dateActualEnd":
        mef.group_name = DATES;
        break;
      case "shipper_id":
      case "shipperCountry_id":
      case "shipperAddress_id":
      case "shipperContact_id":
      case "shipperEmail":
      case "shipperPhone":
      case "receiver_id":
      case "receiverCountry_id":
      case "receiverAddress_id":
      case "receiverContact_id":
      case "receiverEmail":
      case "receiverPhone":
        mef.group_name = SHIPPER_RECEIVER;
        break;
      case "foreman_id":
      case "foreman_mlmNode_id":
      case "foremanEmail":
      case "foremanPhone":
      case "foremanSignatory":
      case "foremanMandate":
        mef.group_name = EXECUTOR;
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }
    List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<TransportationLogViewEntity>> leverageMap = em
      .createQuery("select e from TransportationLogViewEntity e where e.document.id in (:ids)", TransportationLogViewEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(l -> l.getDocument().getId()));

    for (StormEntity model : models) {
      TransportationDocument m = (TransportationDocument) model;
      if (leverageMap.containsKey(m.id)) {
        List<LogisticsOrderEntity> logisticsOrders = leverageMap.get(m.id).stream()
                .map(TransportationLogViewEntity::getLogisticsorder).filter(Objects::nonNull).collect(Collectors.toList());
        m.fragile = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getFragile()));
        m.prone_to_broke = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getProneToBroke()));
        m.do_not_tilt = logisticsOrders.stream().anyMatch(lo -> TRUE.equals(lo.getDoNotTilt()));
        m.hazard_class_ids = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getHazardClass).filter(Objects::nonNull)
                .map(hc -> hc.getId().toString()).distinct().collect(Collectors.joining(STR_COMMA));
        m.number_stacking_tiers = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getNumberStackingTiers).filter(Objects::nonNull)
                .min(Integer::compareTo).orElse(null);
        m.temperature_max = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getTemperatureMax).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(null);
        m.temperature_min = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getTemperatureMin).filter(Objects::nonNull)
                .max(BigDecimal::compareTo).orElse(null);
        m.note = logisticsOrders.stream()
                .map(LogisticsOrderEntity::getNote).filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(System.lineSeparator()));
      }
    }
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    colSearch = super.prepareSearch(usr, colSearch);
    if (colSearch == null) {
      colSearch = new Search();
    }
    SearchElement seDocClosedMode = colSearch.deleteSearchElement("!doc_closed_mode");
    if (seDocClosedMode != null) {
      String docClosedMode = seDocClosedMode.readFilterValFS(TransportationLogConf.class);
      if (TransportationLogConf.DOC_CLOSED_MODE.CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", true);
      } else if (TransportationLogConf.DOC_CLOSED_MODE.NOT_CLOSED.name().equals(docClosedMode)) {
        colSearch.eqUnquoted("isClosed", false);
      }
    }
    return colSearch;
  }

  @Override
  public void validateBeforeSave(LeverageDocumentEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    this.documentType = DOCUMENT_TYPE.TR.name();
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    ApplicationContext appContext = Storm.getInstance().getApplicationContext();
    return Lists.newArrayList(
      new StormModalAction(
        CONSOLIDATE_DOCUMENTS_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), CONSOLIDATE_DOCUMENTS_ACTION)),
        ConsolidateTransportationDocumentsModal.class
      ),

      new StormModalAction(
        UPDATE_PACKAGES_ACTION,
        new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), UPDATE_PACKAGES_ACTION)),
        UpdatePackageFromOrderModal.class
      )
    );
  }

  public List<TransportationDocumentLine> lstTransportationDocumentLine() {
    return StormEntity.asList(TransportationDocumentLine.class, null, "",
      new Search().eqUnquoted("document_id", this.id));
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstTransportationDocumentLine()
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
    return TransportationDocumentEntity.class;
  }
}
