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
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.TransportationLog;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.mdm.ExchangeRatesEntity;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.ScmoDataType;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.annotation.Nullable;
import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;


import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Transportation document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
public class TransportationDocumentLine extends TransportationLog implements IWorkflowObjectLine, ITreeView, IHaveTableFooter {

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
  @StormEntityRef(lazyLinkTo = DangerClasses.class, isMultiple = true, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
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

  @StormColumn(orderNum = 800, useOnEdit = false)
  @StormLang(ru = "Контакт грузоотправителя из заявки", en = "Shipper contact from order")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("logisticsorder_shipperContact_id")
  public Long orderShipperContact_id;

  @StormColumn(orderNum = 810, useOnEdit = false)
  @StormLang(ru = "E-mail грузоотправителя из заявки", en = "Shipper e-mail from order")
  @StormJPA("logisticsorder_shipperContact_email")
  public String orderShipperEmail;

  @StormColumn(orderNum = 820, useOnEdit = false)
  @StormLang(ru = "Телефон грузоотправителя из заявки", en = "Shipper phone from order")
  @StormJPA("logisticsorder_shipperContact_phone")
  public String orderShipperPhone;

  @StormColumn(orderNum = 830, useOnEdit = false)
  @StormLang(ru = "Контакт грузополучателя из заявки", en = "Receiver contact from order")
  @StormEntityRef(lazyLinkTo = ContractorContact.class)
  @StormJPA("logisticsorder_receiverContact_id")
  public Long orderReceiverContact_id;

  @StormColumn(orderNum = 840, useOnEdit = false)
  @StormLang(ru = "E-mail грузополучателя из заявки", en = "Receiver e-mail from order")
  @StormJPA("logisticsorder_receiverContact_email")
  public String orderReceiverEmail;

  @StormColumn(orderNum = 850, useOnEdit = false)
  @StormLang(ru = "Телефон грузополучателя из заявки", en = "Receiver phone from order")
  @StormJPA("logisticsorder_receiverContact_phone")
  public String orderReceiverPhone;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    mef.use_on_table = true;
    mef.show_on_table = true;
    mef.use_on_edit = false;
    switch (mef.field_name) {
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
      case "amount_basic_currency":
      case "note":
      case "orderShipperContact_id":
      case "orderShipperEmail":
      case "orderShipperPhone":
      case "orderReceiverContact_id":
      case "orderReceiverEmail":
      case "orderReceiverPhone":
      case "customerContact_id":
      case "customerContactEmail":
      case "customerContactPhone":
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
        break;
      case "shipmentName":
        mef.order_num = 10;
        break;
      case "logisticsorder_id":
        mef.order_num = 20;
        mef.use_on_table = true;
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
      colSearch.deleteSearchElement("isNew");
      colSearch.deleteSearchElement("serviceType_id");
    }
    return colSearch;
  }

  @Override
  public void validateBeforeSave(UserBase usr, StormWidgetParamsMeta.Contexts contextWp) {
    if (this.isJustCreated) {
      TransportationDocument document = StormEntity.findByID(TransportationDocument.class, this.document_id);
      JobLeverage jobLeverage = StormEntity.findByID(JobLeverage.class, this.transportationLog_id);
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
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    Search colSearchForDeletePackage = new Search()
        .eqUnquoted("document_id", this.document_id)
        .eqUnquoted("logisticsorder_id", this.logisticsorder_id)
        ;
    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    this.document_id = null;
    this.datePromisedEnd = null;
    StormResult res = super.save(usr, false, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    if (!this.getParentContext()) {
      List<LeverageDocumentPackage> listDocPck = LeverageDocumentPackage.asList(LeverageDocumentPackage.class, usr, null /*orderBy*/, colSearchForDeletePackage);
      if (!listDocPck.isEmpty()) {
        for (LeverageDocumentPackage docPck : listDocPck) {
          res = docPck.delete(usr, true /*isSilent*/, true /*disableSec*/, null /*contextWp*/);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
    }
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Collections.emptyList();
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
	protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
		super.afterFillModelList(em, entities, models, search);

		SystemParams systemParams = SystemParams.obtainRO();

		ExchangeRatesService exchRatesService = getExchangeRatesService();

		for (StormEntity model : models) {
			TransportationDocumentLine m = (TransportationDocumentLine) model;
			if (m.currency_id != null) {
				BigDecimal amountBasicCurrency = m.amount;
				if (!Objects.equals(m.currency_id, systemParams.currency_id)) {
					ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(m.currency_id, m.dateStart);
					if (exchangeRate != null) {
						BigDecimal ratio = exchangeRate.getRatio() == null ? BigDecimal.ONE : BigDecimal.valueOf(exchangeRate.getRatio());
						BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
						if (exchangeRateValue != null) {
							int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
									? exchangeRate.getCurrencybase().getPlacesStore()
									: 2;
							amountBasicCurrency = amountBasicCurrency.multiply(exchangeRateValue).divide(ratio, places, BigDecimal.ROUND_HALF_UP);
						}
					}
				}
				m.amount_basic_currency = amountBasicCurrency;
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
		if (mef.field_name.equals("dateDue")) {
			mef.wdg_name = StormColumn.widget.text.name();
			mef.data_type=ScmoDataType.STRING_80.name();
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
		if (data != null) {
			Boolean calculateTotalAmount = true;
			Long currencyId = EMPTY_ID;
			for (StormEntity rec : data) {
				TransportationDocumentLine model = (TransportationDocumentLine) rec;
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
			}
		}
		res.put("dateDue", "Итого");
		res.put("grossWeight", (totalGrossWeight.compareTo(BigDecimal.ZERO) == 0 ? null : totalGrossWeight));
		res.put("qtyPackages", (totalQtyPackages == 0 ? null : totalQtyPackages));
		res.put("amount", (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0 ? null : totalAmount));
		res.put("amount_basic_currency", (totalAmountBasicCurrency.compareTo(BigDecimal.ZERO) == 0 ? null : totalAmountBasicCurrency));
		return res;
	}
}
