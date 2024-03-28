package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Вид транспорта */
@Entity
@Table(name = "lgstcs_transportation_type", uniqueConstraints = {
  @UniqueConstraint(name = "bk_lgstcs_transportation_type_name_idx", columnNames = {"name"}),
  @UniqueConstraint(name = "bk_lgstcs_transportation_type_str_code_idx", columnNames = {"str_code"})
})
public class TransportationTypeEntity extends DictEntityBase {

}
