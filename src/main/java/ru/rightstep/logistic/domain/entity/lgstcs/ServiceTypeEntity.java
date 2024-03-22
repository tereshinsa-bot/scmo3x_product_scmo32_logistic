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
import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;

import javax.persistence.*;

/** Типы услуг */
@Entity
@Table(name = "lgstcs_servicetype",
  uniqueConstraints = {
    @UniqueConstraint(name = "bk_lgstcs_servicetype_name_idx", columnNames = {"name"}),
    @UniqueConstraint(name = "bk_lgstcs_servicetype_str_code_idx", columnNames = {"str_code"})
  })
public class ServiceTypeEntity extends DictEntityBase {

  public static class Codes {
    /** Транспортировка РФ */
    public static final String RF_TRANSPORTATION = "RF_TRANSPORTATION";
    /** Таможенное оформление */
    public static final String CUSTOMS_CLEARANCE = "CUSTOMS_CLEARANCE";
    /** Транспортировка м/н */
    public static final String INTERNATIONAL_TRANSPORTATION = "INTERNATIONAL_TRANSPORTATION";
    /** Страхование */
    public static final String INSURANCE = "INSURANCE";
    /** Хранение */
    public static final String STORING = "STORING";
    /** Универсальное плечо */
    public static final String MULTIPURPOSE_HAUL_ROUTE = "MULTIPURPOSE_HAUL_ROUTE";
  }

  @Column(length = DESCRIPTION_LENGTH)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "leverage_type")
  @ColumnDefault("'MULTIPURPOSE'")
  private ServiceType.LEVERAGE_TYPE leverageType = ServiceType.LEVERAGE_TYPE.MULTIPURPOSE;

  @ColumnDefault("false")
  private boolean obsoleted = false;  //Устаревшая

  public ServiceTypeEntity() {
    super();
  }

  public ServiceTypeEntity(String code, String name, String description, ServiceType.LEVERAGE_TYPE leverageType) {
    super();
    setCode(code);
    setName(name);
    setDescription(description);
    setLeverageType(leverageType);
    setStormSingleString(name);
    setSystem(true);
  }


  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public ServiceType.LEVERAGE_TYPE getLeverageType() {
    return leverageType;
  }

  public void setLeverageType(ServiceType.LEVERAGE_TYPE leverageType) {
    this.leverageType = leverageType;
  }

  public boolean isObsoleted() {
    return obsoleted;
  }

  public void setObsoleted(boolean obsoleted) {
    this.obsoleted = obsoleted;
  }
}
