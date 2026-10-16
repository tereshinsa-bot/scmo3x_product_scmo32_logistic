package ru.rightstep.logistic.models.scmo_lgstcs;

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

import ru.rightstep.logistic.domain.entity.lgstcs.ContractorPackageEntity;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

import java.math.BigDecimal;

@StormLang(ru = "Тарные места поставщика", en = "Contractor packages")
@StormEntityConfig(
  disableCreate = true,
  disableEdit = true,
  disableDelete = true,
  disableCopy = true,
  defaultOrder = {@StormDefaultOrder(column = "container_id")}
)
public class ContractorPackage extends StormEntityJPA<ContractorPackageEntity> {

  @StormColumn(orderNum = 10, showOnTable = false, showOnDetail = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long contractor_id;

  @StormColumn(orderNum = 20, useOnLookup = true)
  @StormLang(ru = "Тип тарного места", en = "Container")
  @StormEntityRef(lazyLinkTo = Container.class)
  public Long container_id;

  @StormColumn(orderNum = 30, useOnLookup = true)
  @StormLang(ru = "Высота (мм)", en = "Height (mm)")
  @StormJPA("dimHeight")
  public BigDecimal dim_height;

  @StormColumn(orderNum = 40, useOnLookup = true)
  @StormLang(ru = "Ширина (мм)", en = "Width (mm)")
  @StormJPA("dimWidth")
  public BigDecimal dim_width;

  @StormColumn(orderNum = 50, useOnLookup = true)
  @StormLang(ru = "Длина (мм)", en = "Length (mm)")
  @StormJPA("dimLength")
  public BigDecimal dim_length;

  @Override
  public String presentAsSingleString() {
    Container c = StormEntity.findByIDRO(Container.class, this.container_id);
    return ((c != null ? c.presentAsSingleString() : "") + " " + fmt(dim_length) + "*" + fmt(dim_width) + "*" + fmt(dim_height)).trim();
  }

  private static String fmt(BigDecimal v) {
    return v != null ? v.stripTrailingZeros().toPlainString() : "";
  }
}
