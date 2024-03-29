package ru.rightstep.logistic.models.scmo_pdm;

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
import org.springframework.context.ApplicationContext;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.logistic.models.scmo_mdm.StatusAllowedRouteRevisionLog;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.storm.annotation.StormDefaultOrder;
import ru.rightstep.scmo.storm.annotation.StormEntityConfig;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;

/** Модель для расширения в модуле Логистика */
@StormLang(ru = "Эталонный маршрут", en = "Standard route")
@StormEntityConfig(openDetailOnCreate = true,
	defaultOrder = {@StormDefaultOrder(column = "route_id"), @StormDefaultOrder(column = "name")})
public class RouteRevisionLog extends RouteRevision {

	@Override
	public String presentAsSingleString() {
		return this.name;
	}

	@Override
	@JsonIgnore
	protected Class<? extends StatusAllowed> getStatusAllowedClass() {
		return StatusAllowedRouteRevisionLog.class;
	}

	@Override
	public void afterSave(RouteRevisionEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
		// Состав ревизии копировать не надо.
		// У эталонных маршрутов собственный механизм копирования, см.RouteRevisionLogistic::afterSave.
		super.afterSave(entity, httpRequest, context, em, appContext, usr);
	}
}
