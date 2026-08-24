package ru.rightstep.logistic.domain.entity.lgstcs;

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

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name="lgstcs_check_order_route_action")
public class CheckLogisticsOrderRouteActionCfgEntity extends ActionAbstractEntity {

	/** Проверять атрибут Маршрут логистической заявки */
	@Column(name="check_routerevision", nullable = false)
	@ColumnDefault("true")
	private Boolean checkRouterevision = true;

	/** Проверять плечи логистической заявки */
	@Column(name="check_leverages", nullable = false)
	@ColumnDefault("true")
	private Boolean checkLeverages = true;


	public Boolean getCheckRouterevision() {
		return checkRouterevision;
	}

	public void setCheckRouterevision(Boolean checkRouterevision) {
		this.checkRouterevision = checkRouterevision;
	}

	public Boolean getCheckLeverages() {
		return checkLeverages;
	}

	public void setCheckLeverages(Boolean checkLeverages) {
		this.checkLeverages = checkLeverages;
	}

}
