package ru.rightstep.logistic.domain.entity.jm;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ShipmentDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.StoringDocumentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;

import jakarta.persistence.*;

// Атрибуты выделенные в отдельное представление
// для обхода ошибок типа "object references an unsaved transient instance - save the transient instance before flushing"
@Entity
@Immutable
@Subselect("select * from logistic_jobcomponent_doc_view")
public class JobComponentLogisticDocViewEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  private JobComponentEntity jobcomponent;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "first_document_id")
  private LeverageDocumentEntity firstDocument; //первый по дате создания документ исполнения

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "last_document_id")
  private LeverageDocumentEntity lastDocument; //последний по дате создания документ исполнения

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "storing_document_id")
  private StoringDocumentEntity storingDocument; //документ исполнения поступления на СВХ

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "shipment_document_id")
  private ShipmentDocumentEntity shipmentDocument; //документ исполнения отгрузки с СВХ


  public JobComponentEntity getJobcomponent() {
    return jobcomponent;
  }

  public void setJobcomponent(JobComponentEntity jobcomponent) {
    this.jobcomponent = jobcomponent;
  }

  public LeverageDocumentEntity getFirstDocument() {
    return firstDocument;
  }

  public void setFirstDocument(LeverageDocumentEntity firstDocument) {
    this.firstDocument = firstDocument;
  }
  public LeverageDocumentEntity getLastDocument() {
    return lastDocument;
  }

  public void setLastDocument(LeverageDocumentEntity lastDocument) {
    this.lastDocument = lastDocument;
  }

  public StoringDocumentEntity getStoringDocument() {
    return storingDocument;
  }

  public void setStoringDocument(StoringDocumentEntity storingDocument) {
    this.storingDocument = storingDocument;
  }

  public ShipmentDocumentEntity getShipmentDocument() {
    return shipmentDocument;
  }

  public void setShipmentDocument(ShipmentDocumentEntity shipmentDocument) {
    this.shipmentDocument = shipmentDocument;
  }

}
