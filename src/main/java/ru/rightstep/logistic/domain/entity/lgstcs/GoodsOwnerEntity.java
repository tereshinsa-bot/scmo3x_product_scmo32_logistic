package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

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

}
