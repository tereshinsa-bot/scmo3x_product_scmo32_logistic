package ru.rightstep.logistic.domain.entity.mlm;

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
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;
import ru.rightstep.scmo.interfaces.IHasDateRange;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Условия хранения */
@Entity
@Table(name = "mlm_storagecondition")
public class StorageConditionEntity extends EntityBase implements IHasDateRange {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "stock_node_id")
  private StockNodeEntity stockNode; //Склад

  @Column(name = "date_from")
  private LocalDateTime dateFrom; //Дата с

  @Column(name = "date_to")
  private LocalDateTime dateTo; //Дата по

  @Column(name = "standard_days", nullable = false)
  @ColumnDefault("0")
  private Integer standardDays = 0; //Нормативный срок хранения


  public StockNodeEntity getStockNode() {
    return stockNode;
  }

  public void setStockNode(StockNodeEntity stockNode) {
    this.stockNode = stockNode;
  }

  @Override
  public LocalDateTime getDateFrom() {
    return dateFrom;
  }

  @Override
  public void setDateFrom(LocalDateTime dateFrom) {
    this.dateFrom = dateFrom;
  }

  @Override
  public LocalDateTime getDateTo() {
    return dateTo;
  }

  @Override
  public void setDateTo(LocalDateTime dateTo) {
    this.dateTo = dateTo;
  }

  public Integer getStandardDays() {
    return standardDays;
  }

  public void setStandardDays(Integer standardDays) {
    this.standardDays = standardDays;
  }

}
