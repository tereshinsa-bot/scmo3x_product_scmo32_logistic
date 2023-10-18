package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Собственник имущества */
@Entity
@Table(name = "lgstcs_goods_owner",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_goods_owner_str_code_idx", columnNames = "str_code"),
    @UniqueConstraint(name = "bk_lgstcs_goods_owner_name_idx", columnNames = "name")
  }
)
public class GoodsOwnerEntity extends DictEntityBase {

  public static class Codes {
    /** Собственное имущество */
    public static final String OWN = "001";
    /** Иное */
    public static final String OTHER = "002";
  }

  public GoodsOwnerEntity() {
    super();
  }

  public GoodsOwnerEntity(String code, String name) {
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
