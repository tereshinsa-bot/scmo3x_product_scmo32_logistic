package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/** Страны */
@Entity
@Table(name="lgstcs_countries", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_countries_name_idx", columnNames={"name"}),
        @UniqueConstraint(name="bk_lgstcs_countries_codeСountry_idx", columnNames={"str_code"})
})
public class СountriesEntity extends DictEntityBase {

  private Integer codeСountry;
  private String fullName;
  public String enName;
  public String alpha2Code;
  public String alpha3Code;
  @ColumnDefault("true")
  private boolean obsoleted = true;  //Устаревшая

  public Integer getCodeСountry() {
    return codeСountry;
  }

  public void setCodeСountry(Integer codeСountry) {
    this.codeСountry = codeСountry;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getEnName() {
    return enName;
  }

  public void setEnName(String enName) {
    this.enName = enName;
  }

  public String getAlpha2Code() {
    return alpha2Code;
  }

  public void setAlpha2Code(String alpha2Code) {
    this.alpha2Code = alpha2Code;
  }

  public String getAlpha3Code() {
    return alpha3Code;
  }

  public void setAlpha3Code(String alpha3Code) {
    this.alpha3Code = alpha3Code;
  }

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }
}
