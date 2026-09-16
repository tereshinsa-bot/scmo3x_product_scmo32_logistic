package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.interfaces.ICode;
import ru.rightstep.logistic.domain.entity.lgstcs.DeliveryObjectiveEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.DeliveryObjective;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;

/** Модель "Коды имущества" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= DeliveryObjectiveEntity.class)
@ModelDescription(stormClass = DeliveryObjective.class)
public class DeliveryObjectiveModel extends AbstractExchangeModel implements ICode {

	@XmlAttribute(name = "str_code")
	@JsonProperty(value = "str_code")
	@ModelFieldDescription(stormColumn = "str_code")
	private String code;

	@XmlAttribute()
	private String name;

	@XmlAttribute()
	private String description;

	@XmlAttribute()
	@ModelFieldDescription(stormColumn = "default_value")
	private Boolean defaultValue;

	@XmlAttribute()
	private Boolean obsoleted;

	@Override
	public String getCode() {
		return this.code;
	}
	@Override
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

	public Boolean getDefaultValue() {
		return defaultValue;
	}

	public void setDefaultValue(Boolean defaultValue) {
		this.defaultValue = defaultValue;
	}

	public Boolean getObsoleted() {
		return obsoleted;
	}
	public void setObsoleted(Boolean obsoleted) {
		this.obsoleted = obsoleted;
	}

}
