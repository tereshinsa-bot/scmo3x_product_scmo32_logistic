package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.GoodsOwner;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = GoodsOwnerEntity.class)
@ModelDescription(stormClass = GoodsOwner.class)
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
