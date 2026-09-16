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

import jakarta.persistence.*;

/** Услуга */
@Entity
@Table(
  name = "lgstcs_logisticsorder_services",
  uniqueConstraints = @UniqueConstraint(
    name = "bk_lgstcs_logisticsorder_services_logisticsorder_id_number_idx",
    columnNames = {"logisticsorder_id", "number"}
  )
)
public class LogisticsOrderServicesEntity extends EntityBase {

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "logisticsorder_id")
  private LogisticsOrderEntity logisticsOrder; //Заявка

  private Integer number; //Номер

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "servicetype_id")
  private ServiceTypeEntity serviceType; //Тип услуги

  @Column
  private Boolean need = true; //Потребность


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

  public ServiceTypeEntity getServiceType() {
    return serviceType;
  }

  public void setServiceType(ServiceTypeEntity serviceType) {
    this.serviceType = serviceType;
  }

  public Boolean getNeed() {
    return need;
  }

  public void setNeed(Boolean need) {
    this.need = need;
  }

}
