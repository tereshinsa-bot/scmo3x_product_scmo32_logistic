package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.logistic.components.api.exchange.models.root.MaterialRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.MaterialEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Container;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;

/** Модель "Страхование" для использования в интеграционном модуле*/
@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= ContainerEntity.class)
@ModelDescription(stormClass = Container.class)
public class ContainerModel extends AbstractExchangeModel {

	@XmlAttribute()
	private String containerPlaceType;

	@KeyMapping(entity = MaterialEntity.class, internal = "material_id", refObject = MaterialRoot.NAME)
	@ModelFieldDescription(stormColumn = "material_id")
	private RefModel material;
	@JsonIgnore
	@XmlTransient
	private Long material_id;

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

	public RefModel getMaterial() {
		return material;
	}

	public void setMaterial(RefModel material) {
		this.material = material;
	}

	public Long getMaterial_id() {
		return material_id;
	}

	public void setMaterial_id(Long material_id) {
		this.material_id = material_id;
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
