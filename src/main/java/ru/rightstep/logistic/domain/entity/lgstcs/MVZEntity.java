package ru.rightstep.logistic.domain.entity.lgstcs;

import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Профессии */
@Entity
@Table(name="lgstcs_mvz", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_mvz_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_mvz_str_code_idx", columnNames={"str_code"})
})
public class MVZEntity extends DictEntityBase {
}
