package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.SetActualDateLeverageDocumentActionConfigEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormFieldGroup;
import ru.rightstep.scmo.storm.annotation.StormFixedSelect;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

@StormLang(ru = "Конфигурация действия Установка ФД", en = "Set actual date logistic order action config")
public class SetActualDateLeverageDocumentActionConfig extends ActionAbstract<SetActualDateLeverageDocumentActionConfigEntity> {

	public enum DATE_ACTUAL {
		@StormLang(en="DateActualStart", ru="ФД начала")
		DATEACTUALSTART("dateActualStart","date_actual_start"),
		@StormLang(en="DateActualEnd", ru="ФД завершения")
		DATEACTUALEND("dateActualEnd","date_actual_end")
		;
		private DATE_ACTUAL() {
		}
		private DATE_ACTUAL(String fieldName, String jobFieldName) {
			this.setField_name(fieldName);
			this.setJob_field_name(jobFieldName);
		}
		/** Наименование атрибута в документе исполнения */
		private String field_name;
		/** Наименование атрибута в заходах */
		private String job_field_name;
		/** Наименование атрибута в документе исполнения */
		public String getField_name() {
			return field_name;
		}
		/** Наименование атрибута в документе исполнения */
		public void setField_name(String field_name) {
			this.field_name = field_name;
		}
		/** Наименование атрибута в заходах */
		public String getJob_field_name() {
			return job_field_name;
		}
		/** Наименование атрибута в заходах */
		public void setJob_field_name(String job_field_name) {
			this.job_field_name = job_field_name;
		}
	}

	public enum DATE_ACTUAL_VALUE {
		@StormLang(en = "Current date", ru = "Текущая дата")
		CURRENT,
		@StormLang(en = "Blank date", ru = "Пустая дата")
		BLANK
	}


	@StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Атрибут фактической даты", en = "Date actual attribute")
	@StormFieldGroup(fieldGroupName = Mode.MAPPING)
	@StormFixedSelect(enumClass = DATE_ACTUAL.class)
	@StormValidator(screenRequired = true)
	@StormJPA("mapDateActual")
	public String map_date_actual;

	@StormColumn(orderNum = 20)
	@StormLang(ru = "Установить значение даты", en = "Set date value")
	@StormFieldGroup(fieldGroupName = Mode.SETTINGS)
	@StormFixedSelect(enumClass = DATE_ACTUAL_VALUE.class)
	@StormValidator(screenRequired = true)
	@StormJPA("dateActualValue")
	public String date_actual_value = DATE_ACTUAL_VALUE.CURRENT.name();

	@StormColumn(orderNum = 30)
	@StormLang(ru = "Сбросить фактическую дату при откате", en = "Reset actual date on revert action")
	@StormFieldGroup(fieldGroupName = Mode.SETTINGS)
	@StormValidator(screenRequired = true)
	@StormJPA("resetDateActualOnRevert")
	public Boolean reset_date_actual_on_revert = true;

	@StormColumn(orderNum = 40)
	@StormLang(ru = "Учитывать дату ДИ приемки", en = "Use date from storing document")
	@StormFieldGroup(fieldGroupName = Mode.SETTINGS)
	@StormValidator(screenRequired = true)
	@StormJPA("useDateFromStDoc")
	public Boolean use_date_from_stdoc = true;

}
