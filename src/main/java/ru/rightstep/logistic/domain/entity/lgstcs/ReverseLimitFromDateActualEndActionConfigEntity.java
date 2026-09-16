package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.*;

/** Конфигурация действия Ограничение отката дней от фактической даты завершения */
@Entity
@Table(name = "lgstcs_reverselimit_from_date_actual_end_action")
public class ReverseLimitFromDateActualEndActionConfigEntity extends ActionAbstractEntity {

  @Column(name = "reverse_limit")
  private Integer reverseLimit; //Ограничение отката, дней


  public Integer getReverseLimit() {
    return reverseLimit;
  }

  public void setReverseLimit(Integer reverseLimit) {
    this.reverseLimit = reverseLimit;
  }

}
