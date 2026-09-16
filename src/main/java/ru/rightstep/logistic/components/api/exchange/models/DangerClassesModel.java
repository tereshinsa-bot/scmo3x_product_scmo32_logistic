package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = DangerClassesEntity.class)
@ModelDescription(stormClass = DangerClasses.class)
public class DangerClassesModel extends AbstractExchangeModel {

  @XmlAttribute()
  @ModelFieldDescription(stormColumn = "str_code")
  private String code;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  String description; //Описание

  @XmlAttribute()
  String hazardClass; //Класс опасности

  @XmlAttribute()
  String unNumber; //UN номер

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

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getHazardClass() {
    return hazardClass;
  }

  public void setHazardClass(String hazardClass) {
    this.hazardClass = hazardClass;
  }

  public String getUnNumber() {
    return unNumber;
  }

  public void setUnNumber(String unNumber) {
    this.unNumber = unNumber;
  }

  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
