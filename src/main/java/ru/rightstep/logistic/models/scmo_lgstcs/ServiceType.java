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

import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;

import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.ITEMS;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;

@StormLang(ru = "Типы услуг", en = "Service type")
@StormCachedEntity
@StormFieldGroupDef(fieldGroupName = ITEMS, ru = "Услуги по умолчанию")
@StormEntityConfig(defaultOrder = {@StormDefaultOrder(column = "name")})
public class ServiceType extends StormEntityJPADict<ServiceTypeEntity> { //StormEntitySQL

  public static final String SERVICE_TYPE_BACK_FILTER_JS = "bf().eqUnq('!obsoleted', false).endBf";
  public static final String ITEMS = "Items";

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String description;

  @StormColumn(orderNum = 1000, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = ServiceItem.class,
        backFilterJS = "bf().eqUnq('!serviceType_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = ITEMS)
  @StormLang(ru = "Услуги по умолчанию", en = "Default services")
  public String serviceItems;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

}
