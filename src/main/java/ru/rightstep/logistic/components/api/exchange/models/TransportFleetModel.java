package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportFleetEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportFleet;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.root.ContractorRoot;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;

/** Модель "Транспорт" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= TransportFleetEntity.class)
@ModelDescription(stormClass = TransportFleet.class)
public class TransportFleetModel extends AbstractExchangeModel {

	@XmlAttribute()
	@ModelFieldDescription(stormColumn = "str_code")
	private String code;

	@XmlAttribute()
	private String name; //Наименование

	@XmlAttribute()
	private String description; //Обозначение

	@XmlAttribute()
	private Boolean obsoleted; //Устаревшая

	@KeyMapping(entity = ContractorEntity.class, internal = "contractor_id", refObject = ContractorRoot.NAME)
	@ModelFieldDescription(stormColumn = "contractor_id")
	private RefModel contractor; //Контрагент
	@JsonIgnore
	@XmlTransient
	private Long contractor_id; //Контрагент

	@XmlAttribute()
	private String stateNumber; //Гос. номер

	@XmlAttribute()
	private String vrc; //СТС

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Boolean getObsoleted() {
		return obsoleted;
	}

	public void setObsoleted(Boolean obsoleted) {
		this.obsoleted = obsoleted;
	}

	public RefModel getContractor() {
		return contractor;
	}

	public void setContractor(RefModel contractor) {
		this.contractor = contractor;
	}

	public Long getContractor_id() {
		return contractor_id;
	}

	public void setContractor_id(Long contractor_id) {
		this.contractor_id = contractor_id;
	}

	public String getStateNumber() {
		return stateNumber;
	}

	public void setStateNumber(String stateNumber) {
		this.stateNumber = stateNumber;
	}

	public String getVrc() {
		return vrc;
	}

	public void setVrc(String vrc) {
		this.vrc = vrc;
	}
}
