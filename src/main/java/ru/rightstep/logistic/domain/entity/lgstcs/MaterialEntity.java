package ru.rightstep.logistic.domain.entity.lgstcs;

import jakarta.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Материалы */
@Entity
@Table(name="lgstcs_materials", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_materials_name_idx", columnNames={"name"})
})
public class MaterialEntity extends DictEntityBase {

  private Integer codeMaterial;

  public Integer getCodeMaterial() {
    return codeMaterial;
  }

  public void setCodeMaterial(Integer codeMaterial) {
    this.codeMaterial = codeMaterial;
  }
}
