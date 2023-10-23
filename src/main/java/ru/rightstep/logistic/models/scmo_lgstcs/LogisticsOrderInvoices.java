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

import org.apache.commons.lang.StringUtils;
import org.springframework.context.ApplicationContext;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoicesEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.models.scmo_mdm.Tax;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@StormLang(ru = "Товарные накладные/инвойсы", en = "Invoices")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class LogisticsOrderInvoices extends StormEntityJPA<LogisticsOrderInvoicesEntity> implements IHaveTableFooter, IWorkflowObjectLine {

  public static final String CURRENCY_LOOKUP_FIELDS = "str_code,name,code_en";

  @StormColumn(orderNum = 10, useOnCopy = true, useOnTable = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20, useOnEdit = false, useOnLookup = true)
  @StormLang(ru = "№", en = "#")
  public Integer number;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Тип документа", en = "Document type")
  @StormEntityRef(lazyLinkTo = DocumentType.class, backFilterJS = "bf().eqUnq('!invoice', true).endBf")
  @StormJPA("documentType_id")
  @StormValidator(screenRequired = true)
  public Long documenttype_id;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Номер документа", en = "Document number")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvHelp)
  @StormJPA("documentNumber")
  public String document_number;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Дата документа", en = "Document date")
  @StormJPA("dateDocument")
  public LocalDateTime date_document;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class, lookupShowColumns = CURRENCY_LOOKUP_FIELDS)
  @StormValidator(screenRequired = true)
  public Long currency_id;

  @StormColumn(orderNum = 70, useOnCreate = true)
  @StormLang(ru = "Сумма", en = "Amount")
  @StormValidator(valGE = 0, screenRequired = true)
  public BigDecimal amount;

  @StormColumn(orderNum = 80, useOnCreate = true)
  @StormEntityRef(lazyLinkTo = Tax.class)
  @StormLang(ru = "НДС, %", en = "Tax")
  public Long tax_id;

  @StormColumn(orderNum = 90, isPersisted = false)
  @StormLang(ru = "Сумма с НДС", en = "Total amount")
  public BigDecimal total_amount;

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
  public void overrideTableFooterColEach(UserBase usr, MetaEntityField mef, Search colSearch, Contexts contextWp) {
    StormWidgetParamsMeta params;
    if (StringUtils.isBlank(mef.wdg_pars)) {
      params = new StormWidgetParamsMeta();
    } else {
      params = JsonHelper.jsonNodeToObject(JsonHelper.parse(mef.wdg_pars), StormWidgetParamsMeta.class);
    }
    params.assignColorClassConfig(new StormWidgetParamsMeta.ColorClassConfig().addColorClass(ColorClass.font_red));

    mef.wdg_pars = params.toJson();
  }

  @Override
  public Map<String, Object> getTableFooterData(UserBase usr, String orderBy, Search colSearch, Contexts contextWp, List<? extends StormEntity> data) {
    Map<String, Object> res = new HashMap<>();
    BigDecimal sumAmount = BigDecimal.ZERO;
    BigDecimal sumTotalAmount = BigDecimal.ZERO;
    res.put("currency_id", "Фактурная стоимость");
    if (data != null) {
      for (StormEntity rec : data) {
        LogisticsOrderInvoices model = (LogisticsOrderInvoices) rec;
        if (model.amount != null) {
          sumAmount = sumAmount.add(model.amount);
        }
        if (model.total_amount != null) {
          sumTotalAmount = sumTotalAmount.add(model.total_amount);
        }
      }
    }
    res.put("amount", sumAmount);
    res.put("total_amount", sumTotalAmount);
    return res;
  }

  @Override
  public void entity2Model(LogisticsOrderInvoicesEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.total_amount = entity.getTotalAmount();
  }

  private Integer getNextNumber() {
    return 1 + Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LogisticsOrderInvoicesEntity e " +
        "where e.logisticsOrder.id = :id " +
        "order by e.number desc", Integer.class)
      .setParameter("id", this.logisticsorder_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(0), null);
  }

  @Override
  public StormResult validateBeforeSave(UserBase usr, boolean isSilent, Contexts contextWp) {
    if (this.logisticsorder_id == null) {
      return StormResult.dbError(StormResult.Action.SAVE, usr, isSilent, this.presentAsSingleString());
    }
    if (this.number == null) {
      this.number = getNextNumber();
    }
    return super.validateBeforeSave(usr, isSilent, contextWp);
  }

}
