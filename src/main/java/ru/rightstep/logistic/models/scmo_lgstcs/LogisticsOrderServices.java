package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.core.exceptions.ApplicationException;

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

import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderServicesEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.SERVICE_TYPE_BACK_FILTER_JS;

import java.util.Locale;

import javax.persistence.EntityManager;

import org.springframework.context.ApplicationContext;

@StormLang(ru = "Услуги", en = "Services")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "number")})
public class LogisticsOrderServices extends StormEntityJPA<LogisticsOrderServicesEntity> implements IWorkflowObjectLine{

  @StormColumn(orderNum = 10, useOnCopy = true, useOnTable = false)
  @StormLang(ru = "Логистическая заявка", en = "Logistics order")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  @StormJPA("logisticsOrder_id")
  public Long logisticsorder_id;

  @StormColumn(orderNum = 20, useOnEdit = false, useOnLookup = true)
  @StormLang(ru = "№", en = "#")
  public Integer number;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "Тип", en = "Resource group type")
  @StormEntityRef(lazyLinkTo = ServiceType.class, backFilterJS = SERVICE_TYPE_BACK_FILTER_JS)
  @StormJPA("serviceType_id")
  public Long servicetype_id;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Потребность", en = "Need")
  public Boolean need = true;



  private Integer getNextNumber() {
    return 1 + Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.number from LogisticsOrderServicesEntity e " +
        "where e.logisticsOrder.id = :id " +
        "order by e.number desc", Integer.class)
      .setParameter("id", this.logisticsorder_id)
      .setMaxResults(1).getResultStream().findFirst().orElse(0), null);
  }

  @Override
	public void validateBeforeSave(LogisticsOrderServicesEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    if (this.logisticsorder_id == null) {
      throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
    }
    if (this.number == null) {
      this.number = getNextNumber();
    }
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
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!logisticsorder_id", id);
	}

}
