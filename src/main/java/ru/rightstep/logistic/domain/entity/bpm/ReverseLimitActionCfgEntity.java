package ru.rightstep.logistic.domain.entity.bpm;

import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "bpm_reverselimit_action")
public class ReverseLimitActionCfgEntity extends ActionAbstractEntity {
  private Integer reverseLimit;

  public Integer getReverseLimit() {
    return reverseLimit;
  }

  public void setReverseLimit(Integer reverseLimit) {
    this.reverseLimit = reverseLimit;
  }
}
