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
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ShipmentDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ContractorPackageService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.columnsearch.operations.Eq;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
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

@StormLang(ru = "Тарные места документа исполнения", en = "Document packages")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "document_id"), @StormDefaultOrder(column = "number")})
public class LeverageDocumentPackage extends StormEntityJPA<LeverageDocumentPackageEntity> implements IOverrideMetaEntityRefs, IHaveTableFooter, IWorkflowObjectLine, ITreeView {

  public static final String CONTEXT_MODE = "mode";
  public static final String STORING = "storing";
  public static final String SHIPMENT = "shipment";

  @StormColumn(useOnTable = false, useOnEdit = false, useInSingleString = true)
  @StormLang(ru = "Документ исполнения", en = "Transportation document")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true, useOnEdit = false, useOnLookup = true)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, backFilterJS = "bf().in('id', O.logisticsOrders_ids).endBf")
  @StormValidator(screenRequired = true)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 15)
  @StormLang(ru = "Маркировка", en = "Label")
  public String label;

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

  @StormColumn(orderNum = 130)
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

  @StormColumn(orderNum = 145, useOnEdit = false)
  @StormLang(ru = "Отметка", en = "Mark")
  public Boolean mark = true;

  @StormColumn(orderNum = 150, useOnTable = false, showOnTable = false, showOnDetail = false, useOnCreate = true, useOnCopy = true, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 300, isPersisted = false, useOnEdit = false)
  @StormLang(ru = "Объем (м³)", en = "Volume (m³)")
  public BigDecimal volume = BigDecimal.ZERO;

  @StormColumn(orderNum = 400, useOnEdit = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackageAmount.class,
      backFilterJS = "bf().eqUnq('!documentPackage_id', O.id).endBf",
      tabLang = @StormLang(ru = "Стоимость услуг с НДС", en = "Services amount")
    )
  )
  public BigDecimal totalServicesAmountBasicCurrency;

  @StormColumn(orderNum = 580, useOnEdit = false)
  @StormLang(ru = "Стоимость услуг с НДС", en = "Cost with tax")
  @StormCrudLookup(
    links = @StormEntityRef(
      lazyLinkTo = LeverageDocumentPackageAmount.class,
      backFilterJS = "bf().eqUnq('!documentPackage_id', O.id).endBf",
      tabLang = @StormLang(ru = "Стоимость услуг с НДС", en = "Services amount")
    )
  )
  public BigDecimal totalServicesAmount;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public Long logisticsorderPackage_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public String logisticsOrders_ids;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("document_bundle_id")
  public Long bundle_id;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("document_status_isObsolete")
  public Boolean isObsolete; //TODO удалить после выполнения #18647

  public boolean postRecalc = false; // пересчет потом - для массовых действий

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isNotEmptyId(entId)) {

      String contextMode = null;
      if (contextWp != null) {
        contextMode = contextWp.getString(CONTEXT_MODE);
      }
      if (contextMode == null) {
        contextMode = STR_EMPTY;
      }
      boolean storing = STORING.equals(contextMode);
      boolean shipment = SHIPMENT.equals(contextMode);

      // Внесение изменений в ВГХ (ВесоГабаритные Характеристики) и состав тарных мест заявок разрешено на любом из незавершенных Документов Исполнения по плечам Транспортировки и Хранения
      boolean canChange = false;
      LeverageDocument doc = StormEntity.findByIDRO(LeverageDocument.class, this.document_id);
      if (doc != null) {
        Status status = StormEntity.findByIDRO(Status.class, doc.status_id);
        if (status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_COMPLETED) < 0) {
          canChange = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
            LeverageDocumentEntity docE = em.find(LeverageDocumentEntity.class, this.document_id);
            if (docE != null && docE.getLines() != null) {
              return docE.getLines().stream()
                .map(LeverageDocumentLineEntity::getJobComponentLogistic).filter(Objects::nonNull)
                .map(JobComponentLogisticEntity::getLeverageType)
                .anyMatch(leverageType
                  -> ServiceType.LEVERAGE_TYPE.TRANSPORT.equals(leverageType)
                  || ServiceType.LEVERAGE_TYPE.STORING.equals(leverageType));
            }
            return false;
          }, null);
        }
      }

      boolean finalCanChange = canChange;
      mefs.forEach(mef -> {
        switch (mef.field_name) {
          case "label":
            if (!storing && !shipment) {
              mef.use_on_table = false;
            }
            mef.use_on_edit = mef.use_on_edit && finalCanChange;
            break;
          case "dim_height":
          case "dim_length":
          case "dim_width":
          case "net_weight":
          case "gross_weight":
          case "container_id":
            mef.use_on_edit = mef.use_on_edit && finalCanChange;
            break;
          case "containerIdentifier":
            if (shipment) {
              mef.use_on_edit = false;
            }
            mef.use_on_edit = mef.use_on_edit && finalCanChange;
            break;
          case "mark":
            if (shipment) {
              mef.use_on_edit = true;
            }
            mef.use_on_edit = mef.use_on_edit && finalCanChange;
            break;
          default:
            if (storing || shipment) {
              mef.use_on_edit = false;
            }
            mef.use_on_edit = mef.use_on_edit && finalCanChange;
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id", Eq.class);
    }
    LeverageDocument parent = StormEntity.findByIDRO(LeverageDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!document_id", id);
	}

  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    LeverageDocumentPackage model = (LeverageDocumentPackage) super.initRecord(copyFromId, usr, locale);
    model.str_code = model.getNextNumber().toString();
    if (model.document_id != null) {
      model.logisticsOrders_ids = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> {
        LeverageDocumentEntity doc = em.find(LeverageDocumentEntity.class, model.document_id);
        return doc == null ? STR_EMPTY
          : doc.getLogisticsOrders().stream().map(EntityBase::getId).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));
      }, null);
    }
    if (model.logisticsorder_id != null) {
      LogisticsOrder lo = LogisticsOrder.findByIDRO(LogisticsOrder.class, model.logisticsorder_id);
      if (lo != null) {
        model.contractor_id = lo.supplier_id;
      }
    }
    return model;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    switch (fieldName) {
      case "logisticsorder_id":
        LogisticsOrder lo = this.logisticsorder_id != null ? StormEntity.findByIDRO(LogisticsOrder.class, this.logisticsorder_id) : null;
        this.contractor_id = lo != null ? lo.supplier_id : null;
        this.package_registry = null;
        break;
      case "package_registry":
        if (this.package_registry != null) {
          ContractorPackage cp = StormEntity.findByIDRO(ContractorPackage.class, this.package_registry);
          if (cp != null) {
            this.container_id = cp.container_id;
            this.dim_length = cp.dim_length;
            this.dim_width = cp.dim_width;
            this.dim_height = cp.dim_height;
          }
        }
        break;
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
    BigDecimal sumNetWeight = ZERO;
    BigDecimal sumGrossWeight = ZERO;
    BigDecimal sumTotalNetWeight = ZERO;
    BigDecimal sumTotalGrossWeight = ZERO;
    BigDecimal sumPaidWeight = ZERO;
    BigDecimal sumVolume = ZERO;
    BigDecimal sumTotalAmountBasicCurrency = ZERO;
    BigDecimal sumTotalServicesAmount = ZERO;
    res.put("gross_weight", "Итого");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<LeverageDocumentPackage> fullData = StormEntity.asList(LeverageDocumentPackage.class, usr, "", colSearch); //сортировка здесь не имеет значения
      count = fullData.size();
      for (LeverageDocumentPackage model : fullData) {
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
    res.put("totalServicesAmountBasicCurrency", (sumTotalAmountBasicCurrency.compareTo(ZERO) == 0 ? null : sumTotalAmountBasicCurrency));
    res.put("totalServicesAmount", (sumTotalServicesAmount.compareTo(ZERO) == 0 ? null : sumTotalServicesAmount));
    return res;
  }

  private Integer getNextNumber() {
    return 1 + Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LeverageDocumentPackageEntity e " +
        "where e.document.id = :id " +
        "order by e.number desc", Integer.class)
      .setParameter("id", this.document_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(0), null);
  }

  @Override
  public StormResult validateAllBeforeSave(List<? extends StormEntity> models, UserBase usr, boolean isSilent, Contexts contextWp) {
    if (models.size() > 1) {
      Map<Long, Long> docMap = new HashMap<>(); //мап последних по порядку записей в разрезе ДИ
      // Для каждого ДИ определяем последнюю запись,
      // чтобы пересчет стоимости услуг выполнить только по ней (нет смысла пересчитывать по каждой записи)
      for (StormEntity model : models) {
        LeverageDocumentPackage m = (LeverageDocumentPackage) model;
        if (m.document_id != null) {
          docMap.put(m.document_id, m.id);
        }
      }
      for (StormEntity model : models) {
        LeverageDocumentPackage m = (LeverageDocumentPackage) model;
        if (m.document_id == null || !m.id.equals(docMap.get(m.document_id))) {
          m.postRecalc = true; //не выполнять пересчет после сохранения
        }
      }
    }
    return super.validateAllBeforeSave(models, usr, isSilent, contextWp);
  }

  @Override
  public void validateBeforeSave(LeverageDocumentPackageEntity entity, Locale locale, Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
  	super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    StormResult res;
    if (this.document_id == null || this.logisticsorder_id == null) {
      throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
    }
    if (this.number == null) {
      this.number = getNextNumber();
    }
    if (this.str_code == null) {
      this.str_code = this.number.toString();
    }
    this.qty = 1;
    this.net_weight = ScmoTools.coalesce(this.net_weight, this.gross_weight);
    this.gross_weight = ScmoTools.coalesce(this.gross_weight, this.net_weight);
    this.paid_weight = ScmoTools.coalesce(this.dim_length, ZERO)
      .multiply(ScmoTools.coalesce(this.dim_width, ZERO))
      .multiply(ScmoTools.coalesce(this.dim_height, ZERO))
      .multiply(BigDecimal.valueOf(167))
      .divide(BigDecimal.valueOf(1_000_000_000))
      .max(ScmoTools.coalesce(this.gross_weight, ZERO))
      .multiply(BigDecimal.valueOf(this.qty)) //уже не надо т.к. qty=1 всегда
      .setScale(3, RoundingMode.HALF_UP);

    // Добавить/обновить тарное место в заявке
    if (this.isFromCRUD) {
      LogisticsOrderPackages loPck;
      if (this.isJustCreated) {
        loPck = copyEntity(this, new LogisticsOrderPackages(), mef -> true);
        loPck.number = null;
        loPck.fromDocument_id = this.document_id;
      } else {
        loPck = StormEntity.findByID(LogisticsOrderPackages.class, this.logisticsorderPackage_id);
        loPck.str_code = this.str_code;
        loPck.container_id = this.container_id;
        loPck.dim_length = this.dim_length;
        loPck.dim_width = this.dim_width;
        loPck.dim_height = this.dim_height;
        loPck.net_weight = this.net_weight;
        loPck.gross_weight = this.gross_weight;
        loPck.paid_weight = this.paid_weight;
        loPck.mark = this.mark;
        loPck.qty = this.qty;
        loPck.fromDocPackage_id = this.id;
      }
      res = loPck.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
      	throw new ApplicationException(res);
      }
      this.logisticsorderPackage_id = loPck.id;
    }

  }

  @Override
  public void afterSave(LeverageDocumentPackageEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (this.logisticsorder_id != null && this.isJustCreated) {
      LogisticsOrderEntity lo = em.find(LogisticsOrderEntity.class, this.logisticsorder_id);
      Long supplierId = lo != null && lo.getSupplier() != null ? lo.getSupplier().getId() : null;
      Storm.getBean(ContractorPackageService.class).saveIfNotExists(supplierId, this.container_id, this.dim_length, this.dim_width, this.dim_height);
    }
  }

  @Override
  public void afterDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterDelete(request, context, entityManager, appContext, usr);

    StormResult res = StormResult.emptySuccess();
    if (!this.getParentContext()) {
      LogisticsOrderPackages loPck;
      if (this.isFromCRUD) {
        // Удалить тарное место из заявки
        loPck = StormEntity.findByID(LogisticsOrderPackages.class, this.logisticsorderPackage_id);
        if (loPck != null) {
          loPck.fromDocPackage_id = this.id;
          res = loPck.delete(usr, true, false, null);
        }
      } else if (!this.mark) {
        boolean isShDoc = false;
        if (this.document_id != null) {
          isShDoc = Optional.ofNullable(entityManager.find(ShipmentDocumentEntity.class, this.document_id)).isPresent();
        }
        // В тарных местах заявки и других ДИ вернуть Отметку к значению по умолчанию.
        // Если это ДИ отгрузки, Отметку оставляем. Отметка будет сброшена в родительском ДИ после удаления плеча.
        if (!isShDoc) {
          loPck = StormEntity.findByID(LogisticsOrderPackages.class, this.logisticsorderPackage_id);
          if (loPck != null) {
            loPck.mark = true;
            res = loPck.save(usr, false, false, null);
          }
        }
      }
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }
    //TODO service.renumberPackages
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

/* Ограничения переехали в overrideCols
    // Внесение изменений в ВГХ (ВесоГабаритные Характеристики) и состав тарных мест заявок разрешено на любом из незавершенных Документов Исполнения по плечам Транспортировки и Хранения
    boolean canChange = false;
    if (Search.isNotEmpty(colSearch)) {
      Long docId = colSearch.getSearchElementLongValue("!document_id");
      LeverageDocument doc = StormEntity.findByIDRO(LeverageDocument.class, docId);
      if (doc != null) {
        Status status = StormEntity.findByIDRO(Status.class, doc.status_id);
        if (status != null && status.compareToMaxInternalFlag(Status.InternalFlags.IS_COMPLETED) < 0) {
          canChange = Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
            .createQuery("select e.id from LeverageDocumentLineEntity e " +
              "join e.jobComponentLogistic.jcLogView v " +
              "where e.document.id = :docId and v.itemLogistic.serviceType.leverageType in (:leverageTypes)", Long.class)
            .setParameter("docId", docId)
            .setParameter("leverageTypes", Arrays.asList(ServiceType.LEVERAGE_TYPE.TRANSPORT, ServiceType.LEVERAGE_TYPE.STORING))
            .setMaxResults(1).getResultStream().findAny().isPresent(), null);
        }
      }
    }
    if (!canChange) {
      entityConfigMeta.setReadOnly();
    }
*/
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LeverageDocumentPackageEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (models == null || models.isEmpty()) {
      return;
    }

    Map<Long, Long> contractorByPackId = entities.stream()
      .filter(e -> e.getLogisticsOrder() != null && e.getLogisticsOrder().getSupplier() != null)
      .collect(Collectors.toMap(EntityBase::getId, e -> e.getLogisticsOrder().getSupplier().getId()));

    for (StormEntity model : models) {
      LeverageDocumentPackage m = (LeverageDocumentPackage) model;
      m.contractor_id = contractorByPackId.get(model.id);
      BigDecimal lengthMetre = m.dim_length != null ? m.dim_length : BigDecimal.ZERO;
      BigDecimal widthMetre = m.dim_width != null ? m.dim_width : BigDecimal.ZERO;
      BigDecimal heightMetre = m.dim_height != null ? m.dim_height : BigDecimal.ZERO;
      BigDecimal volume = lengthMetre.multiply(widthMetre).multiply(heightMetre).divide(new BigDecimal(1000000000), RoundingMode.HALF_UP);
      m.volume = volume.setScale(3, RoundingMode.HALF_UP);
    }
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
      documentService.findAndAddMetaEntityRef(this.document_id, null, refs);
      return true;
    }
    return false;
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(LeverageDocument.class, this.document_id);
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

  @JsonIgnore
  private boolean parentContext = false;

  @Override
  @JsonIgnore
  public void setParentContext(boolean parentContext) {
    this.parentContext = parentContext;
  }

}
