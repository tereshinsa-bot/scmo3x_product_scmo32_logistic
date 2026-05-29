package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;

/** Модель "Страхование" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= ContainerEntity.class)
@ModelDescription(stormClass = Container.class)
public class ContainerModel extends AbstractExchangeModel {

	@XmlAttribute()
	private String containerPlaceType;

	@XmlAttribute()
	private Boolean isDoNotStack;

	@XmlAttribute()
	private Boolean isDoNotTurnOver;

	@XmlAttribute()
	private Boolean isFolding;

	@XmlAttribute()
	private Boolean isReusable;

	@XmlAttribute()
	private Boolean obsoleted;

	public String getContainerPlaceType() {
		return containerPlaceType;
	}

	public void setContainerPlaceType(String containerPlaceType) {
		this.containerPlaceType = containerPlaceType;
	}

	public Boolean getIsDoNotStack() {
		return isDoNotStack;
	}

	public void setIsDoNotStack(Boolean isDoNotStack) {
		this.isDoNotStack = isDoNotStack;
	}

	public Boolean getIsDoNotTurnOver() {
		return isDoNotTurnOver;
	}

	public void setIsDoNotTurnOver(Boolean isDoNotTurnOver) {
		this.isDoNotTurnOver = isDoNotTurnOver;
	}

	public Boolean getIsFolding() {
		return isFolding;
	}

	public void setIsFolding(Boolean isFolding) {
		this.isFolding = isFolding;
	}

	public Boolean getIsReusable() {
		return isReusable;
	}

	public void setIsReusable(Boolean isReusable) {
		this.isReusable = isReusable;
	}

	public Boolean getObsoleted() {
		return obsoleted;
	}

	public void setObsoleted(Boolean obsoleted) {
		this.obsoleted = obsoleted;
	}
}
