package ru.rightstep.logistic.domain.entity.jm;

import org.hibernate.annotations.Subselect;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;

import javax.persistence.*;

// Атрибуты выделенные в отдельное представление
// для обхода ошибок типа "object references an unsaved transient instance - save the transient instance before flushing"
@Entity
@Subselect("select * from logistic_jobcomponent_doc_view")
public class JobComponentLogisticDocViewEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "doc_id")
  private LeverageDocumentEntity document; //актуальный (последний) документ исполнения

  @ManyToOne(fetch = FetchType.LAZY)
  private JobComponentEntity jobcomponent;


  public LeverageDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(LeverageDocumentEntity document) {
    this.document = document;
  }

  public JobComponentEntity getJobcomponent() {
    return jobcomponent;
  }

  public void setJobcomponent(JobComponentEntity jobcomponent) {
    this.jobcomponent = jobcomponent;

  }
}
