package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

/** Транспорт */
@Entity
@Table(name="lgstcs_transport_fleet", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_transport_fleet_description_idx", columnNames={"description"}),
        @UniqueConstraint(name="bk_lgstcs_transport_fleet_code_idx", columnNames={"str_code"}),
        @UniqueConstraint(name="bk_lgstcs_transport_fleet_vrc_idx", columnNames={"vrc"})
})
public class TransportFleetEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Column(length = DESCRIPTION_LENGTH)
  private String vrc;

  /** Контрагент */
  @ManyToOne(fetch=FetchType.LAZY)
  private ContractorEntity contractor;





  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getVrc() {
    return vrc;
  }

  public void setVrc(String vrc) {
    this.vrc = vrc;
  }

  /** Контрагент */
  public ContractorEntity getContractor() {
    return contractor;
  }
  /** Контрагент */
  public void setContractor(ContractorEntity contractor) {
    this.contractor = contractor;
  }

  @Transient
  public String getFillVehicleNo() {
    return this.getStormSingleString();
  }
}
