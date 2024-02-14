package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

import ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLogisticOrderActionConfig;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

/** Конфигурация действия Установка ФД */
@Entity
@Table(name="lgstcs_set_actual_date_logistic_order_action_config")
public class SetActualDateLogisticOrderActionConfigEntity extends ActionAbstractEntity {

	/** Атрибут фактической даты */
	@Enumerated(EnumType.STRING)
	@Column(name = "map_date_actual")
	private SetActualDateLogisticOrderActionConfig.DATE_ACTUAL mapDateActual;





	/** Атрибут фактической даты */
	public SetActualDateLogisticOrderActionConfig.DATE_ACTUAL getMapDateActual() {
		return mapDateActual;
	}
	/** Атрибут фактической даты */
	public void setMapDateActual(SetActualDateLogisticOrderActionConfig.DATE_ACTUAL mapDateActual) {
		this.mapDateActual = mapDateActual;
	}

}
