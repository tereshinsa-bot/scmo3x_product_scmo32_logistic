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
import ru.rightstep.core.domain.entity.adm.permissions.SecurityACLs;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.IScmoSecurity;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.ExchangeRatesEntity;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.Tax;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.FinanceHelper;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

@StormLang(ru = "Товарные накладные/инвойсы", en = "Invoices")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class LogisticsOrderInvoice extends StormEntityJPA<LogisticsOrderInvoiceEntity> implements IHaveTableFooter, IWorkflowObjectLine, ITreeView {

  public static final String CURRENCY_LOOKUP_FIELDS = "str_code,name,code_en";

  private final static String WARN_AMOUNT_VALUE = "There may be an erroneous value of the Amount!";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(WARN_AMOUNT_VALUE, "Возможно указана ошибочная стоимость груза!");
  }

  @StormColumn(orderNum = 10, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class, forceShortPack = true)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20, useOnEdit = false, useOnLookup = true)
  @StormLang(ru = "№", en = "#")
  public Integer number;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true, widgetType = StormColumn.widget.treeselect)
  @StormEntityRef(
      lazyLinkTo = Classifier.class,
      backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntity.Codes.DOC_TYPE + "').endBf"
  )
  @StormLang(ru = "Тип документа", en = "Document type")
  @StormValidator(screenRequired = true)
  public Long classifier_id;

  @StormColumn(orderNum = 40, useOnCreate = true, useInSingleString = true)
  @StormLang(ru = "Номер документа", en = "Document number")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp)
  @StormJPA("documentNumber")
  public String document_number;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Дата документа", en = "Document date")
  @StormJPA("dateDocument")
  public LocalDateTime date_document;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true, refreshFormOnChange = true)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class, lookupShowColumns = CURRENCY_LOOKUP_FIELDS)
  @StormValidator(screenRequired = true)
  public Long currency_id;

  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Сумма без НДС", en = "Amount")
  @StormValidator(valGE = 0, screenRequired = true, js = "function(x,o,oo){ return !isNumeric(o.amount) " +
    "|| o.amount <= 10000000000 ? true : \"@{incorrect value_@@_некорректное значение}@\"; }")
  public BigDecimal amount;

  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true)
  @StormEntityRef(lazyLinkTo = Tax.class)
  @StormLang(ru = "НДС, %", en = "Tax")
  public Long tax_id;

  @StormColumn(orderNum = 90, useOnCopy = true, isPersisted = false)
  @StormLang(ru = "Сумма с НДС", en = "Total amount")
  public BigDecimal total_amount;

  @StormColumn(orderNum = 100, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма в рублях без НДС", en = "Amount in basic currency without tax")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 110, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма в рублях с НДС", en = "Amount in basic currency with tax")
  public BigDecimal totalamount_basic_currency;


  @Override
	public Long getWorkflowStep_id(Search colSearch) {
		Long parentId = this.logisticsorder_id;
		if (parentId==null && colSearch!=null) {
			parentId = colSearch.getSearchElementLongValue("!logisticsorder_id");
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
    LogisticsOrderInvoice invoice = (LogisticsOrderInvoice) super.initRecord(copyFromId, usr, locale);
    invoice.currency_id = SystemParams.obtainRO().currency_id;
    if (copyFromId == null) {
      invoice.tax_id = null;
    }
    return invoice;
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
    BigDecimal sumAmount = BigDecimal.ZERO;
    BigDecimal sumTotalAmount = BigDecimal.ZERO;
    BigDecimal sumAmountBasicCurrency = BigDecimal.ZERO;
    BigDecimal sumTotalAmountBasicCurrency = BigDecimal.ZERO;
    res.put("currency_id", "Фактурная стоимость");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<LogisticsOrderInvoice> fullData = StormEntity.asList(LogisticsOrderInvoice.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (LogisticsOrderInvoice model : fullData) {
        if (model.amount != null) {
          sumAmount = sumAmount.add(model.amount);
        }
        if (model.total_amount != null) {
          sumTotalAmount = sumTotalAmount.add(model.total_amount);
        }
        if (model.amount_basic_currency != null) {
          sumAmountBasicCurrency = sumAmountBasicCurrency.add(model.amount_basic_currency);
        }
        if (model.totalamount_basic_currency != null) {
          sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(model.totalamount_basic_currency);
        }
      }
      long countCurrency = data.stream().map(rec -> ((LogisticsOrderInvoice) rec).currency_id).distinct().count();
      if (countCurrency != 1) {
        sumAmount = sumTotalAmount = null;
      }
    }
    res.put("amount", sumAmount);
    res.put("total_amount", sumTotalAmount);
    res.put("amount_basic_currency", sumAmountBasicCurrency);
    res.put("totalamount_basic_currency", sumTotalAmountBasicCurrency);
    return res;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return mefs;
    }
    SystemParams systemParams = SystemParams.obtainRO();
    if (ScmoTools.isEmptyId(systemParams.currency_id)) {
      return mefs;
    }
    if (this.currency_id != null && !this.currency_id.equals(systemParams.currency_id)) {
      cols.forEach(col -> {
        switch (col.field_name) {
          case "date_document":
            col.is_screen_required = true;
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    SystemParams systemParams = SystemParams.obtainRO();
    if (ScmoTools.isEmptyId(systemParams.currency_id)) {
      return cols;
    }
    if (this.currency_id != null && !this.currency_id.equals(systemParams.currency_id)) {
      cols.forEach(col -> {
        switch (col.field_name) {
          case "date_document":
            col.is_screen_required = true;
            break;
        }
      });
    }
    return cols;
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);

    if (Search.isNotEmpty(colSearch)) {
      IScmoSecurity scmoSecurityService = Storm.getBean(IScmoSecurity.class);
      Long loId = colSearch.getSearchElementLongValue("logisticsorder_id");
      if (loId != null) {
        boolean disableEdit = !scmoSecurityService.getDisabledByAuthConditions(LogisticsOrder.class, Arrays.asList(loId), SecurityACLs.EDIT, usr.id).isEmpty();
        if (disableEdit) {
          entityConfigMeta.setDisableCreate(true);
          entityConfigMeta.setDisableEdit(true);
          entityConfigMeta.setDisableSave(true);
          entityConfigMeta.setDisableDelete(true);
          entityConfigMeta.setDisableCopy(true);
        }
      }
    }
  }

  @Override
  public void entity2Model(LogisticsOrderInvoiceEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.total_amount = entity.getTotalAmount();
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends LogisticsOrderInvoiceEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }
    SystemParams systemParams = SystemParams.obtainRO();
    if (ScmoTools.isEmptyId(systemParams.currency_id)) {
      return;
    }
    for (StormEntity model : models) {
      LogisticsOrderInvoice invoice = (LogisticsOrderInvoice) model;
      invoice.amount_basic_currency = invoice.getAmountBasicCurrency(systemParams);
      invoice.totalamount_basic_currency = calcAmountBasicCurrency(systemParams, invoice.currency_id, invoice.total_amount, invoice.date_document);
    }
  }

  private BigDecimal getAmountBasicCurrency(SystemParams systemParams) {
    return calcAmountBasicCurrency(systemParams, this.currency_id, this.amount, this.date_document);
  }

  public static BigDecimal calcAmountBasicCurrency(SystemParams systemParams,
                                                    Long currencyId, BigDecimal amount, LocalDateTime dateDocument) {
    BigDecimal amountBasicCurrency = null;
    if (amount == null) {
      return amountBasicCurrency;
    }
    if (systemParams == null) {
      systemParams = SystemParams.obtainRO();
    }
    ExchangeRatesService exchRatesService = Storm.getBean(ExchangeRatesService.class);
    if (currencyId != null && currencyId.equals(systemParams.currency_id)) {
      amountBasicCurrency = amount;
    } else {
      ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(currencyId, dateDocument);
      if (exchangeRate != null) {
        BigDecimal ratio = exchangeRate.getRatio() != null ? BigDecimal.valueOf(exchangeRate.getRatio()) : BigDecimal.ONE;
        BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
        int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
          ? exchangeRate.getCurrencybase().getPlacesStore() : 2;
        amountBasicCurrency = exchangeRateValue != null
          ? amount.multiply(exchangeRateValue).divide(ratio, places, RoundingMode.HALF_UP) : null;
      }
    }
    return amountBasicCurrency.setScale(2, RoundingMode.HALF_UP);
  }

  private Integer getNextNumber() {
    return 1 + Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id = :id " +
        "order by e.number desc", Integer.class)
      .setParameter("id", this.logisticsorder_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(0), null);
  }

  @Override
	public void validateBeforeSave(LogisticsOrderInvoiceEntity entity, Locale locale, Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
		super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (this.logisticsorder_id == null) {
      throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
    }
    if (this.number == null) {
      this.number = getNextNumber();
    }
    boolean needCaclAmount = this.amount == null && this.total_amount != null;
    if (!needCaclAmount && !this.isJustCreated) {
      LogisticsOrderInvoice dbInvoice = StormEntity.findByIDInNewTransRO(LogisticsOrderInvoice.class, this.id);
      needCaclAmount = dbInvoice != null &&
        this.total_amount != null && dbInvoice.total_amount != null &&
        this.total_amount.compareTo(dbInvoice.total_amount) != 0;
    }
    if (needCaclAmount) {
      this.amount = caclAmount();
    }
    this.amount_basic_currency = getAmountBasicCurrency(null);
    if (usr != null && this.amount_basic_currency != null && this.amount_basic_currency.compareTo(BigDecimal.ZERO) > 0 &&
      this.amount_basic_currency.compareTo(NumbersHelper.ONE_HUNDRED) < 0) {
      usr.createMessage(UserMessageLevel.WARN, LangRU.get(WARN_AMOUNT_VALUE));
    }
  }

  private BigDecimal caclAmount() {
    Tax tax = StormEntity.findByIDRO(Tax.class, this.tax_id);
    if (tax != null) {
      Currency currency = StormEntity.findByIDRO(Currency.class, this.currency_id);
      int places = currency != null ? currency.places_store : 2;
      return FinanceHelper.getPriceWOTax(this.total_amount, true, tax.tax_rate, places);
    }
    return null;
  }

  @Override
  public void afterDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterDelete(request, context, entityManager, appContext, usr);
    updateOrderInsurance(usr, true);
  }

  @Override
	public void afterSave(LogisticsOrderInvoiceEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
		super.afterSave(entity, httpRequest, context, em, appContext, usr);
    updateOrderInsurance(usr, true);
	}

  public void updateOrderInsurance(UserBase usr, boolean isSilent) {
    LogisticsOrderService logisticsOrderService = Storm.getBean(LogisticsOrderService.class);
    try {
      logisticsOrderService.updateInsurance(this.logisticsorder_id, usr);
    } catch (Exception e) {
      throw new ApplicationException(StormResult.processError(StormResult.Action.EXEC, usr, isSilent, e.getLocalizedMessage()));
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
