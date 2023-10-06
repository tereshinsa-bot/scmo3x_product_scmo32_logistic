package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;

import javax.persistence.*;
import java.util.Set;

/** ЦФО */
@Entity
@Table(name="lgstcs_cfo", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_cfo_name_idx", columnNames={"name"})
})
public class CFOEntity extends DictEntityBase {
  @Column(name="cfo_code")
  private Integer cfoCode;

  @ManyToOne(fetch=FetchType.LAZY)
  private CompanyCodesEntity companyCode;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  @OneToMany
  @JoinColumn(name = "mlm_node_id")
  private Set<MlmNodeEntity> mlmNodes;

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

  public Integer getCfoCode() {
    return cfoCode;
  }

  public void setCfoCode(Integer cfoCode) {
    this.cfoCode = cfoCode;
  }

  public CompanyCodesEntity getCompanyCode() {
    return companyCode;
  }

  public void setCompanyCode(CompanyCodesEntity companyCode) {
    this.companyCode = companyCode;
  }

  public Set<MlmNodeEntity> getMlmNodes() {
    return mlmNodes;
  }

  public void setMlmNodes(Set<MlmNodeEntity> mlmNodes) {
    this.mlmNodes = mlmNodes;
  }
}
