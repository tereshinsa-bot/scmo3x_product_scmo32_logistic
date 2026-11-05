package ru.rightstep.logistic.domain.entity.lgstcs;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Тарные места поставщика */
@Entity
@Table(
  name = "lgstcs_contractor_package",
  uniqueConstraints = {
    @UniqueConstraint(
      name = "bk_lgstcs_contractor_package_unique_idx",
      columnNames = {"contractor_id", "container_id", "dim_height", "dim_width", "dim_length"}
    )
  }
)
public class ContractorPackageEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "contractor_id")
  private ContractorEntity contractor;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "container_id")
  private ContainerEntity container;

  @Column(name = "dim_height", length = 22, precision = 20, scale = 8)
  private BigDecimal dimHeight;

  @Column(name = "dim_width", length = 22, precision = 20, scale = 8)
  private BigDecimal dimWidth;

  @Column(name = "dim_length", length = 22, precision = 20, scale = 8)
  private BigDecimal dimLength;

  public ContractorEntity getContractor() {
    return contractor;
  }

  public void setContractor(ContractorEntity contractor) {
    this.contractor = contractor;
  }

  public ContainerEntity getContainer() {
    return container;
  }

  public void setContainer(ContainerEntity container) {
    this.container = container;
  }

  public BigDecimal getDimHeight() {
    return dimHeight;
  }

  public void setDimHeight(BigDecimal dimHeight) {
    this.dimHeight = dimHeight;
  }

  public BigDecimal getDimWidth() {
    return dimWidth;
  }

  public void setDimWidth(BigDecimal dimWidth) {
    this.dimWidth = dimWidth;
  }

  public BigDecimal getDimLength() {
    return dimLength;
  }

  public void setDimLength(BigDecimal dimLength) {
    this.dimLength = dimLength;
  }
}
