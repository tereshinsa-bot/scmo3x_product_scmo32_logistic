package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.Status;

import javax.persistence.Entity;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/** Эталонные маршруты */
@Entity
@Table(name="lgstcs_standard_routes")
public class StandardRouteConfEntity extends AbstractMonitoringConfEntity {

  @ManyToOne
  @JoinColumn(name = "shipper_id")
  private ContractorEntity shipper;

  @ManyToOne
  @JoinColumn(name = "receiver_id")
  private ContractorEntity receiver;

  @ManyToOne
  @JoinColumn(name = "status_id")
  private StatusEntity status;

  public ContractorEntity getShipper() {
    return shipper;
  }

  public void setShipper(ContractorEntity shipper) {
    this.shipper = shipper;
  }

  public ContractorEntity getReceiver() {
    return receiver;
  }

  public void setReceiver(ContractorEntity receiver) {
    this.receiver = receiver;
  }

  public StatusEntity getStatus() {
    return status;
  }

  public void setStatus(StatusEntity status) {
    this.status = status;
  }
}
