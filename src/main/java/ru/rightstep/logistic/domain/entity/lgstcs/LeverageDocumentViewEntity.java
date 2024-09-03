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

import org.hibernate.annotations.Subselect;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Subselect("select * from leveragedocument_view")
public class LeverageDocumentViewEntity {

  @Id
  private Long id;

  @Column(name = "date_start")
  private LocalDateTime dateStart;  //ПД начала

  @Column(name = "date_calc_start")
  private LocalDateTime dateCalcStart;  //РД начала

  @Column(name = "date_due")
  private LocalDateTime dateDue; //ПД завершения

  @Column(name = "date_calc_end")
  private LocalDateTime dateCalcEnd;  //РД завершения


  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDateTime getDateStart() {
    return dateStart;
  }

  public void setDateStart(LocalDateTime dateStart) {
    this.dateStart = dateStart;
  }

  public LocalDateTime getDateCalcStart() {
    return dateCalcStart;
  }

  public void setDateCalcStart(LocalDateTime dateCalcStart) {
    this.dateCalcStart = dateCalcStart;
  }

  public LocalDateTime getDateDue() {
    return dateDue;
  }

  public void setDateDue(LocalDateTime dateDue) {
    this.dateDue = dateDue;
  }

  public LocalDateTime getDateCalcEnd() {
    return dateCalcEnd;
  }

  public void setDateCalcEnd(LocalDateTime dateCalcEnd) {
    this.dateCalcEnd = dateCalcEnd;
  }
}
