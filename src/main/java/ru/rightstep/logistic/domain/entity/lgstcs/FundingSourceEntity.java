package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Источники финансирования */
@Entity
@Table(name = "lgstcs_funding_source",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_funding_source_str_code_idx", columnNames = "str_code"),
    @UniqueConstraint(name = "bk_lgstcs_funding_source_name_idx", columnNames = "name")
  }
)
public class FundingSourceEntity extends DictEntityBase {

  public static class Codes {
    /** Собственные средства */
    public static final String OWN_FUNDS = "001";
    /** Госконтракт */
    public static final String STATE_CONTRACT = "002";
    /** Имущественный взнос */
    public static final String ASSET_CONTRIBUTION = "003";
    /** За счет покупателя (контрагента) */
    public static final String BUYER_EXPENSE = "004";
    /** Иное */
    public static final String OTHER = "005";
  }

  public FundingSourceEntity() {
    super();
  }

  public FundingSourceEntity(String code, String name) {
    super();
    setCode(code);
    setName(name);
    setSystem(true);
  }

  @ColumnDefault("false")
  private Boolean obsoleted = false; //Устаревшая


  public Boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(Boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

}
