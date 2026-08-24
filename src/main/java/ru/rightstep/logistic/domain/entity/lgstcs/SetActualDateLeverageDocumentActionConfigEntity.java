package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.logistic.models.scmo_lgstcs.SetActualDateLeverageDocumentActionConfig.*;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

/** Конфигурация действия Установка ФД */
@Entity
@Table(name="lgstcs_set_actual_date_leverage_document_action_config")
public class SetActualDateLeverageDocumentActionConfigEntity extends ActionAbstractEntity {

	/** Атрибут фактической даты */
	@Enumerated(EnumType.STRING)
	@Column(name = "map_date_actual")
	private DATE_ACTUAL mapDateActual;

	/** Установить значение даты */
	@Enumerated(EnumType.STRING)
	@Column(name = "date_actual_value")
	@ColumnDefault("'CURRENT'")
	private DATE_ACTUAL_VALUE dateActualValue = DATE_ACTUAL_VALUE.CURRENT;

	/** Сбросить фактическую дату при откате */
	@Column(name = "reset_date_actual_on_revert", nullable = false)
	@ColumnDefault("true")
	private Boolean resetDateActualOnRevert = true;

	/** Учитывать дату ДИ приемки */
	@Column(name = "use_date_from_stdoc", nullable = false)
	@ColumnDefault("true")
	private Boolean useDateFromStDoc = true;





	/** Атрибут фактической даты */
	public DATE_ACTUAL getMapDateActual() {
		return mapDateActual;
	}
	/** Атрибут фактической даты */
	public void setMapDateActual(DATE_ACTUAL mapDateActual) {
		this.mapDateActual = mapDateActual;
	}

	/** Установить значение даты */
	public DATE_ACTUAL_VALUE getDateActualValue() {
		return dateActualValue;
	}
	/** Установить значение даты */
	public void setDateActualValue(DATE_ACTUAL_VALUE dateActualValue) {
		this.dateActualValue = dateActualValue;
	}

	/** Сбросить фактическую дату при откате */
	public Boolean getResetDateActualOnRevert() {
		return resetDateActualOnRevert;
	}
	/** Сбросить фактическую дату при откате */
	public void setResetDateActualOnRevert(Boolean resetDateActualOnRevert) {
		this.resetDateActualOnRevert = resetDateActualOnRevert;
	}

	/** Учитывать дату ДИ приемки */
	public Boolean getUseDateFromStDoc() {
		return useDateFromStDoc;
	}
	/** Учитывать дату ДИ приемки */
	public void setUseDateFromStDoc(Boolean useDateFromStDoc) {
		this.useDateFromStDoc = useDateFromStDoc;
	}

}
