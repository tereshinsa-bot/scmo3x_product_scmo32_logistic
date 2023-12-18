package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;

/** Виды логистической заявки */
@Entity
@Table(name="lgstcs_order_type")
public class LogisticsOrderTypeEntity extends DictEntityBase {

  public static class Codes {
    /** Аварийная */
    public static final String EMERGENCY = "EMERGENCY";
    /** Плановая */
    public static final String PLANNED = "PLANNED";
    /** Внеплановая */
    public static final String UNPLANNED = "UNPLANNED";
  }

  public LogisticsOrderTypeEntity() {
  }

  public LogisticsOrderTypeEntity(String code, String name) {
    super();
    setCode(code);
    setName(name);
    setSystem(true);
  }

}
