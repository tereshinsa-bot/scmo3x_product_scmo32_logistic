package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.MaterialEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Material;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = MaterialEntity.class)
@ModelDescription(stormClass = Material.class)
public class MaterialModel extends AbstractExchangeModel {

  @XmlAttribute()
  private Integer codeMaterial;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  private Boolean obsoleted;

  public Integer getCodeMaterial() {
    return codeMaterial;
  }

  public void setCodeMaterial(Integer codeMaterial) {
    this.codeMaterial = codeMaterial;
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
