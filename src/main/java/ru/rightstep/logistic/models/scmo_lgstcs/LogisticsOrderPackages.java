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
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ColorClass;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IHaveTableFooter;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@StormLang(ru = "Тарные места", en = "Packages")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class LogisticsOrderPackages extends StormEntityJPA<LogisticsOrderPackagesEntity> implements IHaveTableFooter, IWorkflowObjectLine {

  @StormColumn(orderNum = 10, useOnCopy = true, useOnTable = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20, useOnEdit = false, useOnLookup = true)
  @StormLang(ru = "№", en = "#")
  public Integer number;

//TODO
//  @StormColumn(orderNum = 30, useOnCreate = true)
//  @StormLang(ru = "Тип тарного места", en = "Package type")
//  @StormEntityRef(lazyLinkTo = PackageType.class)
//  @StormJPA("packageType_id")
//  public Long packagetype_id;

  //TODO удалить
  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Тип тарного места", en = "Package type")
  @StormJPA("packageTypeStr")
  public String packagetype_str;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Длина (cм)", en = "Length (sm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimLength")
  public BigDecimal dim_length;

  @StormColumn(orderNum = 50, useOnCreate = true)
  @StormLang(ru = "Ширина (cм)", en = "Width (sm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimWidth")
  public BigDecimal dim_width;

  @StormColumn(orderNum = 60, useOnCreate = true)
  @StormLang(ru = "Высота (cм)", en = "Height (sm)")
  @StormValidator(valGE = 0)
  @StormJPA("dimHeight")
  public BigDecimal dim_height;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "Вес НЕТТО (кг)", en = "Net weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("netWeight")
  public BigDecimal net_weight;

  @StormColumn(orderNum = 80)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("grossWeight")
  public BigDecimal gross_weight;

  @StormColumn(orderNum = 90, useOnCreate = true)
  @StormLang(ru = "Кол-во мест", en = "Number of units")
  @StormValidator(valGE = 0)
  public Integer qty = 1;

  @StormColumn(orderNum = 100, useOnCreate = true, useOnEdit = false)
  @StormLang(ru = "Общий вес НЕТТО (кг)", en = "Total net weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("totalNetWeight")
  public BigDecimal total_net_weight;

  @StormColumn(orderNum = 110, useOnCreate = true, useOnEdit = false)
  @StormLang(ru = "Общий вес БРУТТО (кг)", en = "Total gross weight (kg)")
  @StormValidator(valGE = 0)
  @StormJPA("totalGrossWeight")
  public BigDecimal total_gross_weight;

  @StormColumn(orderNum = 120, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Платный вес (кг)", en = "Paid weight (kg)")
  public BigDecimal paid_weight;

  public BigDecimal getPaid_weight() {
    if (this.gross_weight == null || this.qty == null) {
      return this.total_gross_weight;
    }
    if (this.total_gross_weight == null) {
      return this.gross_weight.multiply(BigDecimal.valueOf(this.qty));
    }
    return this.gross_weight.multiply(BigDecimal.valueOf(this.qty)).max(this.total_gross_weight);
  }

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
    Integer sumQty = 0;
    BigDecimal sumTotalNetWeight = BigDecimal.ZERO;
    BigDecimal sumTotalGrossWeight = BigDecimal.ZERO;
    BigDecimal sumPaidWeight = BigDecimal.ZERO;
    res.put("gross_weight", "Итого");
    if (data != null) {
      for (StormEntity rec : data) {
        LogisticsOrderPackages model = (LogisticsOrderPackages) rec;
        if (model.qty != null) {
          sumQty += model.qty;
        }
        if (model.total_net_weight != null) {
          sumTotalNetWeight = sumTotalNetWeight.add(model.total_net_weight);
        }
        if (model.total_gross_weight != null) {
          sumTotalGrossWeight = sumTotalGrossWeight.add(model.total_gross_weight);
        }
        if (model.getPaid_weight() != null) {
          sumPaidWeight = sumPaidWeight.add(model.getPaid_weight());
        }
      }
    }
    res.put("qty", sumQty);
    res.put("total_net_weight", sumTotalNetWeight);
    res.put("total_gross_weight", sumTotalGrossWeight);
    res.put("paid_weight", sumPaidWeight);
    return res;
  }

  private Integer getNextNumber() {
    return 1 + Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LogisticsOrderPackagesEntity e " +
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
