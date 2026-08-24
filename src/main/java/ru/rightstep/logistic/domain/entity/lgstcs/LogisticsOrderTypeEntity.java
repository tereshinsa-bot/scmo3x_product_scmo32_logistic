package ru.rightstep.logistic.domain.entity.lgstcs;

import java.math.BigDecimal;

import jakarta.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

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
    super();
  }

  public LogisticsOrderTypeEntity(String code, String name, Integer priority) {
    super();
    setCode(code);
    setName(name);
    setPriority(priority);
    setSystem(true);
  }

  /** Приоритет */
  private Integer priority;

  @Column(name="approval_time", length=22, precision=20, scale=8)
  private BigDecimal approvalTime; // Время согласования


  /** Приоритет */
  public Integer getPriority() {
    return priority;
  }
  /** Приоритет */
  public void setPriority(Integer priority) {
    this.priority = priority;
  }

  public BigDecimal getApprovalTime() {
    return approvalTime;
  }

  public void setApprovalTime(BigDecimal approvalTime) {
    this.approvalTime = approvalTime;
  }

}
