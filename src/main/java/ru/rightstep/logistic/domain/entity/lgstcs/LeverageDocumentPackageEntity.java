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
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Тарное место документа исполнения */
@Entity
@Table(
  name = "lgstcs_leveragedocument_package",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_leveragedocument_package_document_number_idx", columnNames = {"document_id", "number"}),
    @UniqueConstraint(name = "bk_lgstcs_leveragedocument_package_doc_lorderpack_idx", columnNames = {"document_id", "logisticsorder_package_id"}),
    @UniqueConstraint(name = "bk_lgstcs_leveragedocument_package_doc_lorder_code_idx", columnNames = {"document_id", "logisticsorder_id", "str_code"}),
    @UniqueConstraint(name = "bk_lgstcs_leveragedocument_package_label_idx", columnNames = {"label"})
  }
)
public class LeverageDocumentPackageEntity extends EntityBase implements IParent{

  @ManyToOne(fetch = FetchType.LAZY)
  private LeverageDocumentEntity document;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_package_id")
  private LogisticsOrderPackagesEntity logisticsorderPackage; //Тарное место из заявки

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_id")
  private LogisticsOrderEntity logisticsOrder; //Заявка

  private Integer number; //Номер

  @Column(name = "str_code")
  private String code; // Номер

  @ManyToOne(fetch = FetchType.LAZY)
  private ContainerEntity container; //Тип тарного места

  @Column(name="dim_length", length=22, precision=20, scale=8)
  private BigDecimal dimLength; //Длина (см)

  @Column(name="dim_width", length=22, precision=20, scale=8)
  private BigDecimal dimWidth; //Ширина (см)

  @Column(name="dim_height", length=22, precision=20, scale=8)
  private BigDecimal dimHeight; //Высота (см)

  @Column(name="net_weight", length=22, precision=20, scale=8)
  private BigDecimal netWeight; //Вес НЕТТО (кг) одной единицы тарного места

  @Column(name="gross_weight", length=22, precision=20, scale=8)
  private BigDecimal grossWeight; //Вес БРУТТО (кг) одной единицы тарного места

  @Column(name="qty")
  private Integer qty = 1; //Кол-во мест

  @Column(name="paid_weight", length=22, precision=20, scale=8)
  private BigDecimal paidWeight; //Платный вес (кг)

  private String label; //Маркировка

  /** Идентификатор тарного места */
  @Column(name = "container_identifier")
  private String containerIdentifier;

  @Column(nullable = false)
  @ColumnDefault("true")
  private Boolean mark = true; //Отметка

  @Column(name = "services_amount_basic_currency", length = 22, precision = 20, scale = 8)
  private BigDecimal totalServicesAmountBasicCurrency; //Сумма услуг в рублях с НДС

  @Column(name = "services_amount", length = 22, precision = 20, scale = 8)
  private BigDecimal totalServicesAmount; //Стоимость услуг с НДС

  @OneToMany(mappedBy="documentPackage", fetch = FetchType.LAZY, cascade=CascadeType.REMOVE)
  private List<LeverageDocumentPackageAmountEntity> amounts;  //Распределение стоимости услуг по Видам услуг для Актов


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
    return document;
  }


  public LeverageDocumentEntity getDocument() {
    return document;
  }

  public void setDocument(LeverageDocumentEntity document) {
    this.document = document;
  }

  public LogisticsOrderPackagesEntity getLogisticsorderPackage() {
    return logisticsorderPackage;
  }

  public void setLogisticsorderPackage(LogisticsOrderPackagesEntity logisticsorderPackage) {
    this.logisticsorderPackage = logisticsorderPackage;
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

  public String getLabel() {
    return label;
  }

  public void setLabel(String label) {
    this.label = label;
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

  public BigDecimal getTotalServicesAmountBasicCurrency() {
    return totalServicesAmountBasicCurrency;
  }

  public void setTotalServicesAmountBasicCurrency(BigDecimal totalServicesAmountBasicCurrency) {
    this.totalServicesAmountBasicCurrency = totalServicesAmountBasicCurrency;
  }

  public BigDecimal getTotalServicesAmount() {
    return totalServicesAmount;
  }

  public void setTotalServicesAmount(BigDecimal totalServicesAmount) {
    this.totalServicesAmount = totalServicesAmount;
  }

  public List<LeverageDocumentPackageAmountEntity> getAmounts() {
    return amounts;
  }

  public void setAmounts(List<LeverageDocumentPackageAmountEntity> amounts) {
    this.amounts = amounts;
  }

  public BigDecimal getVolume() {
    BigDecimal lengthMetre = getDimLength() != null ? getDimLength() : BigDecimal.ZERO;
    BigDecimal widthMetre = getDimWidth() != null ? getDimWidth() : BigDecimal.ZERO;
    BigDecimal heightMetre = getDimHeight() != null ? getDimHeight() : BigDecimal.ZERO;
    return lengthMetre.multiply(widthMetre).multiply(heightMetre).divide(new BigDecimal(1000000000), RoundingMode.UP);
  }

}
