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

import org.hibernate.annotations.ColumnDefault;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.interfaces.IParent;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Тарное место */
@Entity
@Table(
  name = "lgstcs_logisticsorder_packages",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_logisticsorder_packages_logisticsorder_id_number_idx", columnNames = {"logisticsorder_id", "number"}),
    @UniqueConstraint(name = "bk_lgstcs_logisticsorder_packages_logisticsorder_id_code_idx", columnNames = {"logisticsorder_id", "str_code"})
  }
)
public class LogisticsOrderPackagesEntity extends EntityBase implements IParent{

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_id")
  private LogisticsOrderEntity logisticsOrder; //Заявка

  private Integer number; //Номер

  @Column(name = "str_code")
  private String code; // Номер

  @ManyToOne(fetch = FetchType.LAZY)
  private ContainerEntity container; //Тип тарного места

  @Column(name="dim_length", length=22, precision=20, scale=8)
  private BigDecimal dimLength; //Длина (мм)

  @Column(name="dim_width", length=22, precision=20, scale=8)
  private BigDecimal dimWidth; //Ширина (мм)

  @Column(name="dim_height", length=22, precision=20, scale=8)
  private BigDecimal dimHeight; //Высота (мм)

  @Column(name="net_weight", length=22, precision=20, scale=8)
  private BigDecimal netWeight; //Вес НЕТТО (кг) одной единицы тарного места

  @Column(name="gross_weight", length=22, precision=20, scale=8)
  private BigDecimal grossWeight; //Вес БРУТТО (кг) одной единицы тарного места

  @Column(name="qty")
  private Integer qty = 1; //Кол-во мест

  @Column(name="paid_weight", length=22, precision=20, scale=8)
  private BigDecimal paidWeight; //Платный вес (кг)

  /** Идентификатор тарного места */
  @Column(name = "container_identifier")
  private String containerIdentifier;

  @Column(nullable = false)
  @ColumnDefault("true")
  private Boolean mark = true; //Отметка


  @Transient
  public BigDecimal getTotalNetWeight() {
    if (this.getNetWeight() == null || this.getQty() == null) {
      return null;
    }
    return this.getNetWeight().multiply(BigDecimal.valueOf(this.getQty()));
  }

  @Transient
  public BigDecimal getTotalGrossWeight() {
    if (this.getGrossWeight() == null || this.getQty() == null) {
      return null;
    }
    return this.getGrossWeight().multiply(BigDecimal.valueOf(this.getQty()));
  }

	@Override
	public EntityBase getParent() {
		return logisticsOrder;
	}

  public LogisticsOrderEntity getLogisticsOrder() {
    return logisticsOrder;
  }

  public void setLogisticsOrder(LogisticsOrderEntity logisticsOrder) {
    this.logisticsOrder = logisticsOrder;
  }

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public ContainerEntity getContainer() {
    return container;
  }

  public void setContainer(ContainerEntity container) {
    this.container = container;
  }

  public BigDecimal getDimLength() {
    return dimLength;
  }

  public void setDimLength(BigDecimal dimLength) {
    this.dimLength = dimLength;
  }

  public BigDecimal getDimWidth() {
    return dimWidth;
  }

  public void setDimWidth(BigDecimal dimWidth) {
    this.dimWidth = dimWidth;
  }

  public BigDecimal getDimHeight() {
    return dimHeight;
  }

  public void setDimHeight(BigDecimal dimHeight) {
    this.dimHeight = dimHeight;
  }

  public BigDecimal getNetWeight() {
    return netWeight;
  }

  public void setNetWeight(BigDecimal netWeight) {
    this.netWeight = netWeight;
  }

  public BigDecimal getGrossWeight() {
    return grossWeight;
  }

  public void setGrossWeight(BigDecimal grossWeight) {
    this.grossWeight = grossWeight;
  }

  public Integer getQty() {
    return qty;
  }

  public void setQty(Integer qty) {
    this.qty = qty;
  }

  public BigDecimal getPaidWeight() {
    return paidWeight;
  }

  public void setPaidWeight(BigDecimal paidWeight) {
    this.paidWeight = paidWeight;
  }

  /** Идентификатор тарного места */
  public String getContainerIdentifier() {
    return containerIdentifier;
  }
  /** Идентификатор тарного места */
  public void setContainerIdentifier(String containerIdentifier) {
    this.containerIdentifier = containerIdentifier;
  }

  public Boolean getMark() {
    return mark;
  }

  public void setMark(Boolean mark) {
    this.mark = mark;
  }


  public BigDecimal getVolume() {
    BigDecimal lengthMetre = getDimLength() != null ? getDimLength() : BigDecimal.ZERO;
    BigDecimal widthMetre = getDimWidth() != null ? getDimWidth() : BigDecimal.ZERO;
    BigDecimal heightMetre = getDimHeight() != null ? getDimHeight() : BigDecimal.ZERO;
    return lengthMetre.multiply(widthMetre).multiply(heightMetre).divide(new BigDecimal(1000000000), RoundingMode.UP);
  }

}
