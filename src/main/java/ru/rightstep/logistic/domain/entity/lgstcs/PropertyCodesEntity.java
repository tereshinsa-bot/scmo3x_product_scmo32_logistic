package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Коды имущества */
@Entity
@Table(name="lgstcs_property_codes", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_property_codes_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_property_codes_str_code_idx", columnNames={"str_code"})
})
public class PropertyCodesEntity extends DictEntityBase {

}
