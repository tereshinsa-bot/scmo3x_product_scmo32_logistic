package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name="lgstcs_check_receipt_documents_action")
public class CheckReceiptDocumentsActionCfgEntity extends ActionAbstractEntity {

  /** Тип документа */
  @ManyToOne(fetch = FetchType.LAZY)
  private ClassifierEntity classifier;


  public ClassifierEntity getClassifier() {
    return classifier;
  }

  public void setClassifier(ClassifierEntity classifier) {
    this.classifier = classifier;
  }
}
