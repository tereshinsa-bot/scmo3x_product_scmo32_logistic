package ru.rightstep.logistic.domain.entity.lgstcs;

import javax.persistence.*;

import ru.rightstep.core.domain.entity.DictEntityBase;

/** Условия поставки */
@Entity
@Table(name = "lgstcs_incoterm", uniqueConstraints = {
  @UniqueConstraint(name = "bk_lgstcs_incoterm_name_idx", columnNames = "name"),
  @UniqueConstraint(name = "bk_lgstcs_incoterm_str_code_idx", columnNames = "str_code")
})
public class IncotermEntity extends DictEntityBase {

  public IncotermEntity() {
  }

  public IncotermEntity(String name, String descriptionEn, String description) {
    super();
    setName(name);
    setDescription(description);
    setDescriptionEn(descriptionEn);
    setStormSingleString(name);
    setSystem(true);
  }

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Column(name = "description_en", length = DESCRIPTION_LENGTH)
  private String descriptionEn;

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getDescriptionEn() {
    return descriptionEn;
  }

  public void setDescriptionEn(String descriptionEn) {
    this.descriptionEn = descriptionEn;
  }

}
