package ru.rightstep.logistic.components.api.exchange.models;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;

import com.fasterxml.jackson.annotation.JsonProperty;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.interfaces.ICode;
import ru.rightstep.logistic.domain.entity.lgstcs.PropertyCodesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.PropertyCodes;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

/** Модель "Коды имущества" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity=PropertyCodesEntity.class)
@ModelDescription(stormClass = PropertyCodes.class)
public class PropertyCodesModel extends AbstractExchangeModel implements ICode {

	@XmlAttribute(name = "str_code")
	@JsonProperty(value = "str_code")
	@ModelFieldDescription(stormColumn = "str_code")
	private String code;

	@XmlAttribute()
	private String name;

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

	public Boolean getObsoleted() {
		return obsoleted;
	}
	public void setObsoleted(Boolean obsoleted) {
		this.obsoleted = obsoleted;
	}

}
