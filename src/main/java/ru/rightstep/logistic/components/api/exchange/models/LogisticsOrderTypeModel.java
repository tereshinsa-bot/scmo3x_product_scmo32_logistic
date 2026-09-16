package ru.rightstep.logistic.components.api.exchange.models;

import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = LogisticsOrderTypeEntity.class)
@ModelDescription(stormClass = LogisticsOrderType.class)
public class LogisticsOrderTypeModel extends AbstractExchangeModel {

  @XmlAttribute()
  @ModelFieldDescription(stormColumn = "str_code")
  private String code;

  @XmlAttribute()
  private String name;

  @XmlAttribute()
  private Integer priority; //Приоритет

  @XmlAttribute()
  @ModelFieldDescription(stormColumn = "approval_time")
  private BigDecimal approvalTime; //Время согласования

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

  public Integer getPriority() {
    return priority;
  }

  public void setPriority(Integer priority) {
    this.priority = priority;
  }

  public BigDecimal getApprovalTime() {
    return approvalTime;
  }

  public void setApprovalTime(BigDecimal approvalTime) {
    this.approvalTime = approvalTime;
  }

  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
