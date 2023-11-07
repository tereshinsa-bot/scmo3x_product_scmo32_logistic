package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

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

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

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
