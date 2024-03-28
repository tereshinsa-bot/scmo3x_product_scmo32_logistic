package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Транспорт собственный */
@Entity
@Table(name="lgstcs_own_transport", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_own_transport_description_idx", columnNames={"description"}),
        @UniqueConstraint(name="bk_lgstcs_own_transport_code_idx", columnNames={"str_code"}),
        @UniqueConstraint(name="bk_lgstcs_own_transport_vrc_idx", columnNames={"vrc"})
})
public class OwnTransportEntity extends DictEntityBase {

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Column(length = DESCRIPTION_LENGTH)
  private String vrc;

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
}
