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

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.permissions.SecurityACLs;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ContractorPackageService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.IScmoSecurity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.SearchElement;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.ICanLoadFromExcel;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.math.BigDecimal.ZERO;
import static ru.rightstep.scmo.utils.ScmoTools.coalesce;

@StormLang(ru = "Тарные места", en = "Packages")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class LogisticsOrderPackages extends StormEntityJPA<LogisticsOrderPackagesEntity> implements IHaveTableFooter, IWorkflowObjectLine, ITreeView, ICanLoadFromExcel {

  public static final String CONTEXT_MODE = "mode";
  public static final String DISABLE_EDIT = "DisableEdit";

  @StormColumn(orderNum = 10, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20, useOnEdit = false, useOnLookup = true, useInSingleString = true)
  @StormLang(ru = "№", en = "#")
  public Integer number;

  @StormColumn(orderNum = 25, useOnCreate = true, useOnLookup = true)
  @StormLang(ru = "Идентификатор", en = "Identifier")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, screenRequired = true)
  @StormJPA("code")
  public String str_code;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Тип тарного места", en = "Container")
  @StormEntityRef(lazyLinkTo = Container.class)
  @StormValidator(required = true, screenRequired = true)
  public Long container_id;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Длина (мм)", en = "Length (mm)")
  @StormValidator(valGE = 0, required = true, screenRequired = true)
  @StormJPA("dimLength")
  public BigDecimal dim_length;

  @StormColumn(orderNum = 50, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Ширина (мм)", en = "Width (mm)")
  @StormValidator(valGE = 0, required = true, screenRequired = true)
  @StormJPA("dimWidth")
  public BigDecimal dim_width;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Высота (мм)", en = "Height (mm)")
  @StormValidator(valGE = 0, required = true, screenRequired = true)
  @StormJPA("dimHeight")
  public BigDecimal dim_height;

  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Вес НЕТТО (кг)", en = "Net weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("netWeight")
  public BigDecimal net_weight;

  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormValidator(valGE = 0,
    js = "function (x,o,oo) { return " +
      "Number(x.gross_weight) >= Number(x.net_weight) || !x.gross_weight || !x.net_weight ? true " +
      ": \"@{order min <= order max_@@_Вес БРУТТО должен быть не меньше веса НЕТТО}@\";}")
  @StormJPA("grossWeight")
  public BigDecimal gross_weight;

  @StormColumn(orderNum = 90, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Кол-во мест", en = "Number of units")
  @StormValidator(valGE = 0)
  public Integer qty = 1;

  @StormColumn(orderNum = 100, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Общий вес НЕТТО (кг)", en = "Total net weight (kg)")
  @StormJPA(value = "totalNetWeight", fieldExpression = @StormJPAFunction(expression = "{0} * {1}", fields = {"netWeight", "qty"}))
  public BigDecimal total_net_weight;

  @StormColumn(orderNum = 110, useOnEdit = false, showOnTable = false)
  @StormLang(ru = "Общий вес БРУТТО (кг)", en = "Total gross weight (kg)")
  @StormJPA(value = "totalGrossWeight", fieldExpression = @StormJPAFunction(expression = "{0} * {1}", fields = {"grossWeight", "qty"}))
  public BigDecimal total_gross_weight;

  @StormColumn(orderNum = 120, useOnEdit = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("paidWeight")
  public BigDecimal paid_weight;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "Идентификатор тарного места", en = "Container identifier")
  public String containerIdentifier;

  @StormColumn(orderNum = 140, useOnCreate = true, useOnCopy = true, useOnEdit = false, useOnTable = false, showOnTable = false, isPersisted = false, refreshFormOnChange = true)
  @StormLang(ru = "Реестр тарных мест", en = "Package registry")
  @StormEntityRef(
    lazyLinkTo = ContractorPackage.class,
    lookupShowColumns = {"container_id", "dim_length", "dim_width", "dim_height"},
    backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf"
  )
  public Long package_registry;

  @StormColumn(orderNum = 150, useOnTable = false, showOnTable = false, showOnDetail = false, useOnCreate = true, useOnCopy = true, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 300, isPersisted = false, useOnEdit = false)
  @StormLang(ru = "Объем (м³)", en = "Volume (m³)")
  public BigDecimal volume = BigDecimal.ZERO;

  @StormColumn(orderNum = 440, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!logisticsorderPackage_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmountBasicCurrency;

  @StormColumn(orderNum = 580, useOnEdit = false, showOnDetail = false, isPersisted = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackage.class,
      backFilterJS = "bf().eqUnq('!logisticsorderPackage_id', O.id).endBf",
      tabLang = @StormLang(ru = "Тарные места", en = "Packages")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Отметка", en = "Mark")
  public Boolean mark = true;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("logisticsOrder_programClassification_id")
  public Long programClassification_id; //может использоваться в специфике

  public Long fromDocPackage_id; //тарное место ДИ (источник изменений)
  public Long fromDocument_id; //ДИ (источник изменений)


  @Override
	public Long getWorkflowStep_id(Search colSearch) {
		Long parentId = this.logisticsorder_id;
		if (parentId==null && colSearch!=null) {
      parentId = Optional.of(colSearch)
        .map(cs -> cs.getSearchElement("!logisticsorder_id", Eq.class))
        .map(SearchElement::readFilterUnq).map(Long::parseLong).orElse(null);
    }
		LogisticsOrder parent = StormEntity.findByID(LogisticsOrder.class, parentId);
		return (parent==null) ? null : parent.getWorkflowStep_id();
	}

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!logisticsorder_id", id);
	}

  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    LogisticsOrderPackages model = (LogisticsOrderPackages) super.initRecord(copyFromId, usr, locale);
    model.str_code = model.getNextNumber().toString();
    if (model.logisticsorder_id != null) {
      LogisticsOrder lo = StormEntity.findByIDRO(LogisticsOrder.class, model.logisticsorder_id);
      if (lo != null) {
        model.contractor_id = lo.supplier_id;
      }
    }
    return model;
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LogisticsOrderPackagesEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }
    Map<Long, Long> contractorByPackId = entities.stream()
      .filter(e -> e.getLogisticsOrder() != null && e.getLogisticsOrder().getSupplier() != null)
      .collect(Collectors.toMap(EntityBase::getId, e -> e.getLogisticsOrder().getSupplier().getId()));
    List<Long> ids = entities.parallelStream().map(EntityBase::getId).collect(Collectors.toList());
    Map<Long, List<LeverageDocumentPackageEntity>> pckMap = em
      .createQuery("select e from LeverageDocumentPackageEntity e " +
        "where e.logisticsorderPackage.id in (:ids)", LeverageDocumentPackageEntity.class)
      .setParameter("ids", ids)
      .getResultStream()
      .collect(Collectors.groupingBy(pck -> pck.getLogisticsorderPackage().getId()));
    for (StormEntity model : models) {
      LogisticsOrderPackages m = (LogisticsOrderPackages) model;
      m.contractor_id = contractorByPackId.get(model.id);
      BigDecimal lengthMetre = m.dim_length != null ? m.dim_length : BigDecimal.ZERO;
      BigDecimal widthMetre = m.dim_width != null ? m.dim_width : BigDecimal.ZERO;
      BigDecimal heightMetre = m.dim_height != null ? m.dim_height : BigDecimal.ZERO;
      BigDecimal volume = lengthMetre.multiply(widthMetre).multiply(heightMetre).divide(new BigDecimal(1000000000), RoundingMode.HALF_UP);
      m.volume = volume.setScale(3, RoundingMode.HALF_UP);
      if (pckMap.containsKey(model.id)) {
        List<LeverageDocumentPackageEntity> pcks = pckMap.get(model.id);
        m.totalServicesAmountBasicCurrency = pcks.stream()
          .map(LeverageDocumentPackageEntity::getTotalServicesAmountBasicCurrency).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
        m.totalServicesAmount = pcks.stream()
          .map(LeverageDocumentPackageEntity::getTotalServicesAmount).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
      }
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isNotEmptyId(entId)) {
      boolean markCanEdit = getDataSource().executeInCommonTransaction((em, l) -> {
        LogisticsOrderEntity lo = em.find(LogisticsOrderEntity.class, this.logisticsorder_id);
        if (lo == null || lo.getJcLogViews() == null) {
          return false;
        }
        return lo.getJcLogViews().stream()
          .map(JobComponentLogisticViewEntity::getJobComponentLogistic).filter(Objects::nonNull)
          .map(JobComponentLogisticEntity::getDocuments).filter(Objects::nonNull)
          .flatMap(Collection::stream)
          .noneMatch(doc
            -> LeverageDocument.DOCUMENT_TYPE.SH.equals(doc.getDocumentType())
            && doc.getStatus() != null && doc.getStatus().getIsApproving());
      }, null);
      mefs.forEach(col -> {
        switch (col.field_name) {
          case "mark":
            col.use_on_edit = markCanEdit;
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    if ("package_registry".equals(fieldName)) {
      if (this.package_registry != null) {
        ContractorPackage cp = StormEntity.findByIDRO(ContractorPackage.class, this.package_registry);
        if (cp != null) {
          this.container_id = cp.container_id;
          this.dim_length = cp.dim_length;
          this.dim_width = cp.dim_width;
          this.dim_height = cp.dim_height;
        }
      }
    }
    return cols;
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

    mef.wdg_pars = params.toJson();
  }

  @Override
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    Integer count = 0;
    Integer sumQty = 0;
    BigDecimal sumNetWeight = BigDecimal.ZERO;
    BigDecimal sumGrossWeight = BigDecimal.ZERO;
    BigDecimal sumTotalNetWeight = BigDecimal.ZERO;
    BigDecimal sumTotalGrossWeight = BigDecimal.ZERO;
    BigDecimal sumPaidWeight = BigDecimal.ZERO;
    BigDecimal sumVolume = BigDecimal.ZERO;
    BigDecimal sumTotalAmountBasicCurrency = BigDecimal.ZERO;
    BigDecimal sumTotalServicesAmount = ZERO;
    res.put("gross_weight", "Итого");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<LogisticsOrderPackages> fullData = StormEntity.asList(LogisticsOrderPackages.class, usr, "", colSearch); //сортировка здесь не имеет значения
      count = fullData.size();
      for (LogisticsOrderPackages model : fullData) {
        if (model.qty != null) {
          sumQty += model.qty;
        }
        if (model.net_weight != null) {
          sumNetWeight = sumNetWeight.add(model.net_weight);
        }
        if (model.gross_weight != null) {
          sumGrossWeight = sumGrossWeight.add(model.gross_weight);
        }
        if (model.total_net_weight != null) {
          sumTotalNetWeight = sumTotalNetWeight.add(model.total_net_weight);
        }
        if (model.total_gross_weight != null) {
          sumTotalGrossWeight = sumTotalGrossWeight.add(model.total_gross_weight);
        }
        if (model.paid_weight != null) {
          sumPaidWeight = sumPaidWeight.add(model.paid_weight);
        }
        if (model.volume != null) {
          sumVolume = sumVolume.add(model.volume);
        }
        if (model.totalServicesAmountBasicCurrency != null) {
          sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(model.totalServicesAmountBasicCurrency);
        }
        if (model.totalServicesAmount != null) {
          sumTotalServicesAmount = sumTotalServicesAmount.add(model.totalServicesAmount);
        }
      }
    }
    res.put("qty", sumQty);
    res.put("net_weight", sumNetWeight);
    res.put("gross_weight", sumGrossWeight);
    res.put("total_net_weight", sumTotalNetWeight);
    res.put("total_gross_weight", sumTotalGrossWeight);
    res.put("paid_weight", sumPaidWeight);
    res.put("volume", sumVolume);
    res.put("number", String.format("Итого тарных мест %s", count));
    res.put("totalServicesAmountBasicCurrency", (sumTotalAmountBasicCurrency.compareTo(BigDecimal.ZERO) == 0 ? null : sumTotalAmountBasicCurrency));
    res.put("totalServicesAmount", (sumTotalServicesAmount.compareTo(BigDecimal.ZERO) == 0 ? null : sumTotalServicesAmount));
    return res;
  }

  private Integer getNextNumber() {
    return 1 + getDataSource().executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LogisticsOrderPackagesEntity e " +
        "where e.logisticsOrder.id = :id " +
        "order by e.number desc", Integer.class)
      .setParameter("id", this.logisticsorder_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(0), null);
  }

  @Override
  public void validateBeforeSave(LogisticsOrderPackagesEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
  	super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (this.logisticsorder_id == null) {
      throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
    }
    if (this.number == null) {
      this.number = getNextNumber();
    }
    if (this.str_code == null) {
      this.str_code = this.number.toString();
    }
    this.qty = 1;
    this.net_weight = coalesce(this.net_weight, this.gross_weight);
    this.gross_weight = coalesce(this.gross_weight, this.net_weight);
    this.paid_weight = coalesce(this.dim_length, BigDecimal.ZERO)
      .multiply(coalesce(this.dim_width, BigDecimal.ZERO))
      .multiply(coalesce(this.dim_height, BigDecimal.ZERO))
      .multiply(BigDecimal.valueOf(167))
      .divide(BigDecimal.valueOf(1_000_000_000))
      .max(coalesce(this.gross_weight, BigDecimal.ZERO))
      .multiply(BigDecimal.valueOf(this.qty)) //уже не надо т.к. qty=1 всегда
      .setScale(3, RoundingMode.HALF_UP);

    boolean oldMark = entity == null || entity.getMark();
    if (!this.mark.equals(oldMark)) {
      LogisticsOrderEntity lo = em.find(LogisticsOrderEntity.class, this.logisticsorder_id);
      if (lo != null && lo.getJcLogViews() != null) {
        List<Long> leverages = lo.getJcLogViews().stream()
          .filter(v
            -> v.getJobcomponent() != null && ServiceType.LEVERAGE_TYPE.STORING.equals(v.getLeverageType())
            && v.getJobComponentLogistic() != null && v.getJobComponentLogistic().getStoringDocument() != null
            && v.getStatus() != null && (this.mark ? v.getStatus().getIsStopped() : v.getStatus().getIsProcessing()))
          .map(v -> v.getJobcomponent().getId())
          .collect(Collectors.toList());
        if (!leverages.isEmpty()) {
          StatusTransitionService stService = Storm.getBean(StatusTransitionService.class);
          Long statusId = null;
          if (this.mark) {
            boolean hasNotMark = StormEntity.asStream(LogisticsOrderPackages.class, usr, "", new Search()
                .eqUnquoted("logisticsorder_id", this.logisticsorder_id)
                .eqUnquotedOrNull("mark", false)
                .ne("id", this.idStr())).findAny().isPresent();
            if (!hasNotMark) {
              statusId = stService.getProcessingStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
            }
          } else {
            statusId = stService.getStoppedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
          }
          if (statusId != null) {
            for (Long jcId : leverages) {
              JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, jcId);
              assert jobLeverage != null;
              jobLeverage.status_id = statusId;
              StormResult res = jobLeverage.save(usr, true, false, null);
              if (!res.wasSuccessful()) {
                throw new ApplicationException(res);
              }
            }
          }
        }
      }
    }
  }

  @Override
  public void afterSave(LogisticsOrderPackagesEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (this.isJustCreated) {
      LogisticsOrderEntity lo = this.logisticsorder_id != null ? em.find(LogisticsOrderEntity.class, this.logisticsorder_id) : null;
      Long supplierId = lo != null && lo.getSupplier() != null ? lo.getSupplier().getId() : null;
      Storm.getBean(ContractorPackageService.class).saveIfNotExists(supplierId, this.container_id, this.dim_length, this.dim_width, this.dim_height);
    }

    StormResult res;
    // Добавить/обновить тарные места в ДИ
    if (this.isJustCreated) {
      Long exclDocId = this.fromDocument_id != null ? this.fromDocument_id : EMPTY_ID;
      List<Long> docIds = em.createQuery("select e.document.id from LeverageDocumentLineEntity e " +
          "join e.jobComponentLogistic jcl " +
          "where jcl.jobcomponent.primarydemand.id = :id " +
          "  and e.document.id <> :exclDocId " +
          "  and e.document.status.isCompleted = false and e.document.status.isClosed = false", Long.class)
        .setParameter("id", this.logisticsorder_id)
        .setParameter("exclDocId", exclDocId)
        .getResultList();
      for (Long docId : docIds) {
        LeverageDocumentPackage docPck = copyEntity(this, new LeverageDocumentPackage(), mef -> true);
        docPck.document_id = docId;
        docPck.logisticsorderPackage_id = this.id;
        docPck.number = null;
        res = docPck.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    } else {
      List<LeverageDocumentPackage> docPackages = getLeverageDocumentPackages(usr);
      for (LeverageDocumentPackage docPck : docPackages) {
        docPck.str_code = this.str_code;
        docPck.container_id = this.container_id;
        docPck.dim_length = this.dim_length;
        docPck.dim_width = this.dim_width;
        docPck.dim_height = this.dim_height;
        docPck.net_weight = this.net_weight;
        docPck.gross_weight = this.gross_weight;
        docPck.paid_weight = this.paid_weight;
        docPck.containerIdentifier = this.containerIdentifier;
        docPck.mark = this.mark;
        docPck.qty = this.qty;
        res = docPck.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }
  }

  @Override
  public void beforeDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.beforeDelete(request, context, entityManager, appContext, usr);
    LogisticsOrderService logisticsOrderService = Storm.getBean(LogisticsOrderService.class);
    Storm.getInstance().getApplicationContext()
      .publishEvent(new TransactionAfterCommitEvent(() -> logisticsOrderService.renumberPackages(this.logisticsorder_id)));
    // Удалить связанные тарные места из ДИ
    List<LeverageDocumentPackage> docPackages = getLeverageDocumentPackages(usr);
    for (LeverageDocumentPackage docPck : docPackages) {
      StormResult res = docPck.delete(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  public List<LeverageDocumentPackage> getLeverageDocumentPackages(UserBase usr) {
    List<LeverageDocumentPackage> docPackages = StormEntity.asStream(LeverageDocumentPackage.class, usr, "",
        new Search().eqUnquoted("logisticsorderPackage_id", this.id))
      .filter(pck -> !pck.id.equals(this.fromDocPackage_id))
      .filter(pck -> {
        LeverageDocument doc = StormEntity.findByIDRO(LeverageDocument.class, pck.document_id);
        if (doc == null) {
          return false;
        }
        Status status = StormEntity.findByIDRO(Status.class, doc.status_id);
        return status == null || status.compareToMaxInternalFlag(Status.InternalFlags.IS_COMPLETED) < 0;
      })
      .collect(Collectors.toList());
    return docPackages;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    boolean disableEdit = contextWp != null && DISABLE_EDIT.equals(contextWp.getString(CONTEXT_MODE));
    if (!disableEdit && Search.isNotEmpty(colSearch)) {
      IScmoSecurity scmoSecurityService = Storm.getBean(IScmoSecurity.class);
      Long loId = colSearch.getSearchElementLongValue("logisticsorder_id");
      if (loId != null) {
        disableEdit = !scmoSecurityService.getDisabledByAuthConditions(LogisticsOrder.class, Arrays.asList(loId), SecurityACLs.EDIT, usr.id).isEmpty();
      }
    }
    if (disableEdit) {
      entityConfigMeta.setDisableCreate(true);
      entityConfigMeta.setDisableEdit(true);
      entityConfigMeta.setDisableSave(true);
      entityConfigMeta.setDisableDelete(true);
      entityConfigMeta.setDisableCopy(true);
    }
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(LogisticsOrder.class, this.logisticsorder_id);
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
