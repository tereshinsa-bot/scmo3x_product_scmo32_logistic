package ru.rightstep.logistic.domain.entity.lgstcs;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.domain.entity.adm.UserEntityBase;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.*;
import java.util.Set;

@Entity
@Table(name = "lgstcs_jobleverage_completed_message_action")
public class JobLeverageCompletedMessageActionCfgEntity extends ActionAbstractEntity {

  @ManyToMany()
  @JoinTable(name = "lgstcs_jobleverage_completed_message_action2usr",
    joinColumns = @JoinColumn(name = "action_id"),
    inverseJoinColumns = @JoinColumn(name = "user_id")
  )
  private Set<UserEntityBase> sendTo;

  @ElementCollection
  @CollectionTable(
    name = "lgstcs_jobleverage_completed_message_action2bean",
    joinColumns = @JoinColumn(name = "action_id")
  )
  @Column(name = "bean")
  private Set<String> sendToBeans; //Программно определенные группы для рассылки


  public Set<UserEntityBase> getSendTo() {
    return sendTo;
  }

  public void setSendTo(Set<UserEntityBase> sendTo) {
    this.sendTo = sendTo;
  }

  public Set<String> getSendToBeans() {
    return sendToBeans;
  }

  public void setSendToBeans(Set<String> sendToBeans) {
    this.sendToBeans = sendToBeans;
  }

}
