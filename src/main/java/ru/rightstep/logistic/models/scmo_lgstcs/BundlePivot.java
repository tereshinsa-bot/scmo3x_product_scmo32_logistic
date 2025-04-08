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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.scmo.components.scmo.model.TreeModel;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.ITreeTable;
import ru.rightstep.scmo.storm.meta.StormEntityRefMeta;
import ru.rightstep.scmo.storm.meta.StormTreeTableMeta;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.BundlePivot.*;

@StormFieldGroupDef(fieldGroupName = BUNDLE, ru = "Пакет", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 1)
@StormFieldGroupDef(fieldGroupName = DOCUMENT, ru = "Документ исполнения", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 2)
@StormFieldGroupDef(fieldGroupName = CITY, ru = "Город/населенный пункт", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 3)
@StormFieldGroupDef(fieldGroupName = CONTRACTOR, ru = "ТЭК", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 4)
@StormFieldGroupDef(fieldGroupName = DRIVER, ru = "Водитель", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 5)
@StormFieldGroupDef(fieldGroupName = START_DATE, ru = "Дата отгрузки", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 6)
@StormFieldGroupDef(fieldGroupName = END_DATE, ru = "Дата доставки", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 7)
@StormFieldGroupDef(fieldGroupName = SHIPPER, ru = "Грузоотправитель", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 8)
@StormFieldGroupDef(fieldGroupName = RECEIVER, ru = "Грузополучатель", type = StormFieldGroupDef.GroupType.HEADER, orderNum = 9)
public class BundlePivot extends Bundle implements ITreeTable {

  public static final String BUNDLE = "Bundle";
  public static final String DOCUMENT = "Document";
  public static final String CONTRACTOR = "Contractor";
  public static final String DRIVER = "Driver";
  public static final String CITY = "City";
  public static final String START_DATE = "Start date";
  public static final String END_DATE = "End date";
  public static final String SHIPPER = "Shipper";
  public static final String RECEIVER = "Receiver";

  @StormColumn(orderNum = 5, useOnEdit = false)
  @StormLang(ru = "№", en = "#")
  @StormFieldGroup(headerName = BUNDLE)
  @StormEntityRef(lazyLinkTo = Bundle.class)
  @StormJPA("id")
  public Long bundle_id;

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Статус", en = "Bundle")
  @StormFieldGroup(headerName = BUNDLE)
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormJPA("status_id")
  public Long bundleStatus_id;

  @StormColumn(orderNum = 20, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "№ п/п", en = "No.")
  @StormFieldGroup(headerName = DOCUMENT)
  public Integer bundleSequence;

  @StormColumn(orderNum = 21, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "№", en = "#")
  @StormFieldGroup(headerName = DOCUMENT)
  @StormEntityRef(lazyLinkTo = TransportationDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 22, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Статус", en = "Bundle")
  @StormFieldGroup(headerName = DOCUMENT)
  @StormEntityRef(lazyLinkTo = Status.class)
  public Long documentStatus_id;

  @StormColumn(orderNum = 23, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Шаг", en = "Step")
  @StormFieldGroup(headerName = DOCUMENT)
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long documentWorkflowStep_id;

  @StormColumn(orderNum = 24, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper ")
  @StormFieldGroup(headerName = CITY)
  public String shipperCity;

  @StormColumn(orderNum = 25, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormFieldGroup(headerName = CITY)
  public String receiverCity;

  @StormColumn(orderNum = 310, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Объем (м3)", en = "Volume (m3)")
  public BigDecimal logisticsorder_packages_volum = BigDecimal.ZERO;

  @StormColumn(orderNum = 320, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  public BigDecimal logisticsorder_packages_total_gross_weight;

  @StormColumn(orderNum = 330, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  public BigDecimal logisticsorder_packages_paid_weight;

  @StormColumn(orderNum = 340, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Количество мест", en = "Number of packages")
  public Integer number_of_packages;

  @StormColumn(orderNum = 450, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза", en = "Amount basic currency")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 460, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Валюта услуг", en = "Currency of services")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long services_currency_id;

  @StormColumn(orderNum = 470, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(orderNum = 480, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount of services in basic currency with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmountBasicCurrency;


  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public String documentType;


  @JsonIgnore
  private TreeModel treeModel;

  public TreeModel getTreeModel() {
    return treeModel;
  }

  public void setTreeModel(TreeModel treeModel) {
    this.treeModel = treeModel;
  }

  @Override
  public StormTreeTableMeta expandRowMeta() {
    String bf = "bf().eqUnq('!bundle_id', O.id).endBf";

    StormEntityRefMeta ref = new StormEntityRefMeta();
    ref
      .assignLazyLink(TransportationDocumentPivot.class)
      .assignFilter(bf);
    return new StormTreeTableMeta(ref);
  }

  @Override
  public TreeModel getTreeRowInfo() {
    return treeModel;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    mef.disable_sort = true;
    switch (mef.field_name) {
      case "str_code":
      case "status_id":
        mef.use_on_table = false;
        break;
      case "contractor_id":
      case "contract_id":
      case "contractorOrderNumber":
      case "contractorNotification":
      case "contractorContact_id":
      case "contractorEmails_ids":
      case "contractorPhones_ids":
      case "contractorsignatory_id":
      case "contractormandate_id":
        mef.header_groupName = CONTRACTOR;
        break;
      case "driverContact_id":
        mef.columnNameRU = "ФИО";
        mef.header_groupName = DRIVER;
        break;
      case "driverPhones_ids":
        mef.columnNameRU = "Телефон";
        mef.header_groupName = DRIVER;
        break;
      case "transportfleet_id":
        mef.header_groupName = DRIVER;
        break;
      case "dateStart":
        mef.columnNameRU = "План";
        mef.header_groupName = START_DATE;
        break;
      case "dateActualStart":
        mef.columnNameRU = "Факт";
        mef.header_groupName = START_DATE;
        break;
      case "dateDue":
        mef.columnNameRU = "План";
        mef.header_groupName = END_DATE;
        break;
      case "dateActualEnd":
        mef.columnNameRU = "Факт";
        mef.header_groupName = END_DATE;
        break;
      case "shipper_id":
        mef.header_groupName = SHIPPER;
        break;
      case "shipperAddress_id":
        mef.header_groupName = SHIPPER;
        break;
      case "receiver_id":
        mef.header_groupName = RECEIVER;
        break;
      case "receiverAddress_id":
        mef.header_groupName = RECEIVER;
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends BundleEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();

    Map<Long, List<LeverageDocumentPackageEntity>> mapPackages = entities.stream()
      .map(BundleEntity::getDocuments).filter(Objects::nonNull)
      .flatMap(Collection::stream)
      .map(LeverageDocumentEntity::getLeverageDocumentPackages).filter(Objects::nonNull)
      .flatMap(Collection::stream)
      .collect(Collectors.groupingBy(pck -> pck.getDocument().getBundle().getId()));

    Map<Long, List<LeverageDocumentEntity>> mapDoc = entities.stream()
      .map(BundleEntity::getDocuments).filter(Objects::nonNull)
      .flatMap(Collection::stream)
      .collect(Collectors.groupingBy(doc -> doc.getBundle().getId()));
    List<Long> docIds = mapDoc.values().parallelStream()
      .flatMap(Collection::stream)
      .map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, BigDecimal> amountMap = invoiceService.getSumAmountBasicCurrencyByDocument(docIds, systemParams.currency_id);

    Map<Long, Long> currencyMap = entities.stream()
      .filter(b -> b.getServicesCurrency() != null)
      .collect(Collectors.toMap(EntityBase::getId, b -> b.getServicesCurrency().getId()));

    Map<Long, List<LeverageDocumentPackageEntity>> pckMap = entities.stream()
      .filter(bundle -> bundle.getDocuments() != null && !bundle.getDocuments().isEmpty())
      .collect(Collectors.toMap(EntityBase::getId,
        bundle -> bundle.getDocuments().stream()
          .map(LeverageDocumentEntity::getLeverageDocumentPackages).filter(Objects::nonNull)
          .flatMap(Collection::stream)
          .collect(Collectors.toList()),
        (f, s) -> f));

    for (StormEntity model : models) {
      BundlePivot m = (BundlePivot) model;

      if (mapPackages.containsKey(m.id)) {
        List<LeverageDocumentPackageEntity> pcks = mapPackages.get(m.id);
        m.logisticsorder_packages_volum = pcks.stream()
          .map(pck -> pck.getVolume().setScale(3, RoundingMode.HALF_UP))
          .reduce(BigDecimal.ZERO, BigDecimal::add);
        m.logisticsorder_packages_paid_weight = pcks.stream()
          .map(LeverageDocumentPackageEntity::getPaidWeight).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        m.logisticsorder_packages_total_gross_weight = pcks.stream()
          .map(LeverageDocumentPackageEntity::getTotalGrossWeight).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        m.number_of_packages = pcks.size();
        if (mapDoc.containsKey(m.id)) {
          m.amount_basic_currency = mapDoc.get(m.id).stream()
            .map(doc -> amountMap.get(doc.getId())).filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        m.services_currency_id = currencyMap.get(m.id);
        if (pckMap.containsKey(model.id)) {
          m.totalServicesAmountBasicCurrency = pckMap.get(model.id).parallelStream()
            .map(LeverageDocumentPackageEntity::getTotalServicesAmountBasicCurrency).filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
          m.totalServicesAmount = pckMap.get(model.id).parallelStream()
            .map(LeverageDocumentPackageEntity::getTotalServicesAmount).filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
      }

      // Модель для элемента дерева
      TreeModel tree = new TreeModel();
      tree.setParentId(null);
      tree.setHasChildren(true);
      tree.set_leafNode(false);
      m.setTreeModel(tree);
    }
  }

}
