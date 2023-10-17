package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.СountriesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Сountries;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity= СountriesEntity.class)
@ModelDescription(stormClass = Сountries.class)
public class СountriesModel extends AbstractExchangeModel {

  @XmlAttribute()
  private Integer codeСountry;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  private String fullName;

  @XmlAttribute()
  private String enName;

  @XmlAttribute()
  private String alpha2Code;

  @XmlAttribute()
  private String alpha3Code;

  public Integer getCodeСountry() {
    return codeСountry;
  }

  public void setCodeСountry(Integer codeСountry) {
    this.codeСountry = codeСountry;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getEnName() {
    return enName;
  }

  public void setEnName(String enName) {
    this.enName = enName;
  }

  public String getAlpha2Code() {
    return alpha2Code;
  }

  public void setAlpha2Code(String alpha2Code) {
    this.alpha2Code = alpha2Code;
  }

  public String getAlpha3Code() {
    return alpha3Code;
  }

  public void setAlpha3Code(String alpha3Code) {
    this.alpha3Code = alpha3Code;
  }
}
