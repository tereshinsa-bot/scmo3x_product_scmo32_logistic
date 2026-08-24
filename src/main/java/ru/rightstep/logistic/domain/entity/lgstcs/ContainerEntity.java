package ru.rightstep.logistic.domain.entity.lgstcs;

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.DictEntityBase;

import jakarta.persistence.*;

/** Тара */
@Entity
@Table(name="lgstcs_container", uniqueConstraints={
        @UniqueConstraint(name="bk_lgstcs_container_container_place_type_idx", columnNames={"container_place_type"})
})
public class ContainerEntity extends DictEntityBase {

  @Column(name="container_place_type")
  private String containerPlaceType;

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
  private Boolean isDoNotStack = false;

  public String getContainerPlaceType() {
    return containerPlaceType;
  }

  public void setContainerPlaceType(String containerPlaceType) {
    this.containerPlaceType = containerPlaceType;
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

  public void setIsReusable(Boolean isReusable) {
    this.isReusable = isReusable;
  }

  public Boolean getIsFolding() {
    return isFolding;
  }

  public void setIsFolding(Boolean isFolding) {
    this.isFolding = isFolding;
  }

  public Boolean getIsDoNotTurnOver() {
    return isDoNotTurnOver;
  }

  public void setIsDoNotTurnOver(Boolean isDoNotTurnOver) {
    this.isDoNotTurnOver = isDoNotTurnOver;
  }

  public Boolean getIsDoNotStack() {
    return isDoNotStack;
  }

  public void setIsDoNotStack(Boolean isDoNotStack) {
    this.isDoNotStack = isDoNotStack;
  }
}
