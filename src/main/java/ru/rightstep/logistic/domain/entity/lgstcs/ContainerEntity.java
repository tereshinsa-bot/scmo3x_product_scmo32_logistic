package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import javax.persistence.*;

/** Тара */
@Entity
@Table(name="lgstcs_сontainer", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_сontainer_сontainer_place_type_idx", columnNames={"сontainer_place_type"})
})
public class ContainerEntity extends DictEntityBase {

  @Column(name="сontainer_place_type")
  private String сontainerPlaceType;

  @ManyToOne(fetch=FetchType.LAZY)
  private MaterialEntity material;

  @Column(name="is_reusable")
  @ColumnDefault("false")
  private Boolean isReusable = false;

  @Column(name="is_folding")
  @ColumnDefault("false")
  private Boolean isFolding = false;

  @Column(name="is_do_not_turn_over")
  @ColumnDefault("false")
  private Boolean isDoNotTurnOver = false;

  @Column(name="is_do_not_stack")
  @ColumnDefault("false")
  private Boolean IsDoNotStack = false;

  @ColumnDefault("false")
  private boolean obsoleted = false;

  public boolean getObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }

  public String getСontainerPlaceType() {
    return сontainerPlaceType;
  }

  public void setСontainerPlaceType(String сontainerPlaceType) {
    this.сontainerPlaceType = сontainerPlaceType;
  }

  public MaterialEntity getMaterial() {
    return material;
  }

  public void setMaterial(MaterialEntity material) {
    this.material = material;
  }

  public Boolean getIsReusable() {
    return isReusable;
  }

  public void setIsReusable(Boolean reusable) {
    isReusable = reusable;
  }

  public Boolean getIsFolding() {
    return isFolding;
  }

  public void setIsFolding(Boolean folding) {
    isFolding = folding;
  }

  public Boolean getIsDoNotTurnOver() {
    return isDoNotTurnOver;
  }

  public void setIsDoNotTurnOver(Boolean doNotTurnOver) {
    isDoNotTurnOver = doNotTurnOver;
  }

  public Boolean getIsDoNotStack() {
    return IsDoNotStack;
  }

  public void setIsDoNotStack(Boolean doNotStack) {
    IsDoNotStack = doNotStack;
  }
}
