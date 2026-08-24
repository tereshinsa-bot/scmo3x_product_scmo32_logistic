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
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.BundleEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceOfBundleEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderInvoiceService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentScheduleLogisticService;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.Service2ContractEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.*;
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

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;

@StormLang(ru = "Услуги Пакета", en = "Bundle services")
public class ServiceOfBundle extends StormEntityJPA<ServiceOfBundleEntity> implements IHaveTableFooter, ITreeView {

  public static final String ERR_CURRENCY = "The currency of the selected service %s does not correspond to the Currency of the Bundle services.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_CURRENCY, "Валюта выбранной услуги %s не соответствует Валюте услуг Пакета.");
  }

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormEntityRef(lazyLinkTo = Bundle.class)
  public Long bundle_id;

  @StormColumn(useOnTable = false, useOnEdit = false, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Строка спецификации", en = "Contract service")
  @StormEntityRef(lazyLinkTo = Service2Contract.class, backFilterJS = "bf().eqUnq('!rootContract_id', O.rootContract_id).endBf")
  @StormValidator(required = true, screenRequired = true)
  public Long service2Contract_id;

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Услуга", en = "Service")
  @StormEntityRef(lazyLinkTo = Service.class)
  @StormValidator(required = true, screenRequired = true)
  @StormJPA("service2Contract_service_id")
  public Long service_id;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "ЕИ", en = "UM")
  @StormEntityRef(lazyLinkTo = UnitMeasureAllowed.class)
  @StormJPA("service2Contract_unitmeasure_id")
  public Long unitmeasure_id;

  @StormColumn(orderNum = 30, useOnCreate = true, refreshFormOnChange = true)
  @StormLang(ru = "Количество", en = "Quantity")
  @StormValidator(required = true, screenRequired = true, valGT = 0)
  public BigDecimal qty;

  @StormColumn(orderNum = 40, useOnEdit = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  @StormJPA("service2Contract_contract_currency_id")
  public Long currency_id;

  @StormColumn(orderNum = 50, refreshFormOnChange = true)
  @StormLang(ru = "Тариф", en = "Cost")
  public BigDecimal cost;

  @StormColumn(orderNum = 60, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма без НДС", en = "Amount")
  public BigDecimal amount;

  @StormColumn(orderNum = 70, useOnEdit = false)
  @StormEntityRef(lazyLinkTo = Tax.class)
  @StormLang(ru = "НДС, %", en = "Tax")
  @StormJPA(value = "service2Contract_taxInh_id",
    fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"service2Contract_tax_id", "service2Contract_contract_tax_id"}))
  public Long tax_id;

  @StormColumn(orderNum = 80, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма с НДС", en = "Total amount")
  public BigDecimal total_amount;

  @StormColumn(orderNum = 90, useOnTable = false, showOnDetail = false, widgetType = StormColumn.widget.datepicker)
  @StormLang(ru = "ПД аванса", en = "Prepayment date due")
  @StormJPA("dateDuePrepayment")
  public LocalDateTime date_due_prepayment;

  @StormColumn(orderNum = 100, useOnTable = false, showOnDetail = false, widgetType = StormColumn.widget.datepicker)
  @StormLang(ru = "ПД постоплаты", en = "Postpayment date due")
  @StormJPA("dateDuePostpayment")
  public LocalDateTime date_due_postpayment;

  @StormColumn(orderNum = 110, useOnEdit = false)
  @StormLang(ru = "НДС включен", en = "VAT included")
  @StormJPA(value = "service2Contract_isVatIncludedInh",
    fieldExpression = @StormJPAFunction(expression = "coalesce({0}, {1})", fields = {"service2Contract_isVatIncluded", "service2Contract_contract_isVatIncluded"}))
  public Boolean is_vat_included;

  @StormColumn(orderNum = 110)
  @StormLang(ru = "Комментарий", en = "Comment")
  public String comment;

  @StormColumn(orderNum = 120, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Сумма в рублях с НДС", en = "Amount in basic currency with tax")
  public BigDecimal total_amount_basic_currency;

  @StormColumn(orderNum = 130)
  @StormLang(ru = "Ставка согласована", en = "Price confirmed")
  public Boolean priceconfirmed = false;

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("service2Contract_priceCorrectionAllowed")
  public Boolean priceCorrectionAllowed;

  @StormColumn(useOnTable = false, useOnEdit = false)
  public BigDecimal service2Contract_cost;

  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public Long rootContract_id;

//  /** Запустить обновление графика платежей */
//  private boolean updatePaymentSchedule = false;


  @Override
  public StormEntity initRecord(Long copyFromId, UserBase usr, Locale locale) {
    ServiceOfBundle model = (ServiceOfBundle) super.initRecord(copyFromId, usr, locale);
    Bundle bundle = StormEntity.findByIDRO(Bundle.class, model.bundle_id);
    if (bundle != null) {
      Contract contract = StormEntity.findByIDRO(Contract.class, bundle.contract_id);
      if (contract != null) {
        model.rootContract_id = contract.rootContract_id;
      }
    }
    return model;
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    cols = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return cols;
    }
    cols.forEach(col -> {
      if (col.field_name.equals("cost")) {
        col.use_on_edit = TRUE.equals(this.priceCorrectionAllowed) && this.service2Contract_cost == null;
      }
    });
    return cols;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);

    IDataSource ds = Storm.getBean(IDataSource.class);
    switch (fieldName) {
      case "qty":
      case "cost":
        this.priceconfirmed = false;
        break;
      case "service2Contract_id":
        if (this.service2Contract_id != null && this.bundle_id != null) {
          LogisticDefaults defaults = LogisticDefaults.obtainRO();
          Boolean isUmService = ds.executeInCommonTransaction((em, l) -> Optional
            .ofNullable(em.find(Service2ContractEntity.class, this.service2Contract_id))
            .map(Service2ContractEntity::getUnitmeasure).filter(Objects::nonNull)
            .filter(um -> defaults != null && um.getId().equals(defaults.unitmeasureService_id))
            .isPresent(), null);
          if (isUmService) {
            this.qty = ds.executeInCommonTransaction((em, l) -> calcQty(this.bundle_id, em), null);
          }
        }
        break;
    }
    return cols;
  }

  private static BigDecimal calcQty(Long bundleId, EntityManager em) {
    return em
      .createQuery("select coalesce(sum(e.paidWeight), 0) from LogisticsOrderPackagesEntity e " +
        "where exists(select 1 from LeverageDocumentLineEntity l " +
        "             join l.jobComponentLogistic.jobcomponent jc " +
        "             where jc.primarydemand.id = e.logisticsOrder.id " +
        "               and l.document.bundle.id = :bundleId)", BigDecimal.class)
      .setParameter("bundleId", bundleId)
      .getSingleResult();
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, Contexts contextWp) {
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
    IDataSource ds = Storm.getBean(IDataSource.class);
    if (!Search.isEmpty(colSearch)) {
      Long bundleId = colSearch.getSearchElementLongValue("!bundle_id");
      if (ScmoTools.isNotEmptyId(bundleId)) {
        Boolean singleDoc = ds.executeInCommonTransaction((em, l) -> Optional
          .ofNullable(em.find(BundleEntity.class, bundleId))
          .map(BundleEntity::getDocuments)
          .filter(docs -> docs.size() == 1)
          .isPresent(), null);
        if (singleDoc) {
          entityConfigMeta.setDisableEdit(true);
          entityConfigMeta.setDisableSave(true);
          entityConfigMeta.setDisableCreate(true);
          entityConfigMeta.setDisableDelete(true);
          entityConfigMeta.setDisableBulkUpdate(true);
        }
//        Bundle bundle = StormEntity.findByIDRO(Bundle.class, bundleId);
//        if (bundle != null && bundle.isClosed != null && bundle.isClosed) {
//          entityConfigMeta.setDisableDelete(true);
//        } else if (bundle != null && TRUE.equals(bundle.ownTransport)) {
//          entityConfigMeta.setDisableEdit(true);
//          entityConfigMeta.setDisableSave(true);
//          entityConfigMeta.setDisableCreate(true);
//          entityConfigMeta.setDisableBulkUpdate(true);
//        }
      }
    }
  }

  @Override
  public void entity2Model(ServiceOfBundleEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.is_vat_included = (this.is_vat_included != null && this.is_vat_included);
    if (this.qty != null && this.cost != null) {
      BigDecimal taxAmount = BigDecimal.ZERO;
      if (this.tax_id != null && this.currency_id != null) {
        TaxEntity tax = em.find(TaxEntity.class, this.tax_id);
        CurrencyEntity currency = em.find(CurrencyEntity.class, this.currency_id);
        if (tax != null && currency != null) {
          taxAmount = FinanceHelper.calcTax(this.cost, this.is_vat_included, tax.getTaxRate(), this.qty, currency.getPlacesStore());
        }
      }
      this.amount = this.is_vat_included ? this.qty.multiply(this.cost).subtract(taxAmount) : this.qty.multiply(this.cost);
      this.amount = this.amount.setScale(2, RoundingMode.HALF_UP);
      this.total_amount = this.amount.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
    }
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
    BigDecimal sumTotalAmount = BigDecimal.ZERO;
    BigDecimal sumTotalAmountBasicCurrency = BigDecimal.ZERO;
    Long lineCurrencyId = null;
    boolean calculateSumTotalAmount = true;
    res.put("service_id", "ИТОГО:");
    if (data != null) {
      // Придется заново вычитать все данные, т.к. они могли не уместиться в окно запроса (кадр=100).
      // Но и считать, что если в data.size() < 100, то это полный набор данных тоже нельзя.
      // Потому что это может быть оставшийся хвост при пролистывании списка.
      List<ServiceOfBundle> fullData = StormEntity.asList(ServiceOfBundle.class, usr, "", colSearch); //сортировка здесь не имеет значения
      for (ServiceOfBundle model : fullData) {
        // Если в строках услуг разная валюта, то итого суммы с НДС не считаем
        if (calculateSumTotalAmount) {
          if (lineCurrencyId == null || Objects.equals(lineCurrencyId,model.currency_id)) {
            lineCurrencyId = model.currency_id;
            if (model.total_amount != null) {
              sumTotalAmount = sumTotalAmount.add(model.total_amount);
            }
          } else {
            calculateSumTotalAmount = false;
            sumTotalAmount = null;
          }
        }
        if (model.total_amount_basic_currency != null) {
          sumTotalAmountBasicCurrency = sumTotalAmountBasicCurrency.add(model.total_amount_basic_currency);
        }
      }
    }
    res.put("total_amount", sumTotalAmount);
    res.put("total_amount_basic_currency", sumTotalAmountBasicCurrency);
    return res;
  }

  @Override
  public void validateBeforeSave(ServiceOfBundleEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    BundleService bundleService = Storm.getBean(BundleService.class);

    BundleEntity bundle = null;
    if (this.bundle_id != null) {
      bundle = em.find(BundleEntity.class, this.bundle_id);
    }
    if (bundle == null) {
      throw new ApplicationException(
        StormResult.dbError(StormResult.Action.SAVE, usr, false, this.presentAsSingleString()));
    }
    if (this.isJustCreated) {
      CurrencyEntity currency = null;
      if (this.service2Contract_id != null) {
        Service2ContractEntity s2c = em.find(Service2ContractEntity.class, this.service2Contract_id);
        if (s2c != null) {
          if (this.cost == null) {
            this.cost = s2c.getCost();
          }
          currency = s2c.getCurrency();
        }
      }
      CurrencyEntity bundleServicesCurrency = bundle.getServicesCurrency();
      if (currency != null && bundleServicesCurrency != null && !currency.equals(bundleServicesCurrency)) {
        throw new ApplicationException(
          StormResult.validationError(StormResult.Action.SAVE, usr, false, ERR_CURRENCY, null,
            this.presentAsSingleString(), currency.getStormSingleString()));
      }
    } else {
      if (TRUE.equals(this.priceconfirmed) && !TRUE.equals(entity.getPriceconfirmed())) {
        Storm.getInstance().getApplicationContext()
          .publishEvent(new TransactionAfterCommitEvent(() -> bundleService.completeBundle(this.bundle_id, usr)));
      }
      if (!TRUE.equals(this.priceconfirmed) && TRUE.equals(entity.getPriceconfirmed())) {
        Storm.getInstance().getApplicationContext()
          .publishEvent(new TransactionAfterCommitEvent(() -> bundleService.uncompleteBundle(this.bundle_id, usr)));
      }
    }

//		if (this.isJustCreated || NumbersHelper.ne(entity.getQty(), this.qty)) {
//			this.updatePaymentSchedule = true;
//			if (this.isJustCreated) {
//				PaymentScheduleLogisticService paymentScheduleLogicticService = getPaymentScheduleLogicticService();
//				this.date_due_prepayment = paymentScheduleLogicticService.getPrepaymentDate(this.document_id,this.service2Contract_id,usr);
//				this.date_due_postpayment = paymentScheduleLogicticService.getPostpaymentDate(this.document_id,this.service2Contract_id,usr);
//			}
//		}
//
//		if (!this.isJustCreated) {
//			// Проверка на возможность изменения при налчиии графиков платежей
//			PaymentScheduleLogisticService paymentScheduleLogisticService = Storm.getBean(PaymentScheduleLogisticService.class);
//			paymentScheduleLogisticService.canChangeOrDeleteLeverageDocumentService(this);
//		}

		super.validateBeforeSave(entity, locale, context, em, appContext, usr);
	}

  @Override
  public void afterSave(ServiceOfBundleEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);
    recalcTotalAmountBasicCurrency(this.bundle_id, usr);

//		if (this.updatePaymentSchedule) {
//			PaymentScheduleLogisticService paymentScheduleLogicticService = getPaymentScheduleLogicticService();
//			paymentScheduleLogicticService.updatePaymentScheduleByLeverageDocument(this.document_id,usr);
//		}
  }

  @Override
  public void afterDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterDelete(request, context, entityManager, appContext, usr);
    recalcTotalAmountBasicCurrency(this.bundle_id, usr);

//    PaymentScheduleLogisticService paymentScheduleLogisticService = getPaymentScheduleLogicticService();
//    try {
//      paymentScheduleLogisticService.updatePaymentScheduleByLeverageDocument(this.document_id,usr);
//    } catch (Exception ex) {
//      throw new ApplicationException(StormResult.validationError(usr, false /*isSilent*/, ex));
//    }
  }

  private void recalcTotalAmountBasicCurrency(Long bundleId, UserBase usr) {
    ServiceLeverageDocument sld = Storm.getBean(ServiceLeverageDocument.class);
    sld.allocateServicesAmountByPackage(bundleId, null, usr);
  }

	private static PaymentScheduleLogisticService getPaymentScheduleLogicticService() {
		return Storm.getBean(PaymentScheduleLogisticService.class);
	}

	@Override
	public void beforeDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {

//		// Проверка на возможность удаления при наличии графиков платежей
//		PaymentScheduleLogisticService paymentScheduleLogisticService = Storm.getBean(PaymentScheduleLogisticService.class);
//		paymentScheduleLogisticService.canChangeOrDeleteLeverageDocumentService(this);

		super.beforeDelete(request, context, entityManager, appContext, usr);
	}

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends ServiceOfBundleEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);
    if (entities == null || entities.isEmpty()) {
      return;
    }
    LogisticsOrderInvoiceService invoiceService = Storm.getBean(LogisticsOrderInvoiceService.class);
    SystemParams systemParams = SystemParams.obtainRO();
    for (StormEntity m : models) {
    	ServiceOfBundle model = (ServiceOfBundle) m;
      model.total_amount_basic_currency = invoiceService.getAmountBasicCurrency(model.total_amount, model.currency_id, model.created_at, systemParams.currency_id);
    }
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(Bundle.class, this.bundle_id);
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
