package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.interfaces.ICode;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = ServiceTypeEntity.class)
@ModelDescription(stormClass = ServiceType.class)
public class ServiceTypeModel extends AbstractExchangeModel implements ICode {

  @XmlAttribute(name = "str_code")
  @JsonProperty(value = "str_code")
  @ModelFieldDescription(stormColumn = "str_code")
  private String code;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  private String description;

  @XmlAttribute()
  private String leverageType;

  @XmlAttribute()
  private Boolean obsoleted;

  @Override
  public String getCode() {
    return code;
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

  public String getLeverageType() {
    return leverageType;
  }

  public void setLeverageType(String leverageType) {
    this.leverageType = leverageType;
  }

  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
