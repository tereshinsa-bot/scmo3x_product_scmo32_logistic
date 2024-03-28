package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Типы потребности */
@Entity
@Table(name = "lgstcs_delivery_objective",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_delivery_objective_str_code_idx", columnNames = "str_code"),
    @UniqueConstraint(name = "bk_lgstcs_delivery_objective_name_idx", columnNames = "name")
  }
)
public class DeliveryObjectiveEntity extends DictEntityBase {


}
