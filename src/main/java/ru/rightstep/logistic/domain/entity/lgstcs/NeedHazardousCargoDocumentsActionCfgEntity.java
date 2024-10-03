package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.scmo.domain.entity.bpm.ActionAbstractEntity;

import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name="lgstcs_need_hazardous_cargo_documents_action")
public class NeedHazardousCargoDocumentsActionCfgEntity extends ActionAbstractEntity {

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
