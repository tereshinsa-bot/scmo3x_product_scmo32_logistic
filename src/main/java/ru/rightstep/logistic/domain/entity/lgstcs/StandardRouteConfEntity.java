package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.scmo.domain.entity.amm.AbstractMonitoringConfEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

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
