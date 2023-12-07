package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.SectionBDDSEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.SectionBDDS;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= SectionBDDSEntity.class)
@ModelDescription(stormClass = SectionBDDS.class)
public class SectionBDDSModel extends AbstractExchangeModel {

	@XmlAttribute()
	private String code;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  private Boolean obsoleted;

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

	public Boolean getObsoleted() {
		return obsoleted;
	}

	public void setObsoleted(Boolean obsoleted) {
		this.obsoleted = obsoleted;
	}
}
