package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Коды компаний */
@Entity
@Table(name="lgstcs_company_codes", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_company_codes_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_company_codes_companyCode_idx", columnNames={"companyCode"})
})
public class CompanyCodesEntity extends DictEntityBase {

  private Integer companyCode;

  public Integer getCompanyCode() {
    return companyCode;
  }

  public void setCompanyCode(Integer companyCode) {
    this.companyCode = companyCode;
  }
}
