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

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IParent;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;

import jakarta.persistence.*;

/** Строка документа исполнения */
@Entity
@Table(name = "lgstcs_leverage_documentline",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_leverage_documentline_document_jobcomplog_idx",
    columnNames = {"document_id", "jobcomponentlogistic_id"}
  )
)
public class LeverageDocumentLineEntity extends EntityBase implements IParent {

  /** Документ исполнения */
  @ManyToOne(fetch = FetchType.LAZY)
  private LeverageDocumentEntity document;

  /** Логистическое Плечо */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "jobcomponentlogistic_id")
  private JobComponentLogisticEntity jobComponentLogistic;

  @Column(name="number")
  private Integer number;

  @Override
  @Transient
  public EntityBase getParent() {
    return getDocument();
  }

  @Transient
  public LogisticsOrderEntity getLogisticsOrder() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getLogisticsOrder();
  }

  @Transient
  public JobStepEntity getFirstJobstep() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getFirstJobstep();
  }

  @Transient
  public JobComponentEntity getJobcomponent() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getJobcomponent();
  }

  @Transient
  public ItemLogisticEntity getItemLogistic() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getItemLogistic();
  }

  @Transient
  public JobComponentLogisticEntity getPrevJobComponentLogistic() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getPrevJobComponentLogistic();
  }

  @Transient
  public JobComponentLogisticEntity getNextJobComponentLogistic() {
    if (this.getJobComponentLogistic() == null) {
      return null;
    }
    return this.getJobComponentLogistic().getNextJobComponentLogistic();
  }


  public LeverageDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(LeverageDocumentEntity document) {
    this.document = document;
  }

  public JobComponentLogisticEntity getJobComponentLogistic() {
    return jobComponentLogistic;
  }

  public void setJobComponentLogistic(JobComponentLogisticEntity jobComponentLogistic) {
    this.jobComponentLogistic = jobComponentLogistic;
  }

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }
}
