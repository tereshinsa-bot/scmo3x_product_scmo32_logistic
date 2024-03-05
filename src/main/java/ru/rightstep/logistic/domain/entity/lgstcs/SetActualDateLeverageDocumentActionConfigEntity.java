package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Table;

import ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLeverageDocumentActionConfig;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

/** Конфигурация действия Установка ФД */
@Entity
@Table(name="lgstcs_set_actual_date_leverage_document_action_config")
public class SetActualDateLeverageDocumentActionConfigEntity extends ActionAbstractEntity {

	/** Атрибут фактической даты */
	@Enumerated(EnumType.STRING)
	@Column(name = "map_date_actual")
	private SetActualDateLeverageDocumentActionConfig.DATE_ACTUAL mapDateActual;





	/** Атрибут фактической даты */
	public SetActualDateLeverageDocumentActionConfig.DATE_ACTUAL getMapDateActual() {
		return mapDateActual;
	}
	/** Атрибут фактической даты */
	public void setMapDateActual(SetActualDateLeverageDocumentActionConfig.DATE_ACTUAL mapDateActual) {
		this.mapDateActual = mapDateActual;
	}

}
