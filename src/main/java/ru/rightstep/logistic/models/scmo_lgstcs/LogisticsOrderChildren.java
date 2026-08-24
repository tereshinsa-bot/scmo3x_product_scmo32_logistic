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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_mdm.Currency;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@StormLang(ru = "Дополнительные заявки", en = "Additional orders")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "str_code")},
  disableBulkUpdate = true, disableCopy = true, disableCreate = true, disableDelete = true, disableEdit = true, disableSave = true)
public class LogisticsOrderChildren extends LogisticsOrder implements IWorkflowObjectLine{

  @StormColumn(orderNum = 610, isPersisted = false)
  @StormLang(ru = "Кол-во мест", en = "Number of units")
  public Integer qty_packages;

  @StormColumn(orderNum = 620, isPersisted = false)
  @StormLang(ru = "Вес БРУТТО (кг)", en = "Gross weight (kg)")
  @StormValidator(valGE = 0)
  public BigDecimal total_gross_weight;

  @StormColumn(orderNum = 630, isPersisted = false)
  @StormLang(ru = "Стоимость груза", en = "Total amount")
  public BigDecimal total_amount;

  @StormColumn(orderNum = 640, isPersisted = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  @StormValidator(screenRequired = true)
  public Long currency_id;


  @Override
	public Long getWorkflowStep_id(Search colSearch) {
		Long parentId = this.parent_primarydemand_id;
		if (parentId==null && colSearch!=null) {
			parentId = colSearch.getSearchElementLongValue("!parent_primarydemand_id");
		}
		LogisticsOrder parent = StormEntity.findByID(LogisticsOrder.class, parentId);
		return (parent==null) ? null : parent.getWorkflowStep_id();
	}

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!parent_primarydemand_id", id);
	}

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "date_receive":
      case "planner_contact_id":
      case "status_id":
      case "shipper_id":
      case "receiver_id":
      case "date_calc_end":
      case "date_ready_to_ship":
      case "qty_packages":
      case "total_gross_weight":
      case "total_amount":
      case "currency_id":
        break;
      case "primarydemand_id":
        mef.order_num = 10;
        mef.columnNameRU = "№ Заявки";
        mef.use_on_table = true;
        mef.show_on_table = true;
        mef.ref_entity = Optional.ofNullable(MetaEntity.getForEntityClass(LogisticsOrder.class)).map(i -> i.id).orElse(null);
        break;
      default:
        mef.use_on_table = false;
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends PrimaryDemandEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);

    List<Long> pdIds = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
    if (pdIds.isEmpty()) {
      return;
    }

    // Выбор Товарных накладных/инвойсов
    Map<Long, List<LogisticsOrderInvoiceEntity>> mapInvoices = em
      .createQuery("select e from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderInvoiceEntity.class)
      .setParameter("ids", pdIds)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    // Выбор тарных мест
    Map<Long, List<LogisticsOrderPackagesEntity>> mapPackages = em
      .createQuery("select e from LogisticsOrderPackagesEntity e " +
        "where e.logisticsOrder.id in (:ids)", LogisticsOrderPackagesEntity.class)
      .setParameter("ids", pdIds)
      .getResultStream()
      .collect(Collectors.groupingBy(i -> i.getLogisticsOrder().getId()));

    for (StormEntity model : models) {
      LogisticsOrderChildren logisticsOrder = (LogisticsOrderChildren) model;
      if (mapInvoices.containsKey(model.getId())) {
        CurrencyEntity currency = mapInvoices.get(model.getId()).get(0).getCurrency();
        if (currency != null) {
          logisticsOrder.currency_id = currency.getId();
        }
        logisticsOrder.total_amount = mapInvoices.get(model.getId()).parallelStream()
          .map(LogisticsOrderInvoiceEntity::getTotalAmount).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
      }
      if (mapPackages.containsKey(model.getId())) {
        logisticsOrder.total_gross_weight = mapPackages.get(model.getId()).parallelStream()
          .map(LogisticsOrderPackagesEntity::getTotalGrossWeight).filter(Objects::nonNull)
          .reduce(BigDecimal.ZERO, BigDecimal::add);
        logisticsOrder.qty_packages = mapPackages.get(model.getId()).parallelStream()
          .map(LogisticsOrderPackagesEntity::getQty).filter(Objects::nonNull)
          .reduce(0, Integer::sum);
      }
    }
  }

}
