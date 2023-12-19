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

import ru.rightstep.logistic.domain.entity.lgstcs.ServiceItemEntity;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.models.scmo_mdm.UnitMeasureAllowed;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Типы услуг", en = "Service type")
@StormCachedEntity
public class ServiceItem extends StormEntityJPA<ServiceItemEntity> { //StormEntitySQL

  public enum CALCULATION_RULE {
    @StormLang(en = "By number of tare places", ru = "По количеству тарных мест")
    BY_PLACE,
    @StormLang(en = "By pay weight", ru = "По платному весу")
    BY_WEIGHT,
    @StormLang(en = "By cargo volume", ru = "По объему груза")
    BY_VOLUME,
    @StormLang(en = "By cargo area", ru = "По площади груза")
    BY_AREA,
    @StormLang(en = "Manually", ru = "Вручную")
    MANUALLY
  }

  @StormColumn(orderNum = 10, useOnTable = false, useOnEdit = false)
  @StormLang(ru = "Тип услуги", en = "Service type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
  public Long serviceType_id;

  @StormColumn(orderNum = 29, useOnCreate = true)
  @StormLang(ru = "Услуга", en = "Service")
  @StormEntityRef(lazyLinkTo = Item.class)
  @StormValidator(screenRequired = true)
  public Long item_id;

  @StormColumn(orderNum = 30, useOnCreate = true)
  @StormLang(ru = "ЕИ", en = "UM")
  @StormEntityRef(lazyLinkTo = UnitMeasureAllowed.class, validateOnChange = "item_id", backFilterJS = UnitMeasureAllowed.DEFAULT_BACK_FILTER_JS)
  @StormValidator(screenRequired = true)
  public Long unitmeasure_id;

  @StormColumn(orderNum = 40, useOnCreate = true)
  @StormLang(ru = "Правило расчета", en = "Calculation rule")
  @StormFixedSelect(enumClass = CALCULATION_RULE.class)
  @StormValidator(screenRequired = true)
  public String calculationRule;

}
