package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;

/** Виды логистической заявки */
@Entity
@Table(name="lgstcs_order_type")
public class LogisticsOrderTypeEntity extends DictEntityBase {

  public static class Codes {
    /** Плановая */
    public static final String PLANNED = "PLANNED";
    /** Аварийная */
    public static final String EMERGENCY = "EMERGENCY";
    /** Внеплановая */
    public static final String URGENT = "URGENT";
  }

  public LogisticsOrderTypeEntity() {
  }

  public LogisticsOrderTypeEntity(String code, String name) {
    super();
    setCode(code);
    setName(name);
    setSystem(true);
  }

  private Integer number;

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }
}
